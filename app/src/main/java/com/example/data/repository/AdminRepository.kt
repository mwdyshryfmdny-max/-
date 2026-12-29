package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AdminAuditLogEntity
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.AppSettingEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RoomAnnouncementEntity
import com.example.data.local.RoomEntity
import com.example.data.model.AccountStatus
import com.example.data.model.AppResult
import com.example.data.model.GlobalRole
import com.example.data.model.PublicUser
import com.example.data.model.ReportStatus
import com.example.data.model.RoomStatus
import com.example.data.model.toPublicUser
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AdminRepository(private val db: AlMorakmeenDatabase) {
    private val authDao = db.authRoomDao()
    private val taskDao = db.taskPointsDao()
    private val dao = db.communityAdminDao()

    fun observeAllUsers(): Flow<List<PublicUser>> =
        authDao.observeAllUsers().map { list -> list.map { it.toPublicUser() } }
    fun observeAllRooms(): Flow<List<RoomEntity>> = authDao.observeAllRooms()
    fun observeAllReports(): Flow<List<ReportEntity>> = dao.observeAllReports()
    fun observeGlobalAnnouncements(): Flow<List<RoomAnnouncementEntity>> = dao.observeGlobalAnnouncements()
    fun observeGlobalChallenges(): Flow<List<ChallengeEntity>> = taskDao.observeGlobalChallenges()
    fun observeAuditLogs(): Flow<List<AdminAuditLogEntity>> = dao.observeAuditLogs()
    fun observeAppSettings(): Flow<List<AppSettingEntity>> = dao.observeAppSettings()
    fun observeTotalUsersCount(): Flow<Int> = authDao.observeTotalUsersCount()
    fun observeActiveRoomsCount(): Flow<Int> = authDao.observeActiveRoomsCount()
    fun observeTotalCompletedTasks(): Flow<Int> = taskDao.observeTotalCompletedTasksCount()
    fun observeOpenReportsCount(): Flow<Int> = dao.observeOpenReportsCount()

    private suspend fun requireSuperAdmin(actorId: String) =
        authDao.getUserById(actorId)?.takeIf {
            it.globalRole == GlobalRole.SUPER_ADMIN.name && it.accountStatus == AccountStatus.ACTIVE.name
        }

    suspend fun setUserStatus(actorId: String, targetUserId: String, status: AccountStatus): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح: هذه العملية للمدير العام فقط")
            val target = authDao.getUserById(targetUserId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
            if (target.id == admin.id && status != AccountStatus.ACTIVE) {
                return@withContext AppResult.Error("لا يمكن للمدير العام إيقاف أو حذف حسابه النشط")
            }
            val now = System.currentTimeMillis()
            db.withTransaction {
                authDao.updateUser(
                    target.copy(
                        accountStatus = status.name,
                        updatedAt = now,
                        displayName = if (status == AccountStatus.DELETED) "حساب محذوف" else target.displayName,
                        passwordHash = if (status == AccountStatus.DELETED) "deleted" else target.passwordHash,
                    )
                )
                if (status != AccountStatus.ACTIVE) authDao.revokeAllUserSessions(targetUserId)
                dao.insertAuditLog(
                    AdminAuditLogEntity(
                        id = CryptoUtils.generateId(),
                        actorUserId = admin.id,
                        actorDisplayName = admin.displayName,
                        action = "USER_STATUS_${status.name}",
                        targetType = "USER",
                        targetId = targetUserId,
                        details = "تغيير حالة @${target.username} إلى ${status.arabicLabel}",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }

    suspend fun setUserGlobalRole(actorId: String, targetUserId: String, role: GlobalRole): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val target = authDao.getUserById(targetUserId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
            if (target.id == admin.id && role != GlobalRole.SUPER_ADMIN) {
                return@withContext AppResult.Error("لا يمكن خفض صلاحيات حسابك الحالي")
            }
            val now = System.currentTimeMillis()
            db.withTransaction {
                authDao.updateUser(target.copy(globalRole = role.name, updatedAt = now))
                dao.insertAuditLog(
                    AdminAuditLogEntity(
                        id = CryptoUtils.generateId(),
                        actorUserId = admin.id,
                        actorDisplayName = admin.displayName,
                        action = "USER_ROLE_${role.name}",
                        targetType = "USER",
                        targetId = targetUserId,
                        details = "تعديل دور @${target.username} إلى ${role.arabicLabel}",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }

    suspend fun setRoomStatus(actorId: String, roomId: String, status: RoomStatus): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val room = authDao.getRoomById(roomId) ?: return@withContext AppResult.Error("الغرفة غير موجودة")
            val now = System.currentTimeMillis()
            db.withTransaction {
                authDao.updateRoom(room.copy(status = status.name, updatedAt = now))
                dao.insertAuditLog(
                    AdminAuditLogEntity(
                        id = CryptoUtils.generateId(),
                        actorUserId = admin.id,
                        actorDisplayName = admin.displayName,
                        action = "ROOM_STATUS_${status.name}",
                        targetType = "ROOM",
                        targetId = roomId,
                        details = "تغيير حالة غرفة «${room.name}» إلى ${status.arabicLabel}",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }

    suspend fun resolveReport(actorId: String, reportId: String, status: ReportStatus, note: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val report = dao.getReportById(reportId) ?: return@withContext AppResult.Error("البلاغ غير موجود")
            val now = System.currentTimeMillis()
            db.withTransaction {
                dao.updateReport(
                    report.copy(
                        status = status.name,
                        resolutionNote = note.trim(),
                        resolvedByUserId = admin.id,
                        resolvedAt = now,
                    )
                )
                dao.insertAuditLog(
                    AdminAuditLogEntity(
                        id = CryptoUtils.generateId(),
                        actorUserId = admin.id,
                        actorDisplayName = admin.displayName,
                        action = "REPORT_${status.name}",
                        targetType = "REPORT",
                        targetId = reportId,
                        details = "معالجة بلاغ: ${note.trim().ifEmpty { status.arabicLabel }}",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }

    suspend fun publishGlobalAnnouncement(actorId: String, title: String, body: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
            if (title.isBlank() || body.isBlank()) return@withContext AppResult.Error("أدخل عنوان ومحتوى الإعلان")
            val now = System.currentTimeMillis()
            db.withTransaction {
                val id = CryptoUtils.generateId()
                dao.insertAnnouncement(
                    RoomAnnouncementEntity(
                        id = id,
                        roomId = "GLOBAL",
                        authorUserId = admin.id,
                        title = title.trim(),
                        body = body.trim(),
                        isPinned = true,
                        isGlobal = true,
                        createdAt = now,
                    )
                )
                dao.insertAuditLog(
                    AdminAuditLogEntity(
                        id = CryptoUtils.generateId(),
                        actorUserId = admin.id,
                        actorDisplayName = admin.displayName,
                        action = "GLOBAL_ANNOUNCEMENT",
                        targetType = "ANNOUNCEMENT",
                        targetId = id,
                        details = "نشر إعلان عام: ${title.trim()}",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }

    suspend fun createGlobalChallenge(
        actorId: String,
        title: String,
        description: String,
        rewardPoints: Int,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
        if (title.isBlank()) return@withContext AppResult.Error("أدخل عنوان التحدي العام")
        val now = System.currentTimeMillis()
        val id = CryptoUtils.generateId()
        db.withTransaction {
            taskDao.insertChallenge(
                ChallengeEntity(
                    id = id,
                    roomId = "GLOBAL",
                    title = title.trim(),
                    description = description.trim(),
                    challengeType = "WEEKLY",
                    rewardPoints = rewardPoints.coerceIn(10, 200),
                    isGlobal = true,
                    isActive = true,
                    createdByUserId = admin.id,
                    endsAt = now + 7L * 24 * 3600_000L,
                    createdAt = now,
                )
            )
            dao.insertAuditLog(
                AdminAuditLogEntity(
                    id = CryptoUtils.generateId(),
                    actorUserId = admin.id,
                    actorDisplayName = admin.displayName,
                    action = "GLOBAL_CHALLENGE_CREATED",
                    targetType = "CHALLENGE",
                    targetId = id,
                    details = "إطلاق تحدٍ عام: ${title.trim()} ($rewardPoints نقطة)",
                    createdAt = now,
                )
            )
        }
        AppResult.Success(Unit)
    }

    suspend fun broadcastNotification(
        actorId: String,
        targetRoomId: String?, // null = all users
        title: String,
        body: String,
        allUserIds: List<String>,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
        if (title.isBlank() || body.isBlank()) return@withContext AppResult.Error("أدخل عنوان ونص الإشعار")
        val now = System.currentTimeMillis()
        val recipients = if (targetRoomId == null) {
            allUserIds
        } else {
            authDao.getRoomMembersOnce(targetRoomId).map { it.userId }
        }
        db.withTransaction {
            recipients.distinct().forEach { uid ->
                dao.insertNotification(
                    NotificationEntity(
                        id = CryptoUtils.generateId(),
                        userId = uid,
                        roomId = targetRoomId,
                        type = "ADMIN",
                        title = title.trim(),
                        body = body.trim(),
                        createdAt = now,
                    )
                )
            }
            dao.insertAuditLog(
                AdminAuditLogEntity(
                    id = CryptoUtils.generateId(),
                    actorUserId = admin.id,
                    actorDisplayName = admin.displayName,
                    action = "BROADCAST_NOTIFICATION",
                    targetType = targetRoomId?.let { "ROOM" } ?: "PLATFORM",
                    targetId = targetRoomId ?: "ALL",
                    details = "إرسال إشعار لـ ${recipients.size} مستخدم: ${title.trim()}",
                    createdAt = now,
                )
            )
        }
        AppResult.Success(Unit)
    }

    suspend fun updateAppSetting(actorId: String, key: String, value: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val admin = requireSuperAdmin(actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val now = System.currentTimeMillis()
            db.withTransaction {
                dao.upsertAppSetting(AppSettingEntity(key, value.trim(), now))
                dao.insertAuditLog(
                    AdminAuditLogEntity(
                        id = CryptoUtils.generateId(),
                        actorUserId = admin.id,
                        actorDisplayName = admin.displayName,
                        action = "SETTING_UPDATED",
                        targetType = "SETTING",
                        targetId = key,
                        details = "تحديث الإعداد $key = ${value.trim()}",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }
}
