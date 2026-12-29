package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppContainer
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.repository.RoomRepository
import com.example.widget.WidgetDataUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RoomWorkspaceState(
    val activeRoom: RoomEntity? = null,
    val myMembership: RoomMemberEntity? = null,
    val members: List<RoomMemberUi> = emptyList(),
    val teams: List<RoomTeamEntity> = emptyList(),
    val invitations: List<RoomInvitationEntity> = emptyList(),
    val pendingRequests: List<RoomJoinRequestEntity> = emptyList(),
    val settings: RoomSettingsEntity? = null,
    val tasks: List<TaskEntity> = emptyList(),
    val subtasksByTask: Map<String, List<TaskSubtaskEntity>> = emptyMap(),
    val pointHistory: List<PointTransactionEntity> = emptyList(),
    val challenges: List<ChallengeEntity> = emptyList(),
    val groupMessages: List<MessageEntity> = emptyList(),
    val announcements: List<RoomAnnouncementEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList(),
    val seasons: List<RoomSeasonEntity> = emptyList(),
    val polls: List<RoomPollEntity> = emptyList(),
    val pollVotes: List<PollVoteEntity> = emptyList(),
    val sharedGoals: List<SharedGoalEntity> = emptyList(),
    val tournaments: List<TournamentEntity> = emptyList(),
    val rewardVault: List<RewardVaultEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MorakmeenViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer(application.applicationContext)
    private val authRepo = container.authRepository
    private val roomRepo = container.roomRepository
    private val taskRepo = container.taskPointsRepository
    private val communityRepo = container.communityRepository
    private val adminRepo = container.adminRepository
    private val prefs = container.prefs

    private val _isBootstrapping = MutableStateFlow(true)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUser: StateFlow<PublicUser?> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else authRepo.observeUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val superAdminExists: StateFlow<Boolean> = authRepo.superAdminExistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val darkTheme: StateFlow<Boolean> = prefs.darkThemeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifTasks: StateFlow<Boolean> = prefs.notifTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val notifMessages: StateFlow<Boolean> = prefs.notifMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val notifCompetition: StateFlow<Boolean> = prefs.notifCompetitionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val notifAnnouncements: StateFlow<Boolean> = prefs.notifAnnouncementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _pendingRecoveryCode = MutableStateFlow<String?>(null)
    val pendingRecoveryCode: StateFlow<String?> = _pendingRecoveryCode.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.HOME)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _subRouteStack = MutableStateFlow<List<SubRoute>>(emptyList())
    val currentSubRoute: StateFlow<SubRoute?> = _subRouteStack
        .map { it.lastOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val usersDirectory: StateFlow<Map<String, PublicUser>> = authRepo.observeUsersDirectory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val myRooms: StateFlow<List<RoomEntity>> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else roomRepo.observeRoomsForUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = combine(_activeRoomId, myRooms) { preferred, rooms ->
        when {
            preferred != null && rooms.any { it.id == preferred } -> preferred
            rooms.isNotEmpty() -> rooms.first().id
            else -> null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val totalPointsAllRooms: StateFlow<Int> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(0) else taskRepo.observeTotalPointsAllRooms(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val achievements: StateFlow<List<AchievementEntity>> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else taskRepo.observeAchievements(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDays: StateFlow<List<String>> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else communityRepo.observeActiveDays(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else communityRepo.observeNotifications(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = _currentUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(0) else communityRepo.observeUnreadCount(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val privateChatPartnerId = MutableStateFlow<String?>(null)

    val privateMessages: StateFlow<List<MessageEntity>> = combine(
        activeRoomId, _currentUserId, privateChatPartnerId
    ) { rid, uid, partner -> Triple(rid, uid, partner) }
        .flatMapLatest { (rid, uid, partner) ->
            if (rid == null || uid == null || partner == null) flowOf(emptyList())
            else communityRepo.observePrivateMessages(rid, uid, partner)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _roomWorkspace = MutableStateFlow(RoomWorkspaceState())
    val workspace: StateFlow<RoomWorkspaceState> = _roomWorkspace.asStateFlow()

    // Admin Dashboard flows (only active when Super Admin)
    val adminAllUsers: StateFlow<List<PublicUser>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeAllUsers() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminAllRooms: StateFlow<List<RoomEntity>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeAllRooms() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminReports: StateFlow<List<ReportEntity>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeAllReports() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminGlobalAnnouncements: StateFlow<List<RoomAnnouncementEntity>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeGlobalAnnouncements() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminGlobalChallenges: StateFlow<List<ChallengeEntity>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeGlobalChallenges() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminAuditLogs: StateFlow<List<AdminAuditLogEntity>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeAuditLogs() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminAppSettings: StateFlow<List<AppSettingEntity>> = currentUser
        .flatMapLatest { u -> if (u?.isSuperAdmin == true) adminRepo.observeAppSettings() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminTotalUsersCount: StateFlow<Int> = adminRepo.observeTotalUsersCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val adminActiveRoomsCount: StateFlow<Int> = adminRepo.observeActiveRoomsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val adminTotalCompletedTasks: StateFlow<Int> = adminRepo.observeTotalCompletedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val adminOpenReportsCount: StateFlow<Int> = adminRepo.observeOpenReportsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            val savedRoom = prefs.activeRoomIdFlow.first()
            _activeRoomId.value = savedRoom
            val restored = authRepo.restoreSessionUser()
            _currentUserId.value = restored?.id
            _isBootstrapping.value = false
        }

        // Reactive room workspace aggregation with strict roomId isolation
        viewModelScope.launch {
            combine(activeRoomId, _currentUserId, usersDirectory) { rid, uid, dir -> Triple(rid, uid, dir) }
                .flatMapLatest { (rid, uid, dir) ->
                    if (rid == null || uid == null) {
                        flowOf(RoomWorkspaceState())
                    } else {
                        val coreFlow = combine(
                            roomRepo.observeRoom(rid),
                            roomRepo.observeMyMembership(rid, uid),
                            roomRepo.observeMembers(rid),
                            roomRepo.observeTeams(rid),
                            roomRepo.observeRoomSettings(rid),
                        ) { room, myM, members, teams, settings ->
                            listOf(room, myM, members, teams, settings)
                        }
                        val inviteFlow = combine(
                            roomRepo.observeInvitations(rid),
                            roomRepo.observePendingRequests(rid),
                            taskRepo.observeTasksForRoom(rid),
                            taskRepo.observeSubtasksForRoom(rid),
                            taskRepo.observePointHistory(rid),
                        ) { inv, req, tasks, subs, pts ->
                            listOf(inv, req, tasks, subs, pts)
                        }
                        val commFlow = combine(
                            taskRepo.observeChallenges(rid),
                            communityRepo.observeGroupMessages(rid),
                            communityRepo.observeAnnouncements(rid),
                            communityRepo.observeActivityLogs(rid),
                            communityRepo.observeSeasons(rid),
                        ) { ch, msg, ann, act, sea ->
                            listOf(ch, msg, ann, act, sea)
                        }
                        val extraFlow = combine(
                            communityRepo.observePolls(rid),
                            communityRepo.observePollVotes(rid),
                            communityRepo.observeSharedGoals(rid),
                            communityRepo.observeTournaments(rid),
                            communityRepo.observeRewardVault(rid),
                        ) { polls, votes, goals, tour, vault ->
                            listOf(polls, votes, goals, tour, vault)
                        }

                        combine(coreFlow, inviteFlow, commFlow, extraFlow) { c, i, m, e ->
                            val room = c[0] as RoomEntity?
                            val myMem = c[1] as RoomMemberEntity?
                            @Suppress("UNCHECKED_CAST")
                            val rawMembers = c[2] as List<RoomMemberEntity>
                            @Suppress("UNCHECKED_CAST")
                            val teams = c[3] as List<RoomTeamEntity>
                            val settings = c[4] as RoomSettingsEntity?
                            @Suppress("UNCHECKED_CAST")
                            val invitations = i[0] as List<RoomInvitationEntity>
                            @Suppress("UNCHECKED_CAST")
                            val requests = i[1] as List<RoomJoinRequestEntity>
                            @Suppress("UNCHECKED_CAST")
                            val tasks = i[2] as List<TaskEntity>
                            @Suppress("UNCHECKED_CAST")
                            val subtasks = i[3] as List<TaskSubtaskEntity>
                            @Suppress("UNCHECKED_CAST")
                            val points = i[4] as List<PointTransactionEntity>
                            @Suppress("UNCHECKED_CAST")
                            val challenges = m[0] as List<ChallengeEntity>
                            @Suppress("UNCHECKED_CAST")
                            val msgs = m[1] as List<MessageEntity>
                            @Suppress("UNCHECKED_CAST")
                            val anns = m[2] as List<RoomAnnouncementEntity>
                            @Suppress("UNCHECKED_CAST")
                            val logs = m[3] as List<ActivityLogEntity>
                            @Suppress("UNCHECKED_CAST")
                            val seasons = m[4] as List<RoomSeasonEntity>
                            @Suppress("UNCHECKED_CAST")
                            val polls = e[0] as List<RoomPollEntity>
                            @Suppress("UNCHECKED_CAST")
                            val votes = e[1] as List<PollVoteEntity>
                            @Suppress("UNCHECKED_CAST")
                            val goals = e[2] as List<SharedGoalEntity>
                            @Suppress("UNCHECKED_CAST")
                            val tournaments = e[3] as List<TournamentEntity>
                            @Suppress("UNCHECKED_CAST")
                            val vault = e[4] as List<RewardVaultEntity>

                            val teamMap = teams.associateBy { it.id }
                            val memberUis = rawMembers.mapNotNull { mem ->
                                val pub = dir[mem.userId] ?: return@mapNotNull null
                                RoomMemberUi(
                                    user = pub,
                                    role = runCatching { RoomRole.valueOf(mem.role) }.getOrDefault(RoomRole.MEMBER),
                                    teamId = mem.teamId,
                                    teamName = mem.teamId?.let { teamMap[it]?.name },
                                    joinedAt = mem.joinedAt,
                                    pointsInRoom = points.filter { it.userId == mem.userId }.sumOf { it.deltaPoints },
                                    completedTasksInRoom = tasks.count {
                                        it.assignedUserId == mem.userId && it.status == TaskStatus.COMPLETED.name
                                    },
                                )
                            }
                            RoomWorkspaceState(
                                activeRoom = room,
                                myMembership = myMem,
                                members = memberUis,
                                teams = teams,
                                invitations = invitations,
                                pendingRequests = requests,
                                settings = settings,
                                tasks = tasks,
                                subtasksByTask = subtasks.groupBy { it.taskId },
                                pointHistory = points,
                                challenges = challenges,
                                groupMessages = msgs,
                                announcements = anns,
                                activityLogs = logs,
                                seasons = seasons,
                                polls = polls,
                                pollVotes = votes,
                                sharedGoals = goals,
                                tournaments = tournaments,
                                rewardVault = vault,
                            )
                        }
                    }
                }.collect { _roomWorkspace.value = it }
        }
    }

    fun computeLeaderboard(period: LeaderboardPeriod): List<LeaderboardEntry> {
        val ws = _roomWorkspace.value
        val uid = _currentUserId.value
        val now = System.currentTimeMillis()
        val since = when (period) {
            LeaderboardPeriod.WEEKLY -> now - 7L * 24 * 3600_000L
            LeaderboardPeriod.MONTHLY -> now - 30L * 24 * 3600_000L
            LeaderboardPeriod.ALL_TIME -> 0L
        }
        val raw = ws.members.map { m ->
            val pts = ws.pointHistory
                .filter { it.userId == m.user.id && it.createdAt >= since }
                .sumOf { it.deltaPoints }
            val completed = ws.tasks.count {
                it.assignedUserId == m.user.id && it.status == TaskStatus.COMPLETED.name
            }
            val pending = ws.tasks.count {
                it.assignedUserId == m.user.id &&
                    (it.status == TaskStatus.NOT_STARTED.name ||
                        it.status == TaskStatus.IN_PROGRESS.name ||
                        it.status == TaskStatus.OVERDUE.name)
            }
            Triple(m, pts, completed to pending)
        }.sortedByDescending { it.second }
        val topPts = raw.firstOrNull()?.second ?: 0
        return raw.mapIndexed { idx, (m, pts, counts) ->
            LeaderboardEntry(
                rank = idx + 1,
                user = m.user,
                role = m.role,
                teamName = m.teamName,
                points = pts,
                completedTasks = counts.first,
                pendingTasks = counts.second,
                differenceFromFirst = (topPts - pts).coerceAtLeast(0),
                isCurrentUser = m.user.id == uid,
            )
        }
    }

    fun computeTeamLeaderboard(): List<TeamLeaderboardEntry> {
        val ws = _roomWorkspace.value
        return ws.teams.map { team ->
            val members = ws.members.filter { it.teamId == team.id }
            TeamLeaderboardEntry(
                rank = 0,
                teamId = team.id,
                teamName = team.name,
                totalPoints = members.sumOf { it.pointsInRoom },
                memberCount = members.size,
            )
        }.sortedByDescending { it.totalPoints }
            .mapIndexed { idx, t -> t.copy(rank = idx + 1) }
    }

    fun computeWeeklyReport(): WeeklyReportSummary {
        val ws = _roomWorkspace.value
        val uid = _currentUserId.value
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600_000L
        return WeeklyReportSummary(
            completedThisWeek = ws.tasks.count {
                it.assignedUserId == uid && it.status == TaskStatus.COMPLETED.name && (it.completedAt ?: 0L) >= weekAgo
            },
            pendingTasks = ws.tasks.count {
                it.assignedUserId == uid && (it.status == TaskStatus.NOT_STARTED.name || it.status == TaskStatus.IN_PROGRESS.name)
            },
            postponedTasks = ws.tasks.count { it.assignedUserId == uid && it.postponedCount > 0 },
            pointsEarnedThisWeek = ws.pointHistory.filter { it.userId == uid && it.createdAt >= weekAgo }.sumOf { it.deltaPoints },
            roomTotalCompleted = ws.tasks.count { it.status == TaskStatus.COMPLETED.name },
            roomTotalPending = ws.tasks.count { it.status == TaskStatus.NOT_STARTED.name || it.status == TaskStatus.IN_PROGRESS.name },
            activeStreakDays = calculateStreakDays(activeDays.value),
        )
    }

    fun calculateStreakDays(dayKeys: List<String>): Int {
        if (dayKeys.isEmpty()) return 0
        val set = dayKeys.toSet()
        var streak = 0
        var time = System.currentTimeMillis()
        while (set.contains(RoomRepository.todayKey(time))) {
            streak++
            time -= 24L * 3600_000L
        }
        return streak
    }

    // Navigation
    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
        _subRouteStack.value = emptyList()
    }

    fun navigateTo(route: SubRoute) {
        _subRouteStack.value = _subRouteStack.value + route
    }

    fun popSubRoute(): Boolean {
        val cur = _subRouteStack.value
        if (cur.isEmpty()) return false
        _subRouteStack.value = cur.dropLast(1)
        return true
    }

    fun selectActiveRoom(roomId: String) {
        _activeRoomId.value = roomId
        privateChatPartnerId.value = null
        viewModelScope.launch { prefs.setActiveRoomId(roomId) }
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    fun clearAuthError() { _authError.value = null }
    fun dismissRecoveryCode() { _pendingRecoveryCode.value = null }
    fun showMessage(msg: String) { _snackbarMessage.value = msg }

    // Auth actions
    fun login(username: String, password: String) = viewModelScope.launch {
        _authError.value = null
        when (val res = authRepo.login(username, password)) {
            is AppResult.Success -> {
                _currentUserId.value = res.data.id
                _activeTab.value = MainTab.HOME
                _subRouteStack.value = emptyList()
                _snackbarMessage.value = "أهلاً بك يا ${res.data.displayName}!"
            }
            is AppResult.Error -> _authError.value = res.message
        }
    }

    fun register(username: String, displayName: String, password: String, confirm: String, avatarUri: String?) =
        viewModelScope.launch {
            _authError.value = null
            when (val res = authRepo.registerUser(username, displayName, password, confirm, avatarUri)) {
                is AppResult.Success -> {
                    _pendingRecoveryCode.value = res.data.recoveryCode
                    _currentUserId.value = res.data.user.id
                    _activeTab.value = MainTab.HOME
                }
                is AppResult.Error -> _authError.value = res.message
            }
        }

    fun setupSuperAdmin(username: String, displayName: String, password: String, confirm: String) =
        viewModelScope.launch {
            _authError.value = null
            when (val res = authRepo.setupInitialSuperAdmin(username, displayName, password, confirm)) {
                is AppResult.Success -> {
                    _pendingRecoveryCode.value = res.data.recoveryCode
                    _currentUserId.value = res.data.user.id
                    _activeTab.value = MainTab.HOME
                }
                is AppResult.Error -> _authError.value = res.message
            }
        }

    fun recoverAccount(username: String, code: String, newPass: String, confirm: String, onDone: (String) -> Unit) =
        viewModelScope.launch {
            _authError.value = null
            when (val res = authRepo.recoverAccount(username, code, newPass, confirm)) {
                is AppResult.Success -> {
                    _snackbarMessage.value = "تم استرداد الحساب! احفظ رمز الاسترداد الجديد"
                    onDone(res.data)
                }
                is AppResult.Error -> _authError.value = res.message
            }
        }

    fun changePassword(cur: String, newPass: String, confirm: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = authRepo.changePassword(uid, cur, newPass, confirm)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تغيير كلمة المرور بنجاح"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun updateProfile(name: String, avatarUri: String?, title: ProfileTitle, frame: ProfileFrame, bg: String) =
        viewModelScope.launch {
            val uid = _currentUserId.value ?: return@launch
            when (val res = authRepo.updateProfile(uid, name, avatarUri, title, frame, bg)) {
                is AppResult.Success -> _snackbarMessage.value = "تم تحديث الملف الشخصي"
                is AppResult.Error -> _snackbarMessage.value = res.message
            }
        }

    fun toggleRestMode(enabled: Boolean) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        authRepo.toggleRestMode(uid, enabled)
        _snackbarMessage.value = if (enabled) "تم تفعيل وضع الراحة — خذ نفسك بهدوء 🌱" else "تم العودة لوضع الإنتاجية"
    }

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { prefs.setDarkTheme(enabled) }
    fun setNotifPref(key: String, enabled: Boolean) = viewModelScope.launch { prefs.setNotifPreference(key, enabled) }

    fun logout() = viewModelScope.launch {
        authRepo.logout()
        _currentUserId.value = null
        _activeRoomId.value = null
        _subRouteStack.value = emptyList()
        _activeTab.value = MainTab.HOME
    }

    fun deleteOwnAccount(confirmPassword: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = authRepo.deleteOwnAccount(uid, confirmPassword)) {
            is AppResult.Success -> {
                _currentUserId.value = null
                _activeRoomId.value = null
                _subRouteStack.value = emptyList()
                _snackbarMessage.value = "تم حذف الحساب بأمان"
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    // Room actions
    fun createRoom(name: String, desc: String, type: CompetitionType, privacy: RoomPrivacy, limit: Int) =
        viewModelScope.launch {
            val uid = _currentUserId.value ?: return@launch
            when (val res = roomRepo.createRoom(uid, name, desc, type, privacy, limit)) {
                is AppResult.Success -> {
                    selectActiveRoom(res.data.first.id)
                    _snackbarMessage.value = "تم إنشاء الغرفة! كود الدعوة: ${res.data.second}"
                    popSubRoute()
                }
                is AppResult.Error -> _snackbarMessage.value = res.message
            }
        }

    fun joinByCode(code: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.joinByCode(uid, code)) {
            is AppResult.Success -> {
                if (res.data.startsWith("JOINED:")) {
                    selectActiveRoom(res.data.removePrefix("JOINED:"))
                    _snackbarMessage.value = "تم الانضمام إلى الغرفة بنجاح 🎉"
                } else {
                    _snackbarMessage.value = "تم إرسال طلب الانضمام إلى غرفة «${res.data.removePrefix("PENDING:")}»"
                }
                popSubRoute()
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun reviewJoinRequest(reqId: String, approve: Boolean) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.reviewJoinRequest(uid, reqId, approve)) {
            is AppResult.Success -> _snackbarMessage.value = if (approve) "تم قبول العضو" else "تم رفض الطلب"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun createInvitation(roomId: String, expireHours: Int?, revokeOld: Boolean) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.createInvitation(uid, roomId, expireHours, null, revokeOld)) {
            is AppResult.Success -> _snackbarMessage.value = "كود جديد: ${res.data.code}"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun revokeInvitation(inv: RoomInvitationEntity) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.revokeInvitation(uid, inv)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إلغاء كود الدعوة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun updateRoomDetails(roomId: String, name: String, desc: String, privacy: RoomPrivacy, limit: Int, type: CompetitionType) =
        viewModelScope.launch {
            val uid = _currentUserId.value ?: return@launch
            when (val res = roomRepo.updateRoomDetails(uid, roomId, name, desc, privacy, limit, type)) {
                is AppResult.Success -> _snackbarMessage.value = "تم تحديث بيانات الغرفة"
                is AppResult.Error -> _snackbarMessage.value = res.message
            }
        }

    fun updateRoomSettings(settings: RoomSettingsEntity) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.updateRoomSettings(uid, settings)) {
            is AppResult.Success -> _snackbarMessage.value = "تم حفظ إعدادات الغرفة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun setMemberRole(roomId: String, targetUserId: String, role: RoomRole) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.setMemberRole(uid, roomId, targetUserId, role)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تحديث صلاحية العضو"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun transferOwnership(roomId: String, newOwnerId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.transferOwnership(uid, roomId, newOwnerId)) {
            is AppResult.Success -> _snackbarMessage.value = "تم نقل ملكية الغرفة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun removeMember(roomId: String, targetUserId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.removeMember(uid, roomId, targetUserId)) {
            is AppResult.Success -> _snackbarMessage.value = "تمت إزالة العضو"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun leaveRoom(roomId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.leaveRoom(uid, roomId)) {
            is AppResult.Success -> {
                _snackbarMessage.value = "تمت مغادرة الغرفة"
                _subRouteStack.value = emptyList()
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun deleteRoom(roomId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.closeOrDeleteRoom(uid, roomId)) {
            is AppResult.Success -> {
                _snackbarMessage.value = "تم إغلاق وحذف الغرفة"
                _subRouteStack.value = emptyList()
                WidgetDataUpdater.refreshAllWidgets(getApplication())
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun createTeam(roomId: String, name: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = roomRepo.createTeam(uid, roomId, name, "GOLD")) {
            is AppResult.Success -> _snackbarMessage.value = "تم إنشاء الفريق"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun assignMemberTeam(roomId: String, targetUserId: String, teamId: String?) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        roomRepo.assignMemberTeam(uid, roomId, targetUserId, teamId)
    }

    // Tasks & Points
    fun createTask(
        title: String, desc: String, category: String, difficulty: TaskDifficulty,
        recurrence: TaskRecurrence, isShared: Boolean, assignedUserId: String,
        deadlineAt: Long?, notes: String, proofUri: String?, subtasks: List<String>,
    ) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = taskRepo.createTask(uid, rid, title, desc, category, difficulty, recurrence, isShared, assignedUserId, deadlineAt, notes, proofUri, subtasks)) {
            is AppResult.Success -> {
                _snackbarMessage.value = "تمت إضافة المهمة (+${difficulty.defaultPoints} نقطة)"
                WidgetDataUpdater.refreshAllWidgets(getApplication())
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun updateTaskStatus(taskId: String, status: TaskStatus) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = taskRepo.updateTaskStatus(uid, rid, taskId, status)) {
            is AppResult.Success -> {
                if (status == TaskStatus.COMPLETED && res.data > 0) {
                    _snackbarMessage.value = "كفو! تمت إضافة +${res.data} نقطة 🎉"
                } else {
                    _snackbarMessage.value = "تم تحديث حالة المهمة"
                }
                WidgetDataUpdater.refreshAllWidgets(getApplication())
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun postponeTask(taskId: String, extraDays: Int = 1) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = taskRepo.postponeTask(uid, rid, taskId, extraDays)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تأجيل المهمة بدون أي خصم 🌱"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun deleteTask(taskId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = taskRepo.deleteTask(uid, rid, taskId)) {
            is AppResult.Success -> {
                _snackbarMessage.value = "تم حذف المهمة"
                WidgetDataUpdater.refreshAllWidgets(getApplication())
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun updateTaskDetails(taskId: String, title: String, desc: String, category: String, diff: TaskDifficulty, notes: String, proofUri: String?, deadlineAt: Long?) =
        viewModelScope.launch {
            val uid = _currentUserId.value ?: return@launch
            val rid = activeRoomId.value ?: return@launch
            when (val res = taskRepo.updateTaskDetails(uid, rid, taskId, title, desc, category, diff, notes, proofUri, deadlineAt)) {
                is AppResult.Success -> _snackbarMessage.value = "تم حفظ تعديلات المهمة"
                is AppResult.Error -> _snackbarMessage.value = res.message
            }
        }

    fun addSubtask(taskId: String, title: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        taskRepo.addSubtask(uid, rid, taskId, title)
    }

    fun toggleSubtask(subtaskId: String, done: Boolean) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        taskRepo.toggleSubtask(uid, rid, subtaskId, done)
    }

    // Challenges & Community
    fun createChallenge(title: String, desc: String, type: String, target: Int, pts: Int) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = taskRepo.createChallenge(uid, rid, title, desc, type, target, pts)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إطلاق التحدي"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun claimChallenge(challengeId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = taskRepo.claimChallengeReward(uid, rid, challengeId)) {
            is AppResult.Success -> {
                _snackbarMessage.value = "مبارك! حصلت على +${res.data} نقطة من التحدي 🏆"
                WidgetDataUpdater.refreshAllWidgets(getApplication())
            }
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun sendMessage(body: String, recipientId: String? = null, isMotivational: Boolean = false) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        val res = communityRepo.sendMessage(uid, rid, body, recipientId, isMotivational)
        if (res is AppResult.Error) _snackbarMessage.value = res.message
    }

    fun openPrivateChat(partnerId: String?) {
        privateChatPartnerId.value = partnerId
        val uid = _currentUserId.value
        val rid = activeRoomId.value
        if (partnerId != null && uid != null && rid != null) {
            viewModelScope.launch { communityRepo.markPrivateRead(rid, uid, partnerId) }
        }
    }

    fun postAnnouncement(title: String, body: String, pinned: Boolean) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = communityRepo.postAnnouncement(uid, rid, title, body, pinned)) {
            is AppResult.Success -> _snackbarMessage.value = "تم نشر الإعلان للغرفة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun createPoll(question: String, options: List<String>, category: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = communityRepo.createPoll(uid, rid, question, options, category)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إنشاء التصويت"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun votePoll(pollId: String, optionIdx: Int) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        communityRepo.votePoll(uid, rid, pollId, optionIdx)
    }

    fun createSharedGoal(title: String, target: Int, unit: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = communityRepo.createSharedGoal(uid, rid, title, target, unit)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إنشاء الهدف المشترك"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun contributeGoal(goalId: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        communityRepo.contributeSharedGoal(uid, rid, goalId, 1)
    }

    fun createSeason(name: String, days: Int) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = communityRepo.createSeason(uid, rid, name, days)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إطلاق الموسم الجديد"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun createTournament(title: String, format: String, partA: String, partB: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = communityRepo.createTournament(uid, rid, title, format, partA, partB)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إنشاء البطولة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun updateTournamentScore(t: TournamentEntity, scoreA: Int, scoreB: Int, finish: Boolean) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = communityRepo.updateTournamentScore(uid, t, scoreA, scoreB, finish)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تحديث نتيجة البطولة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun addRewardVaultItem(title: String, desc: String, pointsGoal: Int) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val rid = activeRoomId.value ?: return@launch
        when (val res = communityRepo.addRewardVaultItem(uid, rid, title, desc, pointsGoal)) {
            is AppResult.Success -> _snackbarMessage.value = "تمت إضافة المكافأة الرمزية"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun submitReport(roomId: String?, targetUserId: String?, targetMessageId: String?, reason: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = communityRepo.submitReport(uid, roomId, targetUserId, targetMessageId, reason)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إرسال البلاغ لمراجعته من الإدارة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun markNotificationRead(id: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        communityRepo.markNotificationRead(uid, id)
    }

    fun markAllNotificationsRead() = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        communityRepo.markAllNotificationsRead(uid)
    }

    // Super Admin Actions
    fun adminSetUserStatus(targetId: String, status: AccountStatus) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.setUserStatus(uid, targetId, status)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تحديث حالة الحساب"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminSetUserRole(targetId: String, role: GlobalRole) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.setUserGlobalRole(uid, targetId, role)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تحديث الصلاحية"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminSetRoomStatus(roomId: String, status: RoomStatus) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.setRoomStatus(uid, roomId, status)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تحديث حالة الغرفة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminResolveReport(reportId: String, status: ReportStatus, note: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.resolveReport(uid, reportId, status, note)) {
            is AppResult.Success -> _snackbarMessage.value = "تم تحديث حالة البلاغ"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminPublishAnnouncement(title: String, body: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.publishGlobalAnnouncement(uid, title, body)) {
            is AppResult.Success -> _snackbarMessage.value = "تم نشر الإعلان العام للمنصة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminCreateGlobalChallenge(title: String, desc: String, pts: Int) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.createGlobalChallenge(uid, title, desc, pts)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إطلاق التحدي العام"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminBroadcast(roomId: String?, title: String, body: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        val allIds = adminAllUsers.value.map { it.id }
        when (val res = adminRepo.broadcastNotification(uid, roomId, title, body, allIds)) {
            is AppResult.Success -> _snackbarMessage.value = "تم إرسال الإشعار الجماعي"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }

    fun adminSaveSetting(key: String, value: String) = viewModelScope.launch {
        val uid = _currentUserId.value ?: return@launch
        when (val res = adminRepo.updateAppSetting(uid, key, value)) {
            is AppResult.Success -> _snackbarMessage.value = "تم حفظ إعداد المنصة"
            is AppResult.Error -> _snackbarMessage.value = res.message
        }
    }
}
