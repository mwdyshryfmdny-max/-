package com.example.data.model

import com.example.data.local.UserEntity

/** Safe projection that never exposes password hashes or recovery secrets. */
data class PublicUser(
    val id: String,
    val username: String,
    val displayName: String,
    val avatarUri: String?,
    val globalRole: GlobalRole,
    val accountStatus: AccountStatus,
    val profileTitle: ProfileTitle,
    val profileFrame: ProfileFrame,
    val profileBackground: String,
    val restModeEnabled: Boolean,
    val createdAt: Long,
) {
    val isSuperAdmin: Boolean get() = globalRole == GlobalRole.SUPER_ADMIN
}

fun UserEntity.toPublicUser(): PublicUser = PublicUser(
    id = id,
    username = username,
    displayName = displayName,
    avatarUri = avatarUri,
    globalRole = runCatching { GlobalRole.valueOf(globalRole) }.getOrDefault(GlobalRole.USER),
    accountStatus = runCatching { AccountStatus.valueOf(accountStatus) }.getOrDefault(AccountStatus.ACTIVE),
    profileTitle = runCatching { ProfileTitle.valueOf(profileTitle) }.getOrDefault(ProfileTitle.NEWCOMER),
    profileFrame = runCatching { ProfileFrame.valueOf(profileFrame) }.getOrDefault(ProfileFrame.GOLD),
    profileBackground = profileBackground,
    restModeEnabled = restModeEnabled,
    createdAt = createdAt,
)

data class RegistrationSuccess(
    val user: PublicUser,
    val recoveryCode: String,
)

data class RoomMemberUi(
    val user: PublicUser,
    val role: RoomRole,
    val teamId: String?,
    val teamName: String?,
    val joinedAt: Long,
    val pointsInRoom: Int,
    val completedTasksInRoom: Int,
)

data class LeaderboardEntry(
    val rank: Int,
    val user: PublicUser,
    val role: RoomRole,
    val teamName: String?,
    val points: Int,
    val completedTasks: Int,
    val pendingTasks: Int,
    val differenceFromFirst: Int,
    val isCurrentUser: Boolean,
)

data class TeamLeaderboardEntry(
    val rank: Int,
    val teamId: String,
    val teamName: String,
    val totalPoints: Int,
    val memberCount: Int,
)

data class WeeklyReportSummary(
    val completedThisWeek: Int,
    val pendingTasks: Int,
    val postponedTasks: Int,
    val pointsEarnedThisWeek: Int,
    val roomTotalCompleted: Int,
    val roomTotalPending: Int,
    val activeStreakDays: Int,
)

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String) : AppResult<Nothing>
}
