package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index(value = ["roomId", "createdAt"]), Index(value = ["recipientUserId"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val senderUserId: String,
    val recipientUserId: String? = null, // null = group room chat
    val body: String,
    val isMotivational: Boolean = false,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val roomId: String? = null,
    val type: String, // INVITE, JOIN_REQUEST, TASK, MESSAGE, CHALLENGE, ANNOUNCEMENT, COMPETITION, ADMIN
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "activity_logs",
    indices = [Index(value = ["roomId", "createdAt"]), Index(value = ["userId", "createdAt"])]
)
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val userId: String,
    val actionType: String,
    val summaryArabic: String,
    val dayKey: String, // yyyy-MM-dd for streak & calendar
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_announcements",
    indices = [Index(value = ["roomId", "createdAt"])]
)
data class RoomAnnouncementEntity(
    @PrimaryKey val id: String,
    val roomId: String, // "GLOBAL" for platform-wide announcements
    val authorUserId: String,
    val title: String,
    val body: String,
    val isPinned: Boolean = false,
    val isGlobal: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_seasons",
    indices = [Index(value = ["roomId"])]
)
data class RoomSeasonEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val name: String,
    val startsAt: Long,
    val endsAt: Long,
    val isArchived: Boolean = false,
    val winnerDisplayName: String? = null,
    val winnerPoints: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_polls",
    indices = [Index(value = ["roomId"])]
)
data class RoomPollEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val createdByUserId: String,
    val question: String,
    val optionsJson: String, // "|||" separated choices
    val category: String = "تحدي", // تحدي / مكافأة / نشاط
    val isOpen: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "poll_votes",
    primaryKeys = ["pollId", "userId"],
    indices = [Index(value = ["roomId"])]
)
data class PollVoteEntity(
    val pollId: String,
    val roomId: String,
    val userId: String,
    val optionIndex: Int,
    val votedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "shared_goals",
    indices = [Index(value = ["roomId"])]
)
data class SharedGoalEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val title: String,
    val targetValue: Int,
    val currentValue: Int = 0,
    val unitLabel: String = "مهمة",
    val rewardBadge: String = "إنجاز جماعي",
    val isAchieved: Boolean = false,
    val createdByUserId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "tournaments",
    indices = [Index(value = ["roomId"])]
)
data class TournamentEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val title: String,
    val format: String = "INDIVIDUAL", // INDIVIDUAL, TEAM, INTER_ROOM
    val participantA: String,
    val participantB: String,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val winnerLabel: String? = null,
    val status: String = "ACTIVE", // ACTIVE, FINISHED
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "reward_vault",
    indices = [Index(value = ["roomId"])]
)
data class RewardVaultEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val title: String,
    val description: String,
    val pointsGoal: Int,
    val proposedByUserId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "reports",
    indices = [Index(value = ["status", "createdAt"])]
)
data class ReportEntity(
    @PrimaryKey val id: String,
    val roomId: String?,
    val reporterUserId: String,
    val targetUserId: String? = null,
    val targetMessageId: String? = null,
    val reason: String,
    val status: String = "OPEN",
    val resolutionNote: String? = null,
    val resolvedByUserId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
)

@Entity(tableName = "widget_settings")
data class WidgetSettingsEntity(
    @PrimaryKey val appWidgetId: Int,
    val roomId: String,
    val userId: String,
    val widgetSize: String, // SMALL, MEDIUM, LARGE
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "admin_audit_logs",
    indices = [Index(value = ["createdAt"])]
)
data class AdminAuditLogEntity(
    @PrimaryKey val id: String,
    val actorUserId: String,
    val actorDisplayName: String,
    val action: String,
    val targetType: String,
    val targetId: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis(),
)
