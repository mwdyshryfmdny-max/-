package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.RoomEntity
import com.example.data.local.RoomInvitationEntity
import com.example.data.local.RoomJoinRequestEntity
import com.example.data.local.RoomMemberEntity
import com.example.data.local.RoomSeasonEntity
import com.example.data.local.RoomSettingsEntity
import com.example.data.local.RoomTeamEntity
import com.example.data.model.AppResult
import com.example.data.model.CompetitionType
import com.example.data.model.JoinRequestStatus
import com.example.data.model.RoomPrivacy
import com.example.data.model.RoomRole
import com.example.data.model.RoomStatus
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RoomRepository(private val db: AlMorakmeenDatabase) {
    private val dao = db.authRoomDao()
    private val communityDao = db.communityAdminDao()

    fun observeRoomsForUser(userId: String): Flow<List<RoomEntity>> = dao.observeRoomsForUser(userId)
    fun observeRoom(roomId: String): Flow<RoomEntity?> = dao.observeRoomById(roomId)
    fun observeMembers(roomId: String): Flow<List<RoomMemberEntity>> = dao.observeRoomMembers(roomId)
    fun observeMyMembership(roomId: String, userId: String): Flow<RoomMemberEntity?> = dao.observeRoomMember(roomId, userId)
    fun observeInvitations(roomId: String): Flow<List<RoomInvitationEntity>> = dao.observeInvitationsForRoom(roomId)
    fun observePendingRequests(roomId: String): Flow<List<RoomJoinRequestEntity>> = dao.observePendingJoinRequests(roomId)
    fun observeRoomSettings(roomId: String): Flow<RoomSettingsEntity?> = dao.observeRoomSettings(roomId)
    fun observeTeams(roomId: String): Flow<List<RoomTeamEntity>> = dao.observeTeams(roomId)

    suspend fun createRoom(
        ownerUserId: String,
        name: String,
        description: String,
        competitionType: CompetitionType,
        privacy: RoomPrivacy,
        memberLimit: Int,
        logoUri: String? = null,
    ): AppResult<Pair<RoomEntity, String>> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.length < 2 || cleanName.length > 48) {
            return@withContext AppResult.Error("اسم الغرفة يجب أن يكون بين حرفين و48 حرفاً")
        }
        val clampedLimit = if (competitionType == CompetitionType.DUO) 2 else memberLimit.coerceIn(2, 200)
        val roomId = CryptoUtils.generateId()
        val inviteCode = generateUniqueCode()
        val now = System.currentTimeMillis()
        val room = RoomEntity(
            id = roomId,
            name = cleanName,
            description = description.trim(),
            logoUri = logoUri,
            ownerId = ownerUserId,
            competitionType = competitionType.name,
            privacy = privacy.name,
            memberLimit = clampedLimit,
            status = RoomStatus.ACTIVE.name,
            currentSeasonName = "الموسم الأول",
            createdAt = now,
            updatedAt = now,
        )
        db.withTransaction {
            dao.insertRoom(room)
            dao.upsertRoomMember(
                RoomMemberEntity(
                    roomId = roomId,
                    userId = ownerUserId,
                    role = RoomRole.OWNER.name,
                    joinedAt = now,
                )
            )
            dao.upsertRoomSettings(RoomSettingsEntity(roomId = roomId, updatedAt = now))
            dao.insertInvitation(
                RoomInvitationEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    code = inviteCode,
                    codeNormalized = CryptoUtils.normalizeCode(inviteCode),
                    createdByUserId = ownerUserId,
                    createdAt = now,
                )
            )
            communityDao.insertSeason(
                RoomSeasonEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    name = "الموسم الأول",
                    startsAt = now,
                    endsAt = now + 30L * 24 * 60 * 60 * 1000L,
                    createdAt = now,
                )
            )
            if (competitionType == CompetitionType.TEAM) {
                communityDao.let {
                    dao.insertTeam(RoomTeamEntity(CryptoUtils.generateId(), roomId, "فريق النخبة", "GOLD", now))
                    dao.insertTeam(RoomTeamEntity(CryptoUtils.generateId(), roomId, "فريق الهمة", "GREEN", now))
                }
            }
            communityDao.insertActivityLog(
                ActivityLogEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    userId = ownerUserId,
                    actionType = "ROOM_CREATED",
                    summaryArabic = "تم إنشاء غرفة «$cleanName»",
                    dayKey = todayKey(),
                    createdAt = now,
                )
            )
        }
        AppResult.Success(room to inviteCode)
    }

    suspend fun joinByCode(userId: String, rawCode: String): AppResult<String> = withContext(Dispatchers.IO) {
        val code = CryptoUtils.normalizeCode(rawCode)
        if (code.length < 4) return@withContext AppResult.Error("يرجى إدخال كود دعوة صحيح")

        val invitation = dao.getInvitationByCode(code)
            ?: return@withContext AppResult.Error("كود الدعوة غير صحيح أو غير موجود")
        if (invitation.isRevoked) {
            return@withContext AppResult.Error("تم إلغاء هذا الكود من قبل إدارة الغرفة")
        }
        val now = System.currentTimeMillis()
        if (invitation.expiresAt != null && invitation.expiresAt < now) {
            return@withContext AppResult.Error("انتهت صلاحية كود الدعوة")
        }
        if (invitation.maxUses != null && invitation.useCount >= invitation.maxUses) {
            return@withContext AppResult.Error("وصل كود الدعوة للحد الأقصى للاستخدام")
        }
        val room = dao.getRoomById(invitation.roomId)
            ?: return@withContext AppResult.Error("الغرفة غير موجودة")
        if (room.status != RoomStatus.ACTIVE.name) {
            return@withContext AppResult.Error("هذه الغرفة غير متاحة حالياً")
        }
        if (dao.getRoomMember(room.id, userId) != null) {
            return@withContext AppResult.Error("أنت عضو بالفعل في هذه الغرفة")
        }
        val currentCount = dao.countRoomMembers(room.id)
        if (currentCount >= room.memberLimit) {
            return@withContext AppResult.Error("اكتمل الحد الأقصى لأعضاء هذه الغرفة")
        }

        val user = dao.getUserById(userId) ?: return@withContext AppResult.Error("المستخدم غير موجود")
        val privacy = runCatching { RoomPrivacy.valueOf(room.privacy) }.getOrDefault(RoomPrivacy.APPROVAL_REQUIRED)
        if (privacy == RoomPrivacy.AUTO_JOIN || privacy == RoomPrivacy.INVITE_ONLY) {
            db.withTransaction {
                dao.upsertRoomMember(RoomMemberEntity(room.id, userId, RoomRole.MEMBER.name, null, now))
                dao.updateInvitation(invitation.copy(useCount = invitation.useCount + 1))
                communityDao.insertActivityLog(
                    ActivityLogEntity(
                        id = CryptoUtils.generateId(),
                        roomId = room.id,
                        userId = userId,
                        actionType = "MEMBER_JOINED",
                        summaryArabic = "انضم ${user.displayName} إلى الغرفة",
                        dayKey = todayKey(),
                        createdAt = now,
                    )
                )
                communityDao.insertNotification(
                    NotificationEntity(
                        id = CryptoUtils.generateId(),
                        userId = room.ownerId,
                        roomId = room.id,
                        type = "INVITE",
                        title = "عضو جديد انضم",
                        body = "انضم ${user.displayName} إلى غرفة «${room.name}»",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success("JOINED:${room.id}")
        } else {
            if (dao.getPendingRequest(room.id, userId) != null) {
                return@withContext AppResult.Error("لديك طلب انضمام قيد المراجعة بالفعل لهذه الغرفة")
            }
            db.withTransaction {
                dao.insertJoinRequest(
                    RoomJoinRequestEntity(
                        id = CryptoUtils.generateId(),
                        roomId = room.id,
                        userId = userId,
                        invitationCodeUsed = invitation.code,
                        status = JoinRequestStatus.PENDING.name,
                        requestedAt = now,
                    )
                )
                communityDao.insertNotification(
                    NotificationEntity(
                        id = CryptoUtils.generateId(),
                        userId = room.ownerId,
                        roomId = room.id,
                        type = "JOIN_REQUEST",
                        title = "طلب انضمام جديد",
                        body = "يرغب ${user.displayName} في الانضمام إلى «${room.name}»",
                        createdAt = now,
                    )
                )
            }
            AppResult.Success("PENDING:${room.name}")
        }
    }

    suspend fun reviewJoinRequest(
        actorId: String,
        requestId: String,
        approve: Boolean,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val req = dao.getJoinRequestById(requestId) ?: return@withContext AppResult.Error("الطلب غير موجود")
        if (!canManageRoom(req.roomId, actorId)) {
            return@withContext AppResult.Error("ليست لديك صلاحية إدارة طلبات الانضمام")
        }
        val room = dao.getRoomById(req.roomId) ?: return@withContext AppResult.Error("الغرفة غير موجودة")
        val now = System.currentTimeMillis()
        if (approve && dao.countRoomMembers(room.id) >= room.memberLimit) {
            return@withContext AppResult.Error("الغرفة مكتملة العدد")
        }
        db.withTransaction {
            dao.updateJoinRequest(
                req.copy(
                    status = if (approve) JoinRequestStatus.APPROVED.name else JoinRequestStatus.REJECTED.name,
                    reviewedByUserId = actorId,
                    reviewedAt = now,
                )
            )
            if (approve) {
                dao.upsertRoomMember(RoomMemberEntity(room.id, req.userId, RoomRole.MEMBER.name, null, now))
                val joiner = dao.getUserById(req.userId)
                communityDao.insertActivityLog(
                    ActivityLogEntity(
                        id = CryptoUtils.generateId(),
                        roomId = room.id,
                        userId = req.userId,
                        actionType = "MEMBER_APPROVED",
                        summaryArabic = "تمت الموافقة على انضمام ${joiner?.displayName ?: "عضو"}",
                        dayKey = todayKey(),
                        createdAt = now,
                    )
                )
            }
            communityDao.insertNotification(
                NotificationEntity(
                    id = CryptoUtils.generateId(),
                    userId = req.userId,
                    roomId = room.id,
                    type = "JOIN_REQUEST",
                    title = if (approve) "تم قبول انضمامك 🎉" else "تم رفض طلب الانضمام",
                    body = if (approve) "أهلاً بك في غرفة «${room.name}»!" else "تعذر قبول طلبك لغرفة «${room.name}»",
                    createdAt = now,
                )
            )
        }
        AppResult.Success(Unit)
    }

    suspend fun createInvitation(
        actorId: String,
        roomId: String,
        expireHours: Int?,
        maxUses: Int?,
        revokePrevious: Boolean = false,
    ): AppResult<RoomInvitationEntity> = withContext(Dispatchers.IO) {
        if (!canManageRoom(roomId, actorId)) {
            return@withContext AppResult.Error("صلاحياتك لا تسمح بإدارة الدعوات")
        }
        val now = System.currentTimeMillis()
        val code = generateUniqueCode()
        val invite = RoomInvitationEntity(
            id = CryptoUtils.generateId(),
            roomId = roomId,
            code = code,
            codeNormalized = CryptoUtils.normalizeCode(code),
            createdByUserId = actorId,
            expiresAt = expireHours?.let { now + it * 3600_000L },
            maxUses = maxUses,
            createdAt = now,
        )
        db.withTransaction {
            if (revokePrevious) dao.revokeAllRoomInvitations(roomId)
            dao.insertInvitation(invite)
        }
        AppResult.Success(invite)
    }

    suspend fun revokeInvitation(actorId: String, invitation: RoomInvitationEntity): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!canManageRoom(invitation.roomId, actorId)) {
                return@withContext AppResult.Error("ليست لديك صلاحية إلغاء الدعوة")
            }
            dao.updateInvitation(invitation.copy(isRevoked = true))
            AppResult.Success(Unit)
        }

    suspend fun updateRoomDetails(
        actorId: String,
        roomId: String,
        name: String,
        description: String,
        privacy: RoomPrivacy,
        memberLimit: Int,
        competitionType: CompetitionType,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (!isOwnerOrSuperAdmin(roomId, actorId)) {
            return@withContext AppResult.Error("فقط مالك الغرفة يمكنه تعديل الإعدادات الأساسية")
        }
        val room = dao.getRoomById(roomId) ?: return@withContext AppResult.Error("الغرفة غير موجودة")
        val cleanName = name.trim()
        if (cleanName.length < 2) return@withContext AppResult.Error("اسم الغرفة قصير جداً")
        dao.updateRoom(
            room.copy(
                name = cleanName,
                description = description.trim(),
                privacy = privacy.name,
                memberLimit = if (competitionType == CompetitionType.DUO) 2 else memberLimit.coerceIn(2, 200),
                competitionType = competitionType.name,
                updatedAt = System.currentTimeMillis(),
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun updateRoomSettings(actorId: String, settings: RoomSettingsEntity): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!canManageRoom(settings.roomId, actorId)) {
                return@withContext AppResult.Error("ليست لديك صلاحية تعديل إعدادات الغرفة")
            }
            dao.upsertRoomSettings(settings.copy(updatedAt = System.currentTimeMillis()))
            AppResult.Success(Unit)
        }

    suspend fun setMemberRole(actorId: String, roomId: String, targetUserId: String, newRole: RoomRole): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!isOwnerOrSuperAdmin(roomId, actorId)) {
                return@withContext AppResult.Error("فقط مالك الغرفة يمكنه تعديل صلاحيات الأعضاء")
            }
            if (newRole == RoomRole.OWNER) {
                return@withContext AppResult.Error("استخدم خيار نقل الملكية لتعيين مالك جديد")
            }
            val member = dao.getRoomMember(roomId, targetUserId) ?: return@withContext AppResult.Error("العضو غير موجود")
            if (member.role == RoomRole.OWNER.name) {
                return@withContext AppResult.Error("لا يمكن تعديل دور مالك الغرفة بهذه الطريقة")
            }
            dao.upsertRoomMember(member.copy(role = newRole.name))
            AppResult.Success(Unit)
        }

    suspend fun transferOwnership(actorId: String, roomId: String, newOwnerId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!isOwnerOrSuperAdmin(roomId, actorId)) {
                return@withContext AppResult.Error("فقط مالك الغرفة يمكنه نقل الملكية")
            }
            val room = dao.getRoomById(roomId) ?: return@withContext AppResult.Error("الغرفة غير موجودة")
            val target = dao.getRoomMember(roomId, newOwnerId) ?: return@withContext AppResult.Error("العضو المستهدف غير موجود")
            val currentOwner = dao.getRoomMember(roomId, room.ownerId)
            db.withTransaction {
                if (currentOwner != null && currentOwner.userId != newOwnerId) {
                    dao.upsertRoomMember(currentOwner.copy(role = RoomRole.ADMIN.name))
                }
                dao.upsertRoomMember(target.copy(role = RoomRole.OWNER.name))
                dao.updateRoom(room.copy(ownerId = newOwnerId, updatedAt = System.currentTimeMillis()))
            }
            AppResult.Success(Unit)
        }

    suspend fun removeMember(actorId: String, roomId: String, targetUserId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!canManageRoom(roomId, actorId)) {
                return@withContext AppResult.Error("ليست لديك صلاحية إزالة الأعضاء")
            }
            val target = dao.getRoomMember(roomId, targetUserId) ?: return@withContext AppResult.Error("العضو غير موجود")
            if (target.role == RoomRole.OWNER.name) {
                return@withContext AppResult.Error("لا يمكن إزالة مالك الغرفة")
            }
            dao.removeRoomMember(roomId, targetUserId)
            AppResult.Success(Unit)
        }

    suspend fun leaveRoom(userId: String, roomId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        val member = dao.getRoomMember(roomId, userId) ?: return@withContext AppResult.Error("لست عضواً في هذه الغرفة")
        if (member.role == RoomRole.OWNER.name) {
            return@withContext AppResult.Error("بصفتك مالك الغرفة، انقل الملكية أولاً أو أغلق الغرفة")
        }
        dao.removeRoomMember(roomId, userId)
        AppResult.Success(Unit)
    }

    suspend fun closeOrDeleteRoom(actorId: String, roomId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (!isOwnerOrSuperAdmin(roomId, actorId)) {
            return@withContext AppResult.Error("فقط مالك الغرفة أو المدير العام يمكنه حذفها")
        }
        db.withTransaction {
            dao.deleteRoomMembers(roomId)
            dao.deleteRoomInvitations(roomId)
            dao.deleteRoomJoinRequests(roomId)
            dao.deleteRoomSettings(roomId)
            dao.deleteRoom(roomId)
        }
        AppResult.Success(Unit)
    }

    suspend fun createTeam(actorId: String, roomId: String, name: String, colorKey: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!canManageRoom(roomId, actorId)) return@withContext AppResult.Error("صلاحيات غير كافية")
            if (name.isBlank()) return@withContext AppResult.Error("أدخل اسم الفريق")
            dao.insertTeam(RoomTeamEntity(CryptoUtils.generateId(), roomId, name.trim(), colorKey))
            AppResult.Success(Unit)
        }

    suspend fun assignMemberTeam(actorId: String, roomId: String, targetUserId: String, teamId: String?): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!canManageRoom(roomId, actorId)) return@withContext AppResult.Error("صلاحيات غير كافية")
            dao.assignMemberTeam(roomId, targetUserId, teamId)
            AppResult.Success(Unit)
        }

    private suspend fun isOwnerOrSuperAdmin(roomId: String, userId: String): Boolean {
        val user = dao.getUserById(userId) ?: return false
        if (user.globalRole == "SUPER_ADMIN") return true
        val member = dao.getRoomMember(roomId, userId) ?: return false
        return member.role == RoomRole.OWNER.name
    }

    suspend fun canManageRoom(roomId: String, userId: String): Boolean {
        val user = dao.getUserById(userId) ?: return false
        if (user.globalRole == "SUPER_ADMIN") return true
        val member = dao.getRoomMember(roomId, userId) ?: return false
        return member.role == RoomRole.OWNER.name || member.role == RoomRole.ADMIN.name
    }

    private suspend fun generateUniqueCode(): String {
        repeat(10) {
            val candidate = CryptoUtils.generateInviteCode(8)
            if (dao.getInvitationByCode(CryptoUtils.normalizeCode(candidate)) == null) return candidate
        }
        return CryptoUtils.generateInviteCode(10)
    }

    companion object {
        fun todayKey(timeMs: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMs))
    }
}
