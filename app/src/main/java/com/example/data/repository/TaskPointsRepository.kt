package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AchievementEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.ChallengeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PointTransactionEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskSubtaskEntity
import com.example.data.model.AppResult
import com.example.data.model.TaskDifficulty
import com.example.data.model.TaskRecurrence
import com.example.data.model.TaskStatus
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TaskPointsRepository(private val db: AlMorakmeenDatabase) {
    private val authDao = db.authRoomDao()
    private val dao = db.taskPointsDao()
    private val communityDao = db.communityAdminDao()

    fun observeTasksForRoom(roomId: String): Flow<List<TaskEntity>> = dao.observeTasksForRoom(roomId)
    fun observeSubtasksForRoom(roomId: String): Flow<List<TaskSubtaskEntity>> = dao.observeSubtasksForRoom(roomId)
    fun observePointHistory(roomId: String): Flow<List<PointTransactionEntity>> = dao.observePointHistoryForRoom(roomId)
    fun observeTotalPointsAllRooms(userId: String): Flow<Int> = dao.observeTotalUserPointsAllRooms(userId)
    fun observeAchievements(userId: String): Flow<List<AchievementEntity>> = dao.observeAchievementsForUser(userId)
    fun observeChallenges(roomId: String): Flow<List<ChallengeEntity>> = dao.observeChallengesForRoom(roomId)

    suspend fun createTask(
        actorId: String,
        roomId: String,
        title: String,
        description: String,
        category: String,
        difficulty: TaskDifficulty,
        recurrence: TaskRecurrence,
        isShared: Boolean,
        assignedUserId: String,
        deadlineAt: Long?,
        notes: String,
        proofUri: String?,
        subtasks: List<String> = emptyList(),
    ): AppResult<TaskEntity> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(roomId, actorId)
            ?: return@withContext AppResult.Error("يجب أن تكون عضواً في الغرفة لإضافة المهام")
        val settings = authDao.getRoomSettings(roomId)
        if (member.role == "MEMBER" && settings?.allowMembersCreateTasks == false) {
            return@withContext AppResult.Error("إنشاء المهام محصور على إدارة الغرفة حالياً")
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) return@withContext AppResult.Error("يرجى كتابة عنوان واضح للمهمة")

        val now = System.currentTimeMillis()
        val taskId = CryptoUtils.generateId()
        val task = TaskEntity(
            id = taskId,
            roomId = roomId,
            title = cleanTitle,
            description = description.trim(),
            category = category.trim().ifEmpty { "عام" },
            difficulty = difficulty.name,
            pointValue = difficulty.defaultPoints, // enforced server/repository-side, never spoofed
            status = TaskStatus.NOT_STARTED.name,
            recurrence = recurrence.name,
            isShared = isShared,
            assignedUserId = assignedUserId.ifEmpty { actorId },
            createdByUserId = actorId,
            notes = notes.trim(),
            proofUri = proofUri,
            deadlineAt = deadlineAt,
            createdAt = now,
        )
        db.withTransaction {
            dao.insertTask(task)
            subtasks.map { it.trim() }.filter { it.isNotEmpty() }.forEach { subTitle ->
                dao.insertSubtask(
                    TaskSubtaskEntity(
                        id = CryptoUtils.generateId(),
                        taskId = taskId,
                        roomId = roomId,
                        title = subTitle,
                        createdAt = now,
                    )
                )
            }
            communityDao.insertActivityLog(
                ActivityLogEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    userId = actorId,
                    actionType = "TASK_CREATED",
                    summaryArabic = "أضاف مهمة جديدة: «$cleanTitle» (${difficulty.defaultPoints} نقطة)",
                    dayKey = RoomRepository.todayKey(now),
                    createdAt = now,
                )
            )
            if (assignedUserId.isNotEmpty() && assignedUserId != actorId) {
                communityDao.insertNotification(
                    NotificationEntity(
                        id = CryptoUtils.generateId(),
                        userId = assignedUserId,
                        roomId = roomId,
                        type = "TASK",
                        title = "مهمة جديدة مسندة إليك",
                        body = "«$cleanTitle» — بقيمة ${difficulty.defaultPoints} نقطة",
                        createdAt = now,
                    )
                )
            }
        }
        AppResult.Success(task)
    }

    suspend fun updateTaskDetails(
        actorId: String,
        roomId: String,
        taskId: String,
        title: String,
        description: String,
        category: String,
        difficulty: TaskDifficulty,
        notes: String,
        proofUri: String?,
        deadlineAt: Long?,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(roomId, actorId)
            ?: return@withContext AppResult.Error("غير مصرح")
        val task = dao.getTask(roomId, taskId) ?: return@withContext AppResult.Error("المهمة غير موجودة")
        val canEdit = task.createdByUserId == actorId || task.assignedUserId == actorId || member.role != "MEMBER"
        if (!canEdit) return@withContext AppResult.Error("ليست لديك صلاحية تعديل هذه المهمة")

        dao.updateTask(
            task.copy(
                title = title.trim().ifEmpty { task.title },
                description = description.trim(),
                category = category.trim().ifEmpty { task.category },
                difficulty = difficulty.name,
                // Keep original points if already completed so historical points remain fair
                pointValue = if (task.status == TaskStatus.COMPLETED.name) task.pointValue else difficulty.defaultPoints,
                notes = notes.trim(),
                proofUri = proofUri,
                deadlineAt = deadlineAt,
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun updateTaskStatus(
        actorId: String,
        roomId: String,
        taskId: String,
        newStatus: TaskStatus,
    ): AppResult<Int> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(roomId, actorId)
            ?: return@withContext AppResult.Error("يجب أن تكون عضواً في هذه الغرفة")
        val task = dao.getTask(roomId, taskId) ?: return@withContext AppResult.Error("المهمة غير موجودة")
        if (!task.isShared && task.assignedUserId != actorId && member.role == "MEMBER") {
            return@withContext AppResult.Error("يمكنك تعديل مهامك أو المهام المشتركة فقط")
        }

        val now = System.currentTimeMillis()
        val today = RoomRepository.todayKey(now)
        var awardedPoints = 0

        db.withTransaction {
            val updated = task.copy(
                status = newStatus.name,
                completedAt = if (newStatus == TaskStatus.COMPLETED) now else task.completedAt,
            )
            dao.updateTask(updated)

            if (newStatus == TaskStatus.COMPLETED) {
                val rewardKey = "TASK:$roomId:$taskId"
                val insertedId = dao.insertPointTransaction(
                    PointTransactionEntity(
                        id = CryptoUtils.generateId(),
                        roomId = roomId,
                        userId = actorId,
                        taskId = taskId,
                        deltaPoints = task.pointValue,
                        reason = "إنجاز مهمة: ${task.title}",
                        uniqueRewardKey = rewardKey,
                        createdAt = now,
                    )
                )
                if (insertedId != -1L) {
                    awardedPoints += task.pointValue
                    val actorName = authDao.getUserById(actorId)?.displayName ?: "عضو"
                    communityDao.insertActivityLog(
                        ActivityLogEntity(
                            id = CryptoUtils.generateId(),
                            roomId = roomId,
                            userId = actorId,
                            actionType = "TASK_COMPLETED",
                            summaryArabic = "أنجز $actorName مهمة «${task.title}» (+${task.pointValue} نقطة)",
                            dayKey = today,
                            createdAt = now,
                        )
                    )
                    // Check daily bonus: completing all daily tasks in this room
                    val roomTasks = dao.getTasksForRoomOnce(roomId)
                    val myDailyTasks = roomTasks.filter {
                        it.recurrence == TaskRecurrence.DAILY.name && (it.isShared || it.assignedUserId == actorId)
                    }
                    if (myDailyTasks.isNotEmpty() && myDailyTasks.all { it.status == TaskStatus.COMPLETED.name }) {
                        val bonusPoints = authDao.getRoomSettings(roomId)?.dailyBonusPoints ?: 10
                        val bonusKey = "DAILY_BONUS:$roomId:$actorId:$today"
                        val bonusRow = dao.insertPointTransaction(
                            PointTransactionEntity(
                                id = CryptoUtils.generateId(),
                                roomId = roomId,
                                userId = actorId,
                                deltaPoints = bonusPoints,
                                reason = "مكافأة إنجاز جميع المهام اليومية",
                                uniqueRewardKey = bonusKey,
                                createdAt = now,
                            )
                        )
                        if (bonusRow != -1L) awardedPoints += bonusPoints
                    }
                    evaluateAchievements(roomId, actorId, now)
                    communityDao.insertNotification(
                        NotificationEntity(
                            id = CryptoUtils.generateId(),
                            userId = actorId,
                            roomId = roomId,
                            type = "TASK",
                            title = "أحسنت! تم احتساب النقاط ✨",
                            body = "حصلت على +$awardedPoints نقطة لإنجاز «${task.title}»",
                            createdAt = now,
                        )
                    )
                }
            }
        }
        AppResult.Success(awardedPoints)
    }

    /** Rest-friendly postpone with zero point penalty. */
    suspend fun postponeTask(actorId: String, roomId: String, taskId: String, extraDays: Int = 1): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val task = dao.getTask(roomId, taskId) ?: return@withContext AppResult.Error("المهمة غير موجودة")
            val base = maxOf(task.deadlineAt ?: System.currentTimeMillis(), System.currentTimeMillis())
            val newDeadline = base + extraDays.coerceIn(1, 30) * 24L * 3600_000L
            dao.updateTask(
                task.copy(
                    deadlineAt = newDeadline,
                    postponedCount = task.postponedCount + 1,
                    status = if (task.status == TaskStatus.OVERDUE.name) TaskStatus.NOT_STARTED.name else task.status,
                )
            )
            AppResult.Success(Unit)
        }

    suspend fun deleteTask(actorId: String, roomId: String, taskId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val member = authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val task = dao.getTask(roomId, taskId) ?: return@withContext AppResult.Error("المهمة غير موجودة")
            if (task.createdByUserId != actorId && member.role == "MEMBER") {
                return@withContext AppResult.Error("يمكنك حذف المهام التي أنشأتها فقط")
            }
            db.withTransaction {
                dao.deleteSubtasksForTask(roomId, taskId)
                dao.deleteTask(roomId, taskId)
            }
            AppResult.Success(Unit)
        }

    suspend fun addSubtask(actorId: String, roomId: String, taskId: String, title: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val clean = title.trim()
            if (clean.isEmpty()) return@withContext AppResult.Error("أدخل عنوان الخطوة الفرعية")
            dao.insertSubtask(TaskSubtaskEntity(CryptoUtils.generateId(), taskId, roomId, clean))
            AppResult.Success(Unit)
        }

    suspend fun toggleSubtask(actorId: String, roomId: String, subtaskId: String, isDone: Boolean): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
            dao.toggleSubtask(roomId, subtaskId, isDone)
            AppResult.Success(Unit)
        }

    suspend fun createChallenge(
        actorId: String,
        roomId: String,
        title: String,
        description: String,
        type: String,
        targetCount: Int,
        rewardPoints: Int,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val member = authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
        if (member.role == "MEMBER") {
            return@withContext AppResult.Error("إنشاء التحديات متاح لمالك ومشرفي الغرفة")
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) return@withContext AppResult.Error("أدخل عنوان التحدي")
        val now = System.currentTimeMillis()
        dao.insertChallenge(
            ChallengeEntity(
                id = CryptoUtils.generateId(),
                roomId = roomId,
                title = cleanTitle,
                description = description.trim(),
                challengeType = type,
                targetCount = targetCount.coerceIn(1, 50),
                rewardPoints = rewardPoints.coerceIn(5, 100),
                isGlobal = false,
                isActive = true,
                createdByUserId = actorId,
                endsAt = now + 7L * 24 * 3600_000L,
                createdAt = now,
            )
        )
        AppResult.Success(Unit)
    }

    suspend fun claimChallengeReward(actorId: String, roomId: String, challengeId: String): AppResult<Int> =
        withContext(Dispatchers.IO) {
            authDao.getRoomMember(roomId, actorId) ?: return@withContext AppResult.Error("غير مصرح")
            val challenge = dao.getChallengeById(challengeId) ?: return@withContext AppResult.Error("التحدي غير موجود")
            if (!challenge.isGlobal && challenge.roomId != roomId) {
                return@withContext AppResult.Error("هذا التحدي يخص غرفة أخرى")
            }
            val key = "CHALLENGE:$roomId:$challengeId:$actorId"
            if (dao.countTransactionByKey(key) > 0) {
                return@withContext AppResult.Error("تم استلام مكافأة هذا التحدي بالفعل")
            }
            val now = System.currentTimeMillis()
            val row = dao.insertPointTransaction(
                PointTransactionEntity(
                    id = CryptoUtils.generateId(),
                    roomId = roomId,
                    userId = actorId,
                    challengeId = challengeId,
                    deltaPoints = challenge.rewardPoints,
                    reason = "إتمام تحدي: ${challenge.title}",
                    uniqueRewardKey = key,
                    createdAt = now,
                )
            )
            if (row == -1L) return@withContext AppResult.Error("تم استلام المكافأة مسبقاً")
            db.withTransaction {
                dao.insertAchievement(
                    AchievementEntity(
                        userId = actorId,
                        roomId = roomId,
                        badgeCode = "WEEKLY_CHALLENGE",
                        titleArabic = "بطل التحديات",
                        descriptionArabic = "إتمام تحدي أسبوعي بنجاح",
                        iconKey = "BOLT",
                        earnedAt = now,
                    )
                )
                communityDao.insertActivityLog(
                    ActivityLogEntity(
                        id = CryptoUtils.generateId(),
                        roomId = roomId,
                        userId = actorId,
                        actionType = "CHALLENGE_DONE",
                        summaryArabic = "أكمل تحدي «${challenge.title}» (+${challenge.rewardPoints} نقطة)",
                        dayKey = RoomRepository.todayKey(now),
                        createdAt = now,
                    )
                )
            }
            AppResult.Success(challenge.rewardPoints)
        }

    private suspend fun evaluateAchievements(roomId: String, userId: String, now: Long) {
        val totalInRoom = dao.getUserPointsInRoom(roomId, userId)
        val completedCount = dao.getTasksForRoomOnce(roomId).count {
            it.assignedUserId == userId && it.status == TaskStatus.COMPLETED.name
        }
        if (completedCount >= 1) {
            dao.insertAchievement(
                AchievementEntity(userId, roomId, "FIRST_TASK", "البداية القوية", "إنجاز أول مهمة بنجاح", "STAR", now)
            )
        }
        if (totalInRoom >= 100) {
            dao.insertAchievement(
                AchievementEntity(userId, roomId, "POINTS_100", "المئوية الذهبية", "الوصول إلى 100 نقطة في غرفة", "TROPHY", now)
            )
        }
        if (totalInRoom >= 300) {
            dao.insertAchievement(
                AchievementEntity(userId, roomId, "POINTS_300", "صانع الفارق", "الوصول إلى 300 نقطة في غرفة", "CROWN", now)
            )
        }
        val activeDays = communityDao.getUserActiveDaysInRoom(roomId, userId).size
        if (activeDays >= 7) {
            dao.insertAchievement(
                AchievementEntity(userId, roomId, "STREAK_7", "سلسلة 7 أيام", "الاستمرار بالنشاط لمدة 7 أيام", "FLAME", now)
            )
        }
    }
}
