package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthRoomDao {
    // Users
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE usernameNormalized = :normalized LIMIT 1")
    suspend fun getUserByUsername(normalized: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE globalRole = 'SUPER_ADMIN' AND accountStatus != 'DELETED'")
    suspend fun countSuperAdmins(): Int

    @Query("SELECT COUNT(*) FROM users WHERE globalRole = 'SUPER_ADMIN' AND accountStatus != 'DELETED'")
    fun observeSuperAdminCount(): Flow<Int>

    @Query("SELECT * FROM users WHERE accountStatus != 'DELETED' ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE accountStatus != 'DELETED' AND (displayName LIKE '%' || :query || '%' OR username LIKE '%' || :query || '%') ORDER BY createdAt DESC")
    fun searchUsers(query: String): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id IN (:ids)")
    suspend fun getUsersByIds(ids: List<String>): List<UserEntity>

    @Query("SELECT * FROM users")
    fun observeUsersDirectory(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users WHERE accountStatus != 'DELETED'")
    fun observeTotalUsersCount(): Flow<Int>

    // Sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: UserSessionEntity)

    @Query("SELECT * FROM user_sessions WHERE tokenHash = :tokenHash AND isRevoked = 0 LIMIT 1")
    suspend fun getActiveSessionByTokenHash(tokenHash: String): UserSessionEntity?

    @Query("UPDATE user_sessions SET isRevoked = 1 WHERE tokenHash = :tokenHash")
    suspend fun revokeSession(tokenHash: String)

    @Query("UPDATE user_sessions SET isRevoked = 1 WHERE userId = :userId")
    suspend fun revokeAllUserSessions(userId: String)

    // Recovery Codes
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecoveryCode(code: RecoveryCodeEntity)

    @Query("SELECT * FROM recovery_codes WHERE userId = :userId AND isUsed = 0 ORDER BY createdAt DESC")
    suspend fun getUnusedRecoveryCodes(userId: String): List<RecoveryCodeEntity>

    @Query("UPDATE recovery_codes SET isUsed = 1, usedAt = :now WHERE id = :id")
    suspend fun markRecoveryCodeUsed(id: String, now: Long)

    @Query("UPDATE recovery_codes SET isUsed = 1, usedAt = :now WHERE userId = :userId AND isUsed = 0")
    suspend fun invalidateAllRecoveryCodes(userId: String, now: Long)

    // Rate Limiting Login/Recovery Attempts
    @Insert
    suspend fun insertLoginAttempt(attempt: LoginAttemptEntity)

    @Query("SELECT COUNT(*) FROM login_attempts WHERE identifier = :identifier AND purpose = :purpose AND isSuccess = 0 AND attemptedAt >= :since")
    suspend fun countRecentFailures(identifier: String, purpose: String, since: Long): Int

    @Query("SELECT MAX(attemptedAt) FROM login_attempts WHERE identifier = :identifier AND purpose = :purpose AND isSuccess = 0 AND attemptedAt >= :since")
    suspend fun getLastFailureTime(identifier: String, purpose: String, since: Long): Long?

    @Query("DELETE FROM login_attempts WHERE identifier = :identifier AND purpose = :purpose")
    suspend fun clearAttempts(identifier: String, purpose: String)

    // Rooms
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoom(room: RoomEntity)

    @Update
    suspend fun updateRoom(room: RoomEntity)

    @Query("SELECT * FROM rooms WHERE id = :roomId LIMIT 1")
    suspend fun getRoomById(roomId: String): RoomEntity?

    @Query("SELECT * FROM rooms WHERE id = :roomId LIMIT 1")
    fun observeRoomById(roomId: String): Flow<RoomEntity?>

    @Query(
        """
        SELECT r.* FROM rooms r
        INNER JOIN room_members m ON r.id = m.roomId
        WHERE m.userId = :userId AND r.status != 'CLOSED'
        ORDER BY r.updatedAt DESC
        """
    )
    fun observeRoomsForUser(userId: String): Flow<List<RoomEntity>>

    @Query(
        """
        SELECT r.* FROM rooms r
        INNER JOIN room_members m ON r.id = m.roomId
        WHERE m.userId = :userId AND r.status != 'CLOSED'
        ORDER BY r.updatedAt DESC
        """
    )
    suspend fun getRoomsForUserOnce(userId: String): List<RoomEntity>

    @Query("SELECT * FROM rooms ORDER BY createdAt DESC")
    fun observeAllRooms(): Flow<List<RoomEntity>>

    @Query("SELECT COUNT(*) FROM rooms WHERE status = 'ACTIVE'")
    fun observeActiveRoomsCount(): Flow<Int>

    // Room Members
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoomMember(member: RoomMemberEntity)

    @Query("DELETE FROM room_members WHERE roomId = :roomId AND userId = :userId")
    suspend fun removeRoomMember(roomId: String, userId: String)

    @Query("SELECT * FROM room_members WHERE roomId = :roomId AND userId = :userId LIMIT 1")
    suspend fun getRoomMember(roomId: String, userId: String): RoomMemberEntity?

    @Query("SELECT * FROM room_members WHERE roomId = :roomId AND userId = :userId LIMIT 1")
    fun observeRoomMember(roomId: String, userId: String): Flow<RoomMemberEntity?>

    @Query("SELECT * FROM room_members WHERE roomId = :roomId ORDER BY joinedAt ASC")
    fun observeRoomMembers(roomId: String): Flow<List<RoomMemberEntity>>

    @Query("SELECT * FROM room_members WHERE roomId = :roomId")
    suspend fun getRoomMembersOnce(roomId: String): List<RoomMemberEntity>

    @Query("SELECT COUNT(*) FROM room_members WHERE roomId = :roomId")
    suspend fun countRoomMembers(roomId: String): Int

    @Query("SELECT * FROM room_members")
    fun observeAllMemberships(): Flow<List<RoomMemberEntity>>

    // Teams
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: RoomTeamEntity)

    @Query("SELECT * FROM room_teams WHERE roomId = :roomId ORDER BY createdAt ASC")
    fun observeTeams(roomId: String): Flow<List<RoomTeamEntity>>

    @Query("UPDATE room_members SET teamId = :teamId WHERE roomId = :roomId AND userId = :userId")
    suspend fun assignMemberTeam(roomId: String, userId: String, teamId: String?)

    // Invitations
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvitation(invitation: RoomInvitationEntity)

    @Update
    suspend fun updateInvitation(invitation: RoomInvitationEntity)

    @Query("SELECT * FROM room_invitations WHERE codeNormalized = :codeNormalized LIMIT 1")
    suspend fun getInvitationByCode(codeNormalized: String): RoomInvitationEntity?

    @Query("SELECT * FROM room_invitations WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun observeInvitationsForRoom(roomId: String): Flow<List<RoomInvitationEntity>>

    @Query("UPDATE room_invitations SET isRevoked = 1 WHERE roomId = :roomId AND isRevoked = 0")
    suspend fun revokeAllRoomInvitations(roomId: String)

    // Join Requests
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJoinRequest(request: RoomJoinRequestEntity)

    @Update
    suspend fun updateJoinRequest(request: RoomJoinRequestEntity)

    @Query("SELECT * FROM room_join_requests WHERE id = :id LIMIT 1")
    suspend fun getJoinRequestById(id: String): RoomJoinRequestEntity?

    @Query("SELECT * FROM room_join_requests WHERE roomId = :roomId AND status = 'PENDING' ORDER BY requestedAt ASC")
    fun observePendingJoinRequests(roomId: String): Flow<List<RoomJoinRequestEntity>>

    @Query("SELECT * FROM room_join_requests WHERE roomId = :roomId AND userId = :userId AND status = 'PENDING' LIMIT 1")
    suspend fun getPendingRequest(roomId: String, userId: String): RoomJoinRequestEntity?

    // Room Settings
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoomSettings(settings: RoomSettingsEntity)

    @Query("SELECT * FROM room_settings WHERE roomId = :roomId LIMIT 1")
    fun observeRoomSettings(roomId: String): Flow<RoomSettingsEntity?>

    @Query("SELECT * FROM room_settings WHERE roomId = :roomId LIMIT 1")
    suspend fun getRoomSettings(roomId: String): RoomSettingsEntity?

    // Delete room cascade helpers (isolated)
    @Query("DELETE FROM room_members WHERE roomId = :roomId")
    suspend fun deleteRoomMembers(roomId: String)

    @Query("DELETE FROM room_invitations WHERE roomId = :roomId")
    suspend fun deleteRoomInvitations(roomId: String)

    @Query("DELETE FROM room_join_requests WHERE roomId = :roomId")
    suspend fun deleteRoomJoinRequests(roomId: String)

    @Query("DELETE FROM room_settings WHERE roomId = :roomId")
    suspend fun deleteRoomSettings(roomId: String)

    @Query("DELETE FROM rooms WHERE id = :roomId")
    suspend fun deleteRoom(roomId: String)
}
