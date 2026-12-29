package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AdminAuditLogEntity
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.LoginAttemptEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.RecoveryCodeEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserSessionEntity
import com.example.data.model.AccountStatus
import com.example.data.model.AppResult
import com.example.data.model.GlobalRole
import com.example.data.model.ProfileFrame
import com.example.data.model.ProfileTitle
import com.example.data.model.PublicUser
import com.example.data.model.RegistrationSuccess
import com.example.data.model.toPublicUser
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AuthRepository(
    private val db: AlMorakmeenDatabase,
    private val prefs: PreferencesManager,
) {
    private val dao = db.authRoomDao()
    private val adminDao = db.communityAdminDao()

    companion object {
        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_WINDOW_MS = 5 * 60 * 1000L // 5 minutes
        private const val SESSION_TTL_MS = 30L * 24 * 60 * 60 * 1000L // 30 days
    }

    val superAdminExistsFlow: Flow<Boolean> = dao.observeSuperAdminCount().map { it > 0 }

    fun observeUser(userId: String): Flow<PublicUser?> =
        dao.observeUserById(userId).map { it?.takeIf { u -> u.accountStatus != "DELETED" }?.toPublicUser() }

    fun observeUsersDirectory(): Flow<Map<String, PublicUser>> =
        dao.observeUsersDirectory().map { list -> list.associate { it.id to it.toPublicUser() } }

    suspend fun restoreSessionUser(): PublicUser? = withContext(Dispatchers.IO) {
        val rawToken = prefs.getSessionToken() ?: return@withContext null
        val tokenHash = CryptoUtils.sha256Hex(rawToken)
        val session = dao.getActiveSessionByTokenHash(tokenHash) ?: run {
            prefs.setSessionToken(null)
            return@withContext null
        }
        if (session.expiresAt < System.currentTimeMillis()) {
            dao.revokeSession(tokenHash)
            prefs.setSessionToken(null)
            return@withContext null
        }
        val user = dao.getUserById(session.userId)
        if (user == null || user.accountStatus != AccountStatus.ACTIVE.name) {
            dao.revokeSession(tokenHash)
            prefs.setSessionToken(null)
            return@withContext null
        }
        user.toPublicUser()
    }

    suspend fun registerUser(
        username: String,
        displayName: String,
        password: String,
        confirmPassword: String,
        avatarUri: String? = null,
    ): AppResult<RegistrationSuccess> = registerInternal(
        username = username,
        displayName = displayName,
        password = password,
        confirmPassword = confirmPassword,
        avatarUri = avatarUri,
        bootstrapSuperAdmin = false,
    )

    /** Atomic one-time setup for the first Super Admin. Permanently locked once claimed. */
    suspend fun setupInitialSuperAdmin(
        username: String,
        displayName: String,
        password: String,
        confirmPassword: String,
    ): AppResult<RegistrationSuccess> = registerInternal(
        username = username,
        displayName = displayName,
        password = password,
        confirmPassword = confirmPassword,
        avatarUri = null,
        bootstrapSuperAdmin = true,
    )

    private suspend fun registerInternal(
        username: String,
        displayName: String,
        password: String,
        confirmPassword: String,
        avatarUri: String?,
        bootstrapSuperAdmin: Boolean,
    ): AppResult<RegistrationSuccess> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim()
        val cleanDisplayName = displayName.trim()
        if (!CryptoUtils.isValidUsername(cleanUsername)) {
            return@withContext AppResult.Error("اسم المستخدم يجب أن يكون 3 إلى 24 حرفاً (حروف إنجليزية وأرقام و._- فقط)")
        }
        if (cleanDisplayName.length < 2 || cleanDisplayName.length > 40) {
            return@withContext AppResult.Error("الاسم الظاهر يجب أن يكون بين حرفين و40 حرفاً")
        }
        if (!CryptoUtils.isValidPassword(password)) {
            return@withContext AppResult.Error("كلمة المرور يجب أن تكون 6 أحرف على الأقل")
        }
        if (password != confirmPassword) {
            return@withContext AppResult.Error("كلمتا المرور غير متطابقتين")
        }

        val normalized = CryptoUtils.normalizeUsername(cleanUsername)
        val passwordHash = CryptoUtils.hashPassword(password)
        val recoveryCode = CryptoUtils.generateRecoveryCode()
        val recoveryHash = CryptoUtils.hashPassword(CryptoUtils.normalizeCode(recoveryCode))
        val userId = CryptoUtils.generateId()
        val now = System.currentTimeMillis()
        val rawToken = CryptoUtils.generateSessionToken()
        val tokenHash = CryptoUtils.sha256Hex(rawToken)

        val result = try {
            db.withTransaction {
                if (bootstrapSuperAdmin && dao.countSuperAdmins() > 0) {
                    return@withTransaction AppResult.Error("تم إعداد المدير العام الأول مسبقاً ولا يمكن تكرار العملية")
                }
                if (dao.getUserByUsername(normalized) != null) {
                    return@withTransaction AppResult.Error("اسم المستخدم مستخدم بالفعل، اختر اسماً آخر")
                }
                val user = UserEntity(
                    id = userId,
                    username = cleanUsername,
                    usernameNormalized = normalized,
                    displayName = cleanDisplayName,
                    passwordHash = passwordHash,
                    avatarUri = avatarUri,
                    globalRole = if (bootstrapSuperAdmin) GlobalRole.SUPER_ADMIN.name else GlobalRole.USER.name,
                    accountStatus = AccountStatus.ACTIVE.name,
                    createdAt = now,
                    updatedAt = now,
                )
                dao.insertUser(user)
                dao.insertRecoveryCode(
                    RecoveryCodeEntity(
                        id = CryptoUtils.generateId(),
                        userId = userId,
                        codeHash = recoveryHash,
                        createdAt = now,
                    )
                )
                dao.insertSession(
                    UserSessionEntity(
                        id = CryptoUtils.generateId(),
                        userId = userId,
                        tokenHash = tokenHash,
                        createdAt = now,
                        expiresAt = now + SESSION_TTL_MS,
                    )
                )
                if (bootstrapSuperAdmin) {
                    adminDao.insertAuditLog(
                        AdminAuditLogEntity(
                            id = CryptoUtils.generateId(),
                            actorUserId = userId,
                            actorDisplayName = cleanDisplayName,
                            action = "SUPER_ADMIN_BOOTSTRAP",
                            targetType = "USER",
                            targetId = userId,
                            details = "تم إنشاء حساب المدير العام الأول بنجاح",
                            createdAt = now,
                        )
                    )
                }
                prefs.setSessionToken(rawToken)
                AppResult.Success(RegistrationSuccess(user.toPublicUser(), recoveryCode))
            }
        } catch (e: Exception) {
            AppResult.Error("تعذر إنشاء الحساب، تأكد من أن اسم المستخدم غير مكرر")
        }
        result
    }

    suspend fun login(username: String, password: String): AppResult<PublicUser> = withContext(Dispatchers.IO) {
        val normalized = CryptoUtils.normalizeUsername(username)
        if (normalized.isEmpty() || password.isEmpty()) {
            return@withContext AppResult.Error("يرجى إدخال اسم المستخدم وكلمة المرور")
        }
        val now = System.currentTimeMillis()
        val windowStart = now - LOCKOUT_WINDOW_MS
        val recentFailures = dao.countRecentFailures(normalized, "LOGIN", windowStart)
        if (recentFailures >= MAX_ATTEMPTS) {
            val lastFailure = dao.getLastFailureTime(normalized, "LOGIN", windowStart) ?: now
            val remainingMin = (((lastFailure + LOCKOUT_WINDOW_MS) - now) / 60_000L + 1).coerceAtLeast(1)
            return@withContext AppResult.Error("تم إيقاف المحاولات مؤقتاً للحماية. حاول بعد $remainingMin دقيقة")
        }

        val user = dao.getUserByUsername(normalized)
        if (user == null || user.accountStatus == AccountStatus.DELETED.name) {
            recordAttempt(normalized, "LOGIN", false, now)
            return@withContext AppResult.Error("بيانات الدخول غير صحيحة")
        }

        if (!CryptoUtils.verifyPassword(password, user.passwordHash)) {
            recordAttempt(normalized, "LOGIN", false, now)
            val left = (MAX_ATTEMPTS - recentFailures - 1).coerceAtLeast(0)
            return@withContext AppResult.Error(
                if (left > 0) "بيانات الدخول غير صحيحة ($left محاولات متبقية)"
                else "تم إيقاف المحاولات لمدة 5 دقائق لحماية الحساب"
            )
        }

        if (user.accountStatus == AccountStatus.SUSPENDED.name) {
            return@withContext AppResult.Error("هذا الحساب موقوف حالياً من قبل الإدارة")
        }

        dao.clearAttempts(normalized, "LOGIN")
        recordAttempt(normalized, "LOGIN", true, now)
        val rawToken = CryptoUtils.generateSessionToken()
        val tokenHash = CryptoUtils.sha256Hex(rawToken)
        dao.insertSession(
            UserSessionEntity(
                id = CryptoUtils.generateId(),
                userId = user.id,
                tokenHash = tokenHash,
                createdAt = now,
                expiresAt = now + SESSION_TTL_MS,
            )
        )
        prefs.setSessionToken(rawToken)
        AppResult.Success(user.toPublicUser())
    }

    suspend fun recoverAccount(
        username: String,
        recoveryCode: String,
        newPassword: String,
        confirmPassword: String,
    ): AppResult<String> = withContext(Dispatchers.IO) {
        val normalized = CryptoUtils.normalizeUsername(username)
        val cleanCode = CryptoUtils.normalizeCode(recoveryCode)
        if (normalized.isEmpty() || cleanCode.isEmpty()) {
            return@withContext AppResult.Error("أدخل اسم المستخدم ورمز الاسترداد")
        }
        if (!CryptoUtils.isValidPassword(newPassword)) {
            return@withContext AppResult.Error("كلمة المرور الجديدة يجب أن تكون 6 أحرف على الأقل")
        }
        if (newPassword != confirmPassword) {
            return@withContext AppResult.Error("كلمتا المرور غير متطابقتين")
        }

        val now = System.currentTimeMillis()
        val windowStart = now - LOCKOUT_WINDOW_MS
        val recentFailures = dao.countRecentFailures(normalized, "RECOVERY", windowStart)
        if (recentFailures >= MAX_ATTEMPTS) {
            return@withContext AppResult.Error("تجاوزت الحد المسموح لمحاولات الاسترداد. انتظر 5 دقائق")
        }

        val user = dao.getUserByUsername(normalized)
        if (user == null || user.accountStatus == AccountStatus.DELETED.name) {
            recordAttempt(normalized, "RECOVERY", false, now)
            return@withContext AppResult.Error("بيانات الاسترداد غير صحيحة")
        }

        val unusedCodes = dao.getUnusedRecoveryCodes(user.id)
        val matched = unusedCodes.firstOrNull { CryptoUtils.verifyPassword(cleanCode, it.codeHash) }
        if (matched == null) {
            recordAttempt(normalized, "RECOVERY", false, now)
            return@withContext AppResult.Error("بيانات الاسترداد غير صحيحة")
        }

        val newPasswordHash = CryptoUtils.hashPassword(newPassword)
        val freshCode = CryptoUtils.generateRecoveryCode()
        val freshCodeHash = CryptoUtils.hashPassword(CryptoUtils.normalizeCode(freshCode))
        db.withTransaction {
            dao.markRecoveryCodeUsed(matched.id, now)
            dao.invalidateAllRecoveryCodes(user.id, now)
            dao.insertRecoveryCode(
                RecoveryCodeEntity(
                    id = CryptoUtils.generateId(),
                    userId = user.id,
                    codeHash = freshCodeHash,
                    createdAt = now,
                )
            )
            dao.updateUser(user.copy(passwordHash = newPasswordHash, updatedAt = now))
            dao.revokeAllUserSessions(user.id)
            dao.clearAttempts(normalized, "RECOVERY")
            dao.clearAttempts(normalized, "LOGIN")
        }
        AppResult.Success(freshCode)
    }

    suspend fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (!CryptoUtils.isValidPassword(newPassword)) {
            return@withContext AppResult.Error("كلمة المرور الجديدة يجب أن تكون 6 أحرف على الأقل")
        }
        if (newPassword != confirmPassword) {
            return@withContext AppResult.Error("كلمتا المرور غير متطابقتين")
        }
        val user = dao.getUserById(userId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
        if (!CryptoUtils.verifyPassword(currentPassword, user.passwordHash)) {
            return@withContext AppResult.Error("كلمة المرور الحالية غير صحيحة")
        }
        val now = System.currentTimeMillis()
        val rawToken = CryptoUtils.generateSessionToken()
        val tokenHash = CryptoUtils.sha256Hex(rawToken)
        db.withTransaction {
            dao.updateUser(user.copy(passwordHash = CryptoUtils.hashPassword(newPassword), updatedAt = now))
            dao.revokeAllUserSessions(userId)
            dao.insertSession(
                UserSessionEntity(
                    id = CryptoUtils.generateId(),
                    userId = userId,
                    tokenHash = tokenHash,
                    createdAt = now,
                    expiresAt = now + SESSION_TTL_MS,
                )
            )
        }
        prefs.setSessionToken(rawToken)
        AppResult.Success(Unit)
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        avatarUri: String?,
        title: ProfileTitle,
        frame: ProfileFrame,
        background: String,
    ): AppResult<PublicUser> = withContext(Dispatchers.IO) {
        val cleanName = displayName.trim()
        if (cleanName.length < 2 || cleanName.length > 40) {
            return@withContext AppResult.Error("الاسم الظاهر يجب أن يكون بين حرفين و40 حرفاً")
        }
        val user = dao.getUserById(userId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
        val updated = user.copy(
            displayName = cleanName,
            avatarUri = avatarUri,
            profileTitle = title.name,
            profileFrame = frame.name,
            profileBackground = background,
            updatedAt = System.currentTimeMillis(),
        )
        dao.updateUser(updated)
        AppResult.Success(updated.toPublicUser())
    }

    suspend fun toggleRestMode(userId: String, enabled: Boolean): AppResult<Unit> = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
        dao.updateUser(user.copy(restModeEnabled = enabled, updatedAt = System.currentTimeMillis()))
        AppResult.Success(Unit)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        prefs.getSessionToken()?.let { token ->
            dao.revokeSession(CryptoUtils.sha256Hex(token))
        }
        prefs.setSessionToken(null)
    }

    suspend fun deleteOwnAccount(userId: String, confirmPassword: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
        if (!CryptoUtils.verifyPassword(confirmPassword, user.passwordHash)) {
            return@withContext AppResult.Error("كلمة المرور غير صحيحة لتأكيد الحذف")
        }
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.revokeAllUserSessions(userId)
            dao.invalidateAllRecoveryCodes(userId, now)
            dao.updateUser(
                user.copy(
                    displayName = "حساب محذوف",
                    usernameNormalized = "deleted_${user.id}",
                    username = "deleted",
                    avatarUri = null,
                    accountStatus = AccountStatus.DELETED.name,
                    passwordHash = "deleted",
                    updatedAt = now,
                )
            )
        }
        prefs.setSessionToken(null)
        prefs.setActiveRoomId(null)
        AppResult.Success(Unit)
    }

    private suspend fun recordAttempt(identifier: String, purpose: String, success: Boolean, now: Long) {
        dao.insertLoginAttempt(
            LoginAttemptEntity(
                id = CryptoUtils.generateId(),
                identifier = identifier,
                purpose = purpose,
                isSuccess = success,
                attemptedAt = now,
            )
        )
    }
}
