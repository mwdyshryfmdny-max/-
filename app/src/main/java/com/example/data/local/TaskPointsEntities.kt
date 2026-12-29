package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["roomId"]), Index(value = ["assignedUserId"]), Index(value = ["status"])]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val title: String,
    val description: String = "",
    val category: String = "عام",
    val difficulty: String = "MEDIUM",
    val pointValue: Int = 10,
    val status: String = "NOT_STARTED",
    val recurrence: String = "NONE",
    val isShared: Boolean = false,
    val assignedUserId: String,
    val createdByUserId: String,
    val notes: String = "",
    val proofUri: String? = null,
    val deadlineAt: Long? = null,
    val reminderAt: Long? = null,
    val postponedCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)

@Entity(
    tableName = "task_subtasks",
    indices = [Index(value = ["taskId"]), Index(value = ["roomId"])]
)
data class TaskSubtaskEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val roomId: String,
    val title: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "points_history",
    indices = [
        Index(value = ["roomId", "userId"]),
        Index(value = ["roomId", "createdAt"]),
        Index(value = ["uniqueRewardKey"], unique = true)
    ]
)
data class PointTransactionEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val userId: String,
    val taskId: String? = null,
    val challengeId: String? = null,
    val deltaPoints: Int,
    val reason: String,
    val uniqueRewardKey: String, // prevents duplicate rewards atomically
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "achievements",
    primaryKeys = ["userId", "roomId", "badgeCode"],
    indices = [Index(value = ["userId"])]
)
data class AchievementEntity(
    val userId: String,
    val roomId: String,
    val badgeCode: String,
    val titleArabic: String,
    val descriptionArabic: String,
    val iconKey: String,
    val earnedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "challenges",
    indices = [Index(value = ["roomId"]), Index(value = ["isGlobal"])]
)
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val roomId: String, // "GLOBAL" when created by Super Admin
    val title: String,
    val description: String,
    val challengeType: String = "WEEKLY",
    val targetCount: Int = 3,
    val rewardPoints: Int = 40,
    val isGlobal: Boolean = false,
    val isActive: Boolean = true,
    val createdByUserId: String,
    val endsAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
