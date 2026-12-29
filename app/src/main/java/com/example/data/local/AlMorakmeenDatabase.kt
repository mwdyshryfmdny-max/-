package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        UserSessionEntity::class,
        RecoveryCodeEntity::class,
        LoginAttemptEntity::class,
        RoomEntity::class,
        RoomMemberEntity::class,
        RoomTeamEntity::class,
        RoomInvitationEntity::class,
        RoomJoinRequestEntity::class,
        RoomSettingsEntity::class,
        TaskEntity::class,
        TaskSubtaskEntity::class,
        PointTransactionEntity::class,
        AchievementEntity::class,
        ChallengeEntity::class,
        MessageEntity::class,
        NotificationEntity::class,
        ActivityLogEntity::class,
        RoomAnnouncementEntity::class,
        RoomSeasonEntity::class,
        RoomPollEntity::class,
        PollVoteEntity::class,
        SharedGoalEntity::class,
        TournamentEntity::class,
        RewardVaultEntity::class,
        ReportEntity::class,
        WidgetSettingsEntity::class,
        AdminAuditLogEntity::class,
        AppSettingEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AlMorakmeenDatabase : RoomDatabase() {
    abstract fun authRoomDao(): AuthRoomDao
    abstract fun taskPointsDao(): TaskPointsDao
    abstract fun communityAdminDao(): CommunityAdminDao

    companion object {
        @Volatile
        private var INSTANCE: AlMorakmeenDatabase? = null

        fun getInstance(context: Context): AlMorakmeenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlMorakmeenDatabase::class.java,
                    "al_morakmeen.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
