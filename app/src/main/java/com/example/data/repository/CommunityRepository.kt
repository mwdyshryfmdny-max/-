package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AchievementEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PollVoteEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RewardVaultEntity
import com.example.data.local.RoomAnnouncementEntity
import com.example.data.local.RoomPollEntity
import com.example.data.local.RoomSeasonEntity
import com.example.data.local.SharedGoalEntity
import com.example.data.local.TournamentEntity
import com.example.data.model.AppResult
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CommunityRepository(private val db: AlMorakmeenDatabase) {
    private val authDao = db.authRoomDao()
    private val dao = db.communityAdminDao()
    private val taskDao = db.taskPointsDao()

    fun observeGroupMessages(roomId: String): Flow<List<MessageEntity>> = dao.observeGroupMessages(roomId)
    fun observePrivateMessages(roomId: String, userA: String, userB: String): Flow<List<MessageEntity>> =
        dao.observePrivateMessages(roomId, userA, userB)
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> = dao.observeNotifications(userId)
    fun observeUnreadCount(userId: String): Flow<Int> = dao.observeUnreadNotificationsCount(userId)
    fun observeAnnouncements(roomId: String): Flow<List<RoomAnnouncementEntity>> = dao.observeAnnouncementsForRoom(roomId)
    fun observeActivityLogs(roomId: String): Flow<List<ActivityLogEntity>> = dao.observeActivityLogs(roomId)
    fun observeActiveDays(userId: String): Flow<List<String>> = dao.observeUserActiveDays(userId)
    fun observeSeasons(roomId: String): Flow<List<RoomSeasonEntity>> = dao.observeSeasons(roomId)
    fun observePolls(roomId: String): Flow<List<RoomPollEntity>> = dao.observePolls(roomId)
    fun observePollVotes(roomId: String): Flow<List<PollVoteEntity>> = dao.observePollVotes(roomId)
    fun observeSharedGoals(roomId: String): Flow<List<SharedGoalEntity>> = dao.observeSharedGoals(roomId)
    fun observeTournaments(roomId: String): Flow<List<TournamentEntity>> = dao.observeTournaments(roomId)
    fun observeRewardVault(roomId: String): Flow<List<RewardVaultEntity>> = dao.observeRewardVault(roomId)

    suspend fun sendMessage(
        senderId: String,
        roomId: String,
        body: String,
        recipientUserId: String? = null,
        isMotivational: Boolean = false,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val clean = body.trim()
        if (clean.isEmpty()) return@withContext AppResult.Error("اكتب رسالتك أولاً")
        if (authDao.getRoomMember(roomId, senderId) == null) {
            return@withContext AppResult.Error("لست عضواً في هذه الغرفة")
        }
        if (recipientUserId != null) {
            val settings = authDao.getRoomSettings(roomId)
            if (settings?.allowPrivateMessages == false) {
                return@withContext AppResult.Error("الرسائل الخاصة معطّلة في هذه الغرفة")
            }
            if (authDao.getRoomMember(roomId, recipientUserId) == null) {
                return@withContext AppResult.Error("المستلم ليس عضواً في نفس الغرفة")
            }
        }
        val now = System.currentTimeMillis()
        val senderName = authDao.getUserById(senderId)?.displayName ?: "عضو"
        dao.insertMessage(
            MessageEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                senderUserId = senderId,
                recipientUserId = recipientUserId,
                body = clean,
                isMotivational = isMotivational,
                isRead = false,
                createdAt = now,
            )
        )
        if (recipientUserId != null) {
            dao.insertNotification(
                NotificationEntity(
                    id = CryptoUtils.generateId(),
                    userId = recipientUserId,
                    roomId = roomId,
                    type = "MESSAGE",
                    title = "رسالة خاصة من $senderName",
                    body = clean.take(60),
                    createdAt = now,
                )
            )
        }
        AppResult.Success(Unit)
    }

    suspend fun markPrivateRead(roomId: String, readerId: String, senderId: String) = withContext(Dispatchers.IO) {
        dao.markPrivateMessagesRead(roomId, readerId, senderId)
    }

    suspend fun postAnnouncement(
        actorId: String,
        roomId: String,
        title: String,
        body: String,
        isPinned: Boolean = false,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
        if (member.role == "MEMBER") {
            return@withContext AppResult.Error("نشر الإعلانات متاح لمالك ومشرفي الغرفة")
        }
        if (title.isBlank() || body.isBlank()) {
            return@withContext AppResult.Error("يرجى إدخال عنوان الإعلان ومحتواه")
        }
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.insertAnnouncement(
                RoomAnnouncementEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    authorUserId = actorId,
                    title = title.trim(),
                    body = body.trim(),
                    isPinned = isPinned,
                    isGlobal = false,
                    createdAt = now,
                )
            )
            authDao.getRoomMembersOnce(roomId).filter { it.userId != actorId }.forEach { m ->
                dao.insertNotification(
                    NotificationEntity(
                        id = CryptoUtils.generateId(),
                        userId = m.userId,
                        roomId = roomId,
                        type = "ANNOUNCEMENT",
                        title = "إعلان غرفة: ${title.trim()}",
                        body = body.trim().take(80),
                        createdAt = now,
                    )
                )
            }
        }
        AppResult.Success(Unit)
    }

    suspend fun createPoll(
        actorId: String,
        roomId: String,
        question: String,
        options: List<String>,
        category: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
        val settings = authDao.getRoomSettings(roomId)
        if (member.role == "MEMBER" && settings?.allowMembersCreatePolls == false) {
            return@withContext AppResult.Error("إنشاء التصويتات متاح لإدارة الغرفة فقط")
        }
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (question.isBlank() || cleanOpts.size < 2) {
            return@withContext AppResult.Error("أدخل سؤالاً وخيارين على الأقل")
        }
        dao.insertPoll(
            RoomPollEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                createdByUserId = actorId,
                question = question.trim(),
                optionsJson = cleanOpts.joinToString("|||"),
                category = category,
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun votePoll(actorId: String, roomId: String, pollId: String, optionIndex: Int): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (authDao.getRoomMember(roomId, actorId) == null) return@withContext AppResult.Error("غير مصرح")
            dao.upsertPollVote(PollVoteEntity(pollId, roomId, actorId, optionIndex))
            AppResult.Success(Unit)
        }

    suspend fun createSharedGoal(
        actorId: String,
        roomId: String,
        title: String,
        targetValue: Int,
        unitLabel: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (authDao.getRoomMember(roomId, actorId) == null) return@withContext AppResult.Error("غير مصرح")
        if (title.isBlank()) return@withContext AppResult.Error("أدخل عنوان الهدف الجماعي")
        dao.insertSharedGoal(
            SharedGoalEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                title = title.trim(),
                targetValue = targetValue.coerceIn(1, 5000),
                unitLabel = unitLabel.trim().ifEmpty { "مهمة" },
                createdByUserId = actorId,
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun contributeSharedGoal(actorId: String, roomId: String, goalId: String, delta: Int = 1): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            if (authDao.getRoomMember(roomId, actorId) == null) return@withContext AppResult.Error("غير مصرح")
            val goal = dao.getSharedGoal(roomId, goalId) ?: return@withContext AppResult.Error("الهدف غير موجود")
            val next = (goal.currentValue + delta).coerceAtMost(goal.targetValue)
            val achieved = next >= goal.targetValue
            val now = System.currentTimeMillis()
            db.withTransaction {
                dao.updateSharedGoal(goal.copy(currentValue = next, isAchieved = achieved))
                if (achieved && !goal.isAchieved) {
                    taskDao.insertAchievement(
                        AchievementEntity(
                            userId = actorId,
                            roomId = roomId,
                            badgeCode = "TEAM_GOAL_${goal.id.take(6)}",
                            titleArabic = "صانع الهدف المشترك",
                            descriptionArabic = "المساهمة في تحقيق «${goal.title}»",
                            iconKey = "TEAM",
                            earnedAt = now,
                        )
                    )
                }
                dao.insertActivityLog(
                    ActivityLogEntity(
                        id = CryptoUtils.generateId(),
                        roomId = roomId,
                        userId = actorId,
                        actionType = "GOAL_PROGRESS",
                        summaryArabic = "ساهم في هدف «${goal.title}» ($next/${goal.targetValue})",
                        dayKey = RoomRepository.todayKey(now),
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(Unit)
        }

    suspend fun createSeason(actorId: String, roomId: String, name: String, durationDays: Int): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val member = authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
            if (member.role == "MEMBER") return@withContext AppResult.Error("إدارة المواسم لمالك ومشرفي الغرفة فقط")
            val now = System.currentTimeMillis()
            dao.insertSeason(
                RoomSeasonEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    name = name.trim().ifEmpty { "موسم جديد" },
                    startsAt = now,
                    endsAt = now + durationDays.coerceIn(7, 365) * 24L * 3600_000L,
                    createdAt = now,
                )
            )
            AppResult.Success(Unit)
        }

    suspend fun createTournament(
        actorId: String,
        roomId: String,
        title: String,
        format: String,
        participantA: String,
        participantB: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (authDao.getRoomMember(roomId, actorId) == null) return@withContext AppResult.Error("غير مصرح")
        if (title.isBlank() || participantA.isBlank() || participantB.isBlank()) {
            return@withContext AppResult.Error("أكمل بيانات البطولة والمتنافسين")
        }
        dao.insertTournament(
            TournamentEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                title = title.trim(),
                format = format,
                participantA = participantA.trim(),
                participantB = participantB.trim(),
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun updateTournamentScore(
        actorId: String,
        tournament: TournamentEntity,
        scoreA: Int,
        scoreB: Int,
        finish: Boolean,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(tournament.roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
        if (member.role == "MEMBER") return@withContext AppResult.Error("تحديث النتائج متاح لإدارة الغرفة فقط")
        val winner = if (finish) {
            when {
                scoreA > scoreB -> tournament.participantA
                scoreB > scoreA -> tournament.participantB
                else -> "تعادل"
            }
        } else null
        dao.updateTournament(
            tournament.copy(
                scoreA = scoreA.coerceAtLeast(0),
                scoreB = scoreB.coerceAtLeast(0),
                winnerLabel = winner,
                status = if (finish) "FINISHED" else "ACTIVE",
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun addRewardVaultItem(
        actorId: String,
        roomId: String,
        title: String,
        description: String,
        pointsGoal: Int,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (authDao.getRoomMember(roomId, actorId) == null) return@withContext AppResult.Error("غير مصرح")
        if (title.isBlank()) return@withContext AppResult.Error("أدخل عنوان المكافأة الرمزية")
        dao.insertRewardVaultItem(
            RewardVaultEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                title = title.trim(),
                description = description.trim(),
                pointsGoal = pointsGoal.coerceIn(10, 5000),
                proposedByUserId = actorId,
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun submitReport(
        reporterId: String,
        roomId: String?,
        targetUserId: String?,
        targetMessageId: String?,
        reason: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (reason.trim().length < 5) return@withContext AppResult.Error("يرجى توضيح سبب البلاغ (5 أحرف على الأقل)")
        dao.insertReport(
            ReportEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                reporterUserId = reporterId,
                targetUserId = targetUserId,
                targetMessageId = targetMessageId,
                reason = reason.trim(),
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun markNotificationRead(userId: String, id: String) = withContext(Dispatchers.IO) {
        dao.markNotificationRead(userId, id)
    }

    suspend fun markAllNotificationsRead(userId: String) = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead(userId)
    }
}
