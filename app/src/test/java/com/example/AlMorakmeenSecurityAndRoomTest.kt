package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.*
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.RoomRepository
import com.example.data.repository.TaskPointsRepository
import com.example.security.CryptoUtils
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AlMorakmeenSecurityAndRoomTest {
    private lateinit var db: AlMorakmeenDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var authRepo: AuthRepository
    private lateinit var roomRepo: RoomRepository
    private lateinit var taskRepo: TaskPointsRepository
    private lateinit var adminRepo: AdminRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AlMorakmeenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(ctx)
        authRepo = AuthRepository(db, prefs)
        roomRepo = RoomRepository(db)
        taskRepo = TaskPointsRepository(db)
        adminRepo = AdminRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun passwordHashingAndVerificationWorkSafely() {
        val hash = CryptoUtils.hashPassword("Secret123!")
        assertNotEquals("Secret123!", hash)
        assertTrue(hash.startsWith("pbkdf2_sha256$"))
        assertTrue(CryptoUtils.verifyPassword("Secret123!", hash))
        assertFalse(CryptoUtils.verifyPassword("WrongPass!", hash))
    }

    @Test
    fun superAdminBootstrapLocksAfterFirstClaim() = runTest {
        val first = authRepo.setupInitialSuperAdmin("owner1", "المدير الأول", "Strong123", "Strong123")
        assertTrue(first is AppResult.Success)
        assertEquals(GlobalRole.SUPER_ADMIN, (first as AppResult.Success).data.user.globalRole)

        val second = authRepo.setupInitialSuperAdmin("owner2", "محاولة ثانية", "Strong123", "Strong123")
        assertTrue(second is AppResult.Error)
    }

    @Test
    fun registrationPreventsDuplicatesAndRecoveryRotatesCode() = runTest {
        val reg = authRepo.registerUser("ahmed_1", "أحمد", "Pass1234", "Pass1234")
        assertTrue(reg is AppResult.Success)
        val recoveryCode = (reg as AppResult.Success).data.recoveryCode

        val dup = authRepo.registerUser("AHMED_1", "أحمد مكرر", "Pass1234", "Pass1234")
        assertTrue(dup is AppResult.Error)

        val recovered = authRepo.recoverAccount("ahmed_1", recoveryCode, "NewPass99", "NewPass99")
        assertTrue(recovered is AppResult.Success)
        val freshCode = (recovered as AppResult.Success).data
        assertNotEquals(recoveryCode, freshCode)

        // Old recovery code is permanently invalidated
        val reuseOld = authRepo.recoverAccount("ahmed_1", recoveryCode, "Another99", "Another99")
        assertTrue(reuseOld is AppResult.Error)
    }

    @Test
    fun loginRateLimitingLocksAfterFiveFailures() = runTest {
        authRepo.registerUser("sara_9", "سارة", "Correct99", "Correct99")
        repeat(5) {
            val res = authRepo.login("sara_9", "WrongPass")
            assertTrue(res is AppResult.Error)
        }
        val locked = authRepo.login("sara_9", "Correct99")
        assertTrue(locked is AppResult.Error)
        assertTrue((locked as AppResult.Error).message.contains("إيقاف"))
    }

    @Test
    fun roomIsolationAndNoDuplicateTaskRewards() = runTest {
        val user = (authRepo.registerUser("omar_dev", "عمر", "Strong123", "Strong123") as AppResult.Success).data.user
        val roomA = (roomRepo.createRoom(user.id, "غرفة أ", "", CompetitionType.GROUP, RoomPrivacy.AUTO_JOIN, 10) as AppResult.Success).data.first
        val roomB = (roomRepo.createRoom(user.id, "غرفة ب", "", CompetitionType.GROUP, RoomPrivacy.AUTO_JOIN, 10) as AppResult.Success).data.first

        val taskA = (taskRepo.createTask(
            actorId = user.id,
            roomId = roomA.id,
            title = "مذاكرة رياضيات",
            description = "",
            category = "مذاكرة",
            difficulty = TaskDifficulty.DIFFICULT,
            recurrence = TaskRecurrence.NONE,
            isShared = false,
            assignedUserId = user.id,
            deadlineAt = null,
            notes = "",
            proofUri = null,
        ) as AppResult.Success).data

        val firstComplete = taskRepo.updateTaskStatus(user.id, roomA.id, taskA.id, TaskStatus.COMPLETED)
        assertEquals(20, (firstComplete as AppResult.Success).data)

        // Completing again must award 0 duplicate points
        val secondComplete = taskRepo.updateTaskStatus(user.id, roomA.id, taskA.id, TaskStatus.COMPLETED)
        assertEquals(0, (secondComplete as AppResult.Success).data)

        // Strict room isolation
        val ptsA = db.taskPointsDao().getUserPointsInRoom(roomA.id, user.id)
        val ptsB = db.taskPointsDao().getUserPointsInRoom(roomB.id, user.id)
        assertEquals(20, ptsA)
        assertEquals(0, ptsB)
    }

    @Test
    fun nonAdminCannotPerformSuperAdminActions() = runTest {
        val regular = (authRepo.registerUser("normal_u", "مستخدم", "Pass1234", "Pass1234") as AppResult.Success).data.user
        val other = (authRepo.registerUser("other_u", "آخر", "Pass1234", "Pass1234") as AppResult.Success).data.user
        val attempt = adminRepo.setUserStatus(regular.id, other.id, AccountStatus.SUSPENDED)
        assertTrue(attempt is AppResult.Error)
    }
}
