package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["usernameNormalized"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val usernameNormalized: String,
    val displayName: String,
    val passwordHash: String,
    val avatarUri: String? = null,
    val globalRole: String = "USER",
    val accountStatus: String = "ACTIVE",
    val profileTitle: String = "NEWCOMER",
    val profileFrame: String = "GOLD",
    val profileBackground: String = "NAVY",
    val restModeEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "user_sessions",
    indices = [Index(value = ["tokenHash"], unique = true), Index(value = ["userId"])]
)
data class UserSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val tokenHash: String,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long,
    val isRevoked: Boolean = false,
)

@Entity(
    tableName = "recovery_codes",
    indices = [Index(value = ["userId"])]
)
data class RecoveryCodeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val codeHash: String,
    val isUsed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val usedAt: Long? = null,
)

@Entity(
    tableName = "login_attempts",
    indices = [Index(value = ["identifier", "purpose"])]
)
data class LoginAttemptEntity(
    @PrimaryKey val id: String,
    val identifier: String,
    val purpose: String, // "LOGIN" or "RECOVERY"
    val isSuccess: Boolean,
    val attemptedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "rooms",
    indices = [Index(value = ["ownerId"]), Index(value = ["status"])]
)
data class RoomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val logoUri: String? = null,
    val ownerId: String,
    val competitionType: String = "GROUP",
    val privacy: String = "APPROVAL_REQUIRED",
    val memberLimit: Int = 20,
    val status: String = "ACTIVE",
    val currentSeasonName: String = "الموسم الأول",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_members",
    primaryKeys = ["roomId", "userId"],
    indices = [Index(value = ["userId"]), Index(value = ["roomId"])]
)
data class RoomMemberEntity(
    val roomId: String,
    val userId: String,
    val role: String = "MEMBER", // OWNER, ADMIN, MEMBER
    val teamId: String? = null,
    val joinedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_teams",
    indices = [Index(value = ["roomId"])]
)
data class RoomTeamEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val name: String,
    val colorKey: String = "GOLD",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_invitations",
    indices = [Index(value = ["codeNormalized"], unique = true), Index(value = ["roomId"])]
)
data class RoomInvitationEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val code: String,
    val codeNormalized: String,
    val createdByUserId: String,
    val expiresAt: Long? = null,
    val isRevoked: Boolean = false,
    val useCount: Int = 0,
    val maxUses: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "room_join_requests",
    indices = [Index(value = ["roomId", "userId"]), Index(value = ["roomId", "status"])]
)
data class RoomJoinRequestEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val userId: String,
    val invitationCodeUsed: String,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val reviewedByUserId: String? = null,
    val requestedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
)

@Entity(tableName = "room_settings")
data class RoomSettingsEntity(
    @PrimaryKey val roomId: String,
    val allowMembersCreateTasks: Boolean = true,
    val allowMembersCreatePolls: Boolean = true,
    val allowPrivateMessages: Boolean = true,
    val dailyBonusPoints: Int = 10,
    val restFriendlyMode: Boolean = true,
    val requireProofForMajor: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)
