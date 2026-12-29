package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskPointsDao {
    // Tasks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE id = :taskId AND roomId = :roomId LIMIT 1")
    suspend fun getTask(roomId: String, taskId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE roomId = :roomId ORDER BY CASE status WHEN 'IN_PROGRESS' THEN 0 WHEN 'NOT_STARTED' THEN 1 WHEN 'OVERDUE' THEN 2 WHEN 'COMPLETED' THEN 3 ELSE 4 END, createdAt DESC")
    fun observeTasksForRoom(roomId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE roomId = :roomId")
    suspend fun getTasksForRoomOnce(roomId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE assignedUserId = :userId ORDER BY createdAt DESC")
    fun observeTasksForUser(userId: String): Flow<List<TaskEntity>>

    @Query("DELETE FROM tasks WHERE id = :taskId AND roomId = :roomId")
    suspend fun deleteTask(roomId: String, taskId: String)

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'COMPLETED'")
    fun observeTotalCompletedTasksCount(): Flow<Int>

    // Subtasks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtask(subtask: TaskSubtaskEntity)

    @Query("SELECT * FROM task_subtasks WHERE roomId = :roomId ORDER BY createdAt ASC")
    fun observeSubtasksForRoom(roomId: String): Flow<List<TaskSubtaskEntity>>

    @Query("UPDATE task_subtasks SET isDone = :isDone WHERE id = :subtaskId AND roomId = :roomId")
    suspend fun toggleSubtask(roomId: String, subtaskId: String, isDone: Boolean)

    @Query("DELETE FROM task_subtasks WHERE id = :subtaskId AND roomId = :roomId")
    suspend fun deleteSubtask(roomId: String, subtaskId: String)

    @Query("DELETE FROM task_subtasks WHERE taskId = :taskId AND roomId = :roomId")
    suspend fun deleteSubtasksForTask(roomId: String, taskId: String)

    // Points History (immutable transactions)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPointTransaction(tx: PointTransactionEntity): Long

    @Query("SELECT * FROM points_history WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun observePointHistoryForRoom(roomId: String): Flow<List<PointTransactionEntity>>

    @Query("SELECT * FROM points_history WHERE roomId = :roomId AND userId = :userId ORDER BY createdAt DESC")
    fun observePointHistoryForUserInRoom(roomId: String, userId: String): Flow<List<PointTransactionEntity>>

    @Query("SELECT COALESCE(SUM(deltaPoints), 0) FROM points_history WHERE roomId = :roomId AND userId = :userId")
    suspend fun getUserPointsInRoom(roomId: String, userId: String): Int

    @Query("SELECT COALESCE(SUM(deltaPoints), 0) FROM points_history WHERE roomId = :roomId AND userId = :userId AND createdAt >= :since")
    suspend fun getUserPointsInRoomSince(roomId: String, userId: String, since: Long): Int

    @Query("SELECT COALESCE(SUM(deltaPoints), 0) FROM points_history WHERE userId = :userId")
    fun observeTotalUserPointsAllRooms(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM points_history WHERE uniqueRewardKey = :key")
    suspend fun countTransactionByKey(key: String): Int

    @Query("SELECT * FROM points_history WHERE roomId = :roomId")
    suspend fun getPointHistoryOnce(roomId: String): List<PointTransactionEntity>

    // Achievements
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM achievements WHERE userId = :userId ORDER BY earnedAt DESC")
    fun observeAchievementsForUser(userId: String): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE userId = :userId AND roomId = :roomId ORDER BY earnedAt DESC")
    suspend fun getAchievementsInRoomOnce(roomId: String, userId: String): List<AchievementEntity>

    // Challenges
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ChallengeEntity)

    @Query("SELECT * FROM challenges WHERE (roomId = :roomId OR isGlobal = 1) AND isActive = 1 ORDER BY isGlobal DESC, createdAt DESC")
    fun observeChallengesForRoom(roomId: String): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges WHERE isGlobal = 1 ORDER BY createdAt DESC")
    fun observeGlobalChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges WHERE id = :id LIMIT 1")
    suspend fun getChallengeById(id: String): ChallengeEntity?

    @Query("UPDATE challenges SET isActive = :active WHERE id = :id")
    suspend fun setChallengeActive(id: String, active: Boolean)

    @Query("SELECT * FROM challenges WHERE (roomId = :roomId OR isGlobal = 1) AND isActive = 1 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getTopActiveChallengeOnce(roomId: String): ChallengeEntity?
}
