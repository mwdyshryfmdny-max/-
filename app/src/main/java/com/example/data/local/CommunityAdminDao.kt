package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CommunityAdminDao {
    // Messages
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND recipientUserId IS NULL ORDER BY createdAt ASC")
    fun observeGroupMessages(roomId: String): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT * FROM messages
        WHERE roomId = :roomId
          AND recipientUserId IS NOT NULL
          AND ((senderUserId = :userA AND recipientUserId = :userB)
               OR (senderUserId = :userB AND recipientUserId = :userA))
        ORDER BY createdAt ASC
        """
    )
    fun observePrivateMessages(roomId: String, userA: String, userB: String): Flow<List<MessageEntity>>

    @Query("UPDATE messages SET isRead = 1 WHERE roomId = :roomId AND recipientUserId = :readerId AND senderUserId = :senderId AND isRead = 0")
    suspend fun markPrivateMessagesRead(roomId: String, readerId: String, senderId: String)

    // Notifications
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND isRead = 0")
    fun observeUnreadNotificationsCount(userId: String): Flow<Int>

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id AND userId = :userId")
    suspend fun markNotificationRead(userId: String, id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // Activity Logs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity)

    @Query("SELECT * FROM activity_logs WHERE roomId = :roomId ORDER BY createdAt DESC LIMIT 60")
    fun observeActivityLogs(roomId: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE roomId = :roomId ORDER BY createdAt DESC LIMIT 3")
    suspend fun getRecentActivityLogsOnce(roomId: String): List<ActivityLogEntity>

    @Query("SELECT DISTINCT dayKey FROM activity_logs WHERE userId = :userId ORDER BY dayKey DESC")
    fun observeUserActiveDays(userId: String): Flow<List<String>>

    @Query("SELECT DISTINCT dayKey FROM activity_logs WHERE roomId = :roomId AND userId = :userId ORDER BY dayKey DESC")
    suspend fun getUserActiveDaysInRoom(roomId: String, userId: String): List<String>

    // Announcements
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: RoomAnnouncementEntity)

    @Query("SELECT * FROM room_announcements WHERE roomId = :roomId OR isGlobal = 1 ORDER BY isGlobal DESC, isPinned DESC, createdAt DESC")
    fun observeAnnouncementsForRoom(roomId: String): Flow<List<RoomAnnouncementEntity>>

    @Query("SELECT * FROM room_announcements WHERE isGlobal = 1 ORDER BY createdAt DESC")
    fun observeGlobalAnnouncements(): Flow<List<RoomAnnouncementEntity>>

    // Seasons
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeason(season: RoomSeasonEntity)

    @Update
    suspend fun updateSeason(season: RoomSeasonEntity)

    @Query("SELECT * FROM room_seasons WHERE roomId = :roomId ORDER BY isArchived ASC, createdAt DESC")
    fun observeSeasons(roomId: String): Flow<List<RoomSeasonEntity>>

    // Polls & Votes
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoll(poll: RoomPollEntity)

    @Query("UPDATE room_polls SET isOpen = :isOpen WHERE id = :pollId AND roomId = :roomId")
    suspend fun setPollOpen(roomId: String, pollId: String, isOpen: Boolean)

    @Query("SELECT * FROM room_polls WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun observePolls(roomId: String): Flow<List<RoomPollEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPollVote(vote: PollVoteEntity)

    @Query("SELECT * FROM poll_votes WHERE roomId = :roomId")
    fun observePollVotes(roomId: String): Flow<List<PollVoteEntity>>

    // Shared Goals
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSharedGoal(goal: SharedGoalEntity)

    @Update
    suspend fun updateSharedGoal(goal: SharedGoalEntity)

    @Query("SELECT * FROM shared_goals WHERE roomId = :roomId ORDER BY isAchieved ASC, createdAt DESC")
    fun observeSharedGoals(roomId: String): Flow<List<SharedGoalEntity>>

    @Query("SELECT * FROM shared_goals WHERE id = :id AND roomId = :roomId LIMIT 1")
    suspend fun getSharedGoal(roomId: String, id: String): SharedGoalEntity?

    // Tournaments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournament(tournament: TournamentEntity)

    @Update
    suspend fun updateTournament(tournament: TournamentEntity)

    @Query("SELECT * FROM tournaments WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun observeTournaments(roomId: String): Flow<List<TournamentEntity>>

    // Reward Vault
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewardVaultItem(item: RewardVaultEntity)

    @Query("SELECT * FROM reward_vault WHERE roomId = :roomId ORDER BY pointsGoal ASC")
    fun observeRewardVault(roomId: String): Flow<List<RewardVaultEntity>>

    @Query("DELETE FROM reward_vault WHERE id = :id AND roomId = :roomId")
    suspend fun deleteRewardVaultItem(roomId: String, id: String)

    // Reports
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Update
    suspend fun updateReport(report: ReportEntity)

    @Query("SELECT * FROM reports ORDER BY CASE status WHEN 'OPEN' THEN 0 ELSE 1 END, createdAt DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: String): ReportEntity?

    @Query("SELECT COUNT(*) FROM reports WHERE status = 'OPEN'")
    fun observeOpenReportsCount(): Flow<Int>

    // Widget Settings
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidgetSetting(setting: WidgetSettingsEntity)

    @Query("SELECT * FROM widget_settings WHERE appWidgetId = :widgetId LIMIT 1")
    suspend fun getWidgetSetting(widgetId: Int): WidgetSettingsEntity?

    @Query("DELETE FROM widget_settings WHERE appWidgetId = :widgetId")
    suspend fun deleteWidgetSetting(widgetId: Int)

    @Query("SELECT * FROM widget_settings")
    suspend fun getAllWidgetSettings(): List<WidgetSettingsEntity>

    // Admin Audit Logs (append-only)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AdminAuditLogEntity)

    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AdminAuditLogEntity>>

    // App Settings
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppSetting(setting: AppSettingEntity)

    @Query("SELECT * FROM app_settings ORDER BY key ASC")
    fun observeAppSettings(): Flow<List<AppSettingEntity>>

    @Query("SELECT value FROM app_settings WHERE key = :key LIMIT 1")
    suspend fun getAppSettingValue(key: String): String?
}
