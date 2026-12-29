package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LeaderboardPeriod
import com.example.ui.screens.account.*
import com.example.ui.screens.admin.SuperAdminScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.RecoveryCodeDialog
import com.example.ui.screens.competition.CompetitionScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.messages.MessagesScreen
import com.example.ui.screens.rooms.*
import com.example.ui.screens.tasks.TasksScreen
import com.example.ui.state.MainTab
import com.example.ui.state.MorakmeenViewModel
import com.example.ui.state.SubRoute
import com.example.ui.theme.AlMorakmeenTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MorakmeenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
            val isBootstrapping by viewModel.isBootstrapping.collectAsStateWithLifecycle()
            val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
            val superAdminExists by viewModel.superAdminExists.collectAsStateWithLifecycle()
            val authError by viewModel.authError.collectAsStateWithLifecycle()
            val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
            val pendingRecoveryCode by viewModel.pendingRecoveryCode.collectAsStateWithLifecycle()

            val snackbarHostState = remember { SnackbarHostState() }
            val clipboard = LocalClipboardManager.current

            LaunchedEffect(snackbarMessage) {
                snackbarMessage?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.clearSnackbar()
                }
            }

            AlMorakmeenTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (isBootstrapping) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (currentUser == null) {
                        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                            Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
                                AuthScreen(
                                    superAdminExists = superAdminExists,
                                    authError = authError,
                                    onClearError = viewModel::clearAuthError,
                                    onLogin = viewModel::login,
                                    onRegister = viewModel::register,
                                    onSetupSuperAdmin = viewModel::setupSuperAdmin,
                                    onRecover = viewModel::recoverAccount,
                                )
                            }
                        }
                    } else {
                        MainWorkspaceHost(
                            viewModel = viewModel,
                            user = currentUser!!,
                            darkTheme = darkTheme,
                            snackbarHostState = snackbarHostState,
                        )
                    }

                    pendingRecoveryCode?.let { code ->
                        RecoveryCodeDialog(
                            code = code,
                            onCopy = {
                                clipboard.setText(AnnotatedString(code))
                                viewModel.showMessage("تم نسخ رمز الاسترداد")
                            },
                            onDismiss = viewModel::dismissRecoveryCode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainWorkspaceHost(
    viewModel: MorakmeenViewModel,
    user: com.example.data.model.PublicUser,
    darkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val subRoute by viewModel.currentSubRoute.collectAsStateWithLifecycle()
    val rooms by viewModel.myRooms.collectAsStateWithLifecycle()
    val activeRoomId by viewModel.activeRoomId.collectAsStateWithLifecycle()
    val workspace by viewModel.workspace.collectAsStateWithLifecycle()
    val usersDir by viewModel.usersDirectory.collectAsStateWithLifecycle()
    val totalPoints by viewModel.totalPointsAllRooms.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val activeDays by viewModel.activeDays.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotifs by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val privatePartnerId by viewModel.privateChatPartnerId.collectAsStateWithLifecycle()
    val privateMessages by viewModel.privateMessages.collectAsStateWithLifecycle()

    val notifTasks by viewModel.notifTasks.collectAsStateWithLifecycle()
    val notifMessages by viewModel.notifMessages.collectAsStateWithLifecycle()
    val notifCompetition by viewModel.notifCompetition.collectAsStateWithLifecycle()
    val notifAnnouncements by viewModel.notifAnnouncements.collectAsStateWithLifecycle()

    // Admin flows
    val adminUsers by viewModel.adminAllUsers.collectAsStateWithLifecycle()
    val adminRooms by viewModel.adminAllRooms.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminGlobalAnn by viewModel.adminGlobalAnnouncements.collectAsStateWithLifecycle()
    val adminGlobalCh by viewModel.adminGlobalChallenges.collectAsStateWithLifecycle()
    val adminAudit by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val adminSettings by viewModel.adminAppSettings.collectAsStateWithLifecycle()
    val totalUsersCount by viewModel.adminTotalUsersCount.collectAsStateWithLifecycle()
    val activeRoomsCount by viewModel.adminActiveRoomsCount.collectAsStateWithLifecycle()
    val completedTasksCount by viewModel.adminTotalCompletedTasks.collectAsStateWithLifecycle()
    val openReportsCount by viewModel.adminOpenReportsCount.collectAsStateWithLifecycle()

    val lbWeekly = remember(workspace, user.id) { viewModel.computeLeaderboard(LeaderboardPeriod.WEEKLY) }
    val lbMonthly = remember(workspace, user.id) { viewModel.computeLeaderboard(LeaderboardPeriod.MONTHLY) }
    val lbAll = remember(workspace, user.id) { viewModel.computeLeaderboard(LeaderboardPeriod.ALL_TIME) }
    val teamLb = remember(workspace) { viewModel.computeTeamLeaderboard() }
    val weeklyReport = remember(workspace, activeDays) { viewModel.computeWeeklyReport() }
    val myRank = lbAll.firstOrNull { it.isCurrentUser }?.rank ?: 0
    val myPointsInRoom = lbAll.firstOrNull { it.isCurrentUser }?.points ?: 0
    val streakDays = remember(activeDays) { viewModel.calculateStreakDays(activeDays) }

    val navItems = listOf(
        Triple(MainTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
        Triple(MainTab.TASKS, Icons.Rounded.Checklist, Icons.Outlined.Checklist),
        Triple(MainTab.COMPETITION, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
        Triple(MainTab.MESSAGES, Icons.Rounded.Forum, Icons.Outlined.Forum),
        Triple(MainTab.ACCOUNT, Icons.Rounded.Person, Icons.Outlined.Person),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (subRoute == null && !useNavRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        navItems.forEach { (tab, selectedIcon, unselectedIcon) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(if (selected) selectedIcon else unselectedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
                if (subRoute == null && useNavRail) {
                    NavigationRail(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                        Spacer(Modifier.height(12.dp))
                        navItems.forEach { (tab, selectedIcon, unselectedIcon) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(if (selected) selectedIcon else unselectedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val current = subRoute) {
                        SubRoute.MyRooms -> MyRoomsScreen(
                            rooms = rooms,
                            activeRoomId = activeRoomId,
                            onBack = { viewModel.popSubRoute() },
                            onSelectRoom = viewModel::selectActiveRoom,
                            onOpenDetails = { viewModel.navigateTo(SubRoute.RoomDetails(it)) },
                            onCreateRoom = { viewModel.navigateTo(SubRoute.CreateRoom) },
                            onJoinRoom = { viewModel.navigateTo(SubRoute.JoinRoom) },
                        )
                        SubRoute.CreateRoom -> CreateRoomScreen(
                            onBack = { viewModel.popSubRoute() },
                            onCreate = viewModel::createRoom,
                        )
                        SubRoute.JoinRoom -> JoinRoomScreen(
                            onBack = { viewModel.popSubRoute() },
                            onJoin = viewModel::joinByCode,
                        )
                        is SubRoute.RoomDetails -> RoomDetailsScreen(
                            currentUser = user,
                            workspace = workspace,
                            usersDirectory = usersDir,
                            onBack = { viewModel.popSubRoute() },
                            onCreateInvitation = viewModel::createInvitation,
                            onRevokeInvitation = viewModel::revokeInvitation,
                            onReviewRequest = viewModel::reviewJoinRequest,
                            onSetMemberRole = viewModel::setMemberRole,
                            onTransferOwnership = viewModel::transferOwnership,
                            onRemoveMember = viewModel::removeMember,
                            onUpdateSettings = viewModel::updateRoomSettings,
                            onCreateTeam = viewModel::createTeam,
                            onLeaveRoom = viewModel::leaveRoom,
                            onDeleteRoom = viewModel::deleteRoom,
                            onCopyToast = viewModel::showMessage,
                        )
                        SubRoute.Achievements -> AchievementsScreen(
                            achievements = achievements,
                            totalPoints = totalPoints,
                            onBack = { viewModel.popSubRoute() },
                        )
                        SubRoute.Statistics -> StatisticsScreen(
                            totalPoints = totalPoints,
                            roomCount = rooms.size,
                            streakDays = streakDays,
                            weeklyReport = weeklyReport,
                            onBack = { viewModel.popSubRoute() },
                        )
                        SubRoute.Settings -> SettingsScreen(
                            darkTheme = darkTheme,
                            notifTasks = notifTasks,
                            notifMessages = notifMessages,
                            notifCompetition = notifCompetition,
                            notifAnnouncements = notifAnnouncements,
                            onBack = { viewModel.popSubRoute() },
                            onToggleTheme = viewModel::setDarkTheme,
                            onToggleNotif = viewModel::setNotifPref,
                            onChangePassword = viewModel::changePassword,
                            onDeleteAccount = viewModel::deleteOwnAccount,
                        )
                        SubRoute.Notifications -> NotificationsScreen(
                            notifications = notifications,
                            onBack = { viewModel.popSubRoute() },
                            onMarkRead = viewModel::markNotificationRead,
                            onMarkAllRead = viewModel::markAllNotificationsRead,
                        )
                        SubRoute.SuperAdmin -> SuperAdminScreen(
                            currentUser = user,
                            totalUsers = totalUsersCount,
                            activeRooms = activeRoomsCount,
                            completedTasks = completedTasksCount,
                            openReports = openReportsCount,
                            users = adminUsers,
                            rooms = adminRooms,
                            reports = adminReports,
                            globalAnnouncements = adminGlobalAnn,
                            globalChallenges = adminGlobalCh,
                            auditLogs = adminAudit,
                            appSettings = adminSettings,
                            onBack = { viewModel.popSubRoute() },
                            onSetUserStatus = viewModel::adminSetUserStatus,
                            onSetUserRole = viewModel::adminSetUserRole,
                            onSetRoomStatus = viewModel::adminSetRoomStatus,
                            onResolveReport = viewModel::adminResolveReport,
                            onPublishAnnouncement = viewModel::adminPublishAnnouncement,
                            onCreateGlobalChallenge = viewModel::adminCreateGlobalChallenge,
                            onBroadcastNotification = viewModel::adminBroadcast,
                            onSaveSetting = viewModel::adminSaveSetting,
                        )
                        null -> when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                user = user,
                                rooms = rooms,
                                activeRoomId = activeRoomId,
                                workspace = workspace,
                                unreadNotifications = unreadNotifs,
                                streakDays = streakDays,
                                myRank = myRank,
                                myPointsInRoom = myPointsInRoom,
                                onSelectRoom = viewModel::selectActiveRoom,
                                onCreateRoom = { viewModel.navigateTo(SubRoute.CreateRoom) },
                                onJoinRoom = { viewModel.navigateTo(SubRoute.JoinRoom) },
                                onOpenMyRooms = { viewModel.navigateTo(SubRoute.MyRooms) },
                                onOpenRoomDetails = { viewModel.navigateTo(SubRoute.RoomDetails(it)) },
                                onOpenTasks = { viewModel.selectTab(MainTab.TASKS) },
                                onOpenNotifications = { viewModel.navigateTo(SubRoute.Notifications) },
                                onToggleRestMode = viewModel::toggleRestMode,
                                onCompleteTask = { viewModel.updateTaskStatus(it, com.example.data.model.TaskStatus.COMPLETED) },
                                onPostponeTask = { viewModel.postponeTask(it, 1) },
                            )
                            MainTab.TASKS -> TasksScreen(
                                currentUser = user,
                                workspace = workspace,
                                usersDirectory = usersDir,
                                onCreateRoom = { viewModel.navigateTo(SubRoute.CreateRoom) },
                                onJoinRoom = { viewModel.navigateTo(SubRoute.JoinRoom) },
                                onCreateTask = viewModel::createTask,
                                onUpdateTask = viewModel::updateTaskDetails,
                                onStatusChange = viewModel::updateTaskStatus,
                                onPostpone = viewModel::postponeTask,
                                onDeleteTask = viewModel::deleteTask,
                                onAddSubtask = viewModel::addSubtask,
                                onToggleSubtask = viewModel::toggleSubtask,
                            )
                            MainTab.COMPETITION -> CompetitionScreen(
                                currentUser = user,
                                workspace = workspace,
                                activeDays = activeDays,
                                leaderboardWeekly = lbWeekly,
                                leaderboardMonthly = lbMonthly,
                                leaderboardAll = lbAll,
                                teamLeaderboard = teamLb,
                                weeklyReport = weeklyReport,
                                onCreateRoom = { viewModel.navigateTo(SubRoute.CreateRoom) },
                                onJoinRoom = { viewModel.navigateTo(SubRoute.JoinRoom) },
                                onCreateChallenge = viewModel::createChallenge,
                                onClaimChallenge = viewModel::claimChallenge,
                                onCreateGoal = viewModel::createSharedGoal,
                                onContributeGoal = viewModel::contributeGoal,
                                onCreatePoll = viewModel::createPoll,
                                onVotePoll = viewModel::votePoll,
                                onCreateSeason = viewModel::createSeason,
                                onCreateTournament = viewModel::createTournament,
                                onUpdateTournament = viewModel::updateTournamentScore,
                                onAddRewardVault = viewModel::addRewardVaultItem,
                            )
                            MainTab.MESSAGES -> MessagesScreen(
                                currentUser = user,
                                workspace = workspace,
                                usersDirectory = usersDir,
                                privatePartnerId = privatePartnerId,
                                privateMessages = privateMessages,
                                onCreateRoom = { viewModel.navigateTo(SubRoute.CreateRoom) },
                                onJoinRoom = { viewModel.navigateTo(SubRoute.JoinRoom) },
                                onSendMessage = viewModel::sendMessage,
                                onOpenPrivateChat = viewModel::openPrivateChat,
                                onPostAnnouncement = viewModel::postAnnouncement,
                                onReportMessage = viewModel::submitReport,
                            )
                            MainTab.ACCOUNT -> AccountScreen(
                                user = user,
                                totalPoints = totalPoints,
                                roomCount = rooms.size,
                                achievementsCount = achievements.size,
                                darkTheme = darkTheme,
                                onToggleTheme = viewModel::setDarkTheme,
                                onOpenMyRooms = { viewModel.navigateTo(SubRoute.MyRooms) },
                                onOpenAchievements = { viewModel.navigateTo(SubRoute.Achievements) },
                                onOpenStatistics = { viewModel.navigateTo(SubRoute.Statistics) },
                                onOpenSettings = { viewModel.navigateTo(SubRoute.Settings) },
                                onOpenSuperAdmin = { viewModel.navigateTo(SubRoute.SuperAdmin) },
                                onUpdateProfile = viewModel::updateProfile,
                                onLogout = viewModel::logout,
                            )
                        }
                    }
                }
            }
        }
    }
}
