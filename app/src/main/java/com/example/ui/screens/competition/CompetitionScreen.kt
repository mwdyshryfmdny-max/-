package com.example.ui.screens.competition

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TournamentEntity
import com.example.data.model.*
import com.example.data.repository.RoomRepository
import com.example.ui.components.*
import com.example.ui.state.RoomWorkspaceState
import com.example.ui.theme.*

private enum class CompTab(val label: String) {
    RANKING("الصدارة"),
    CHALLENGES("التحديات"),
    EVENTS("الفعاليات"),
    REPORTS("التقارير"),
}

@Composable
fun CompetitionScreen(
    currentUser: PublicUser,
    workspace: RoomWorkspaceState,
    activeDays: List<String>,
    leaderboardWeekly: List<LeaderboardEntry>,
    leaderboardMonthly: List<LeaderboardEntry>,
    leaderboardAll: List<LeaderboardEntry>,
    teamLeaderboard: List<TeamLeaderboardEntry>,
    weeklyReport: WeeklyReportSummary,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onCreateChallenge: (String, String, String, Int, Int) -> Unit,
    onClaimChallenge: (String) -> Unit,
    onCreateGoal: (String, Int, String) -> Unit,
    onContributeGoal: (String) -> Unit,
    onCreatePoll: (String, List<String>, String) -> Unit,
    onVotePoll: (String, Int) -> Unit,
    onCreateSeason: (String, Int) -> Unit,
    onCreateTournament: (String, String, String, String) -> Unit,
    onUpdateTournament: (TournamentEntity, Int, Int, Boolean) -> Unit,
    onAddRewardVault: (String, String, Int) -> Unit,
) {
    if (workspace.activeRoom == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
            NoRoomEmptyState(onCreateRoom = onCreateRoom, onJoinRoom = onJoinRoom)
        }
        return
    }

    var tab by remember { mutableStateOf(CompTab.RANKING) }
    var period by remember { mutableStateOf(LeaderboardPeriod.WEEKLY) }
    val canManage = workspace.myMembership?.role in listOf(RoomRole.OWNER.name, RoomRole.ADMIN.name) || currentUser.isSuperAdmin

    var showChallengeDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showTournamentDialog by remember { mutableStateOf(false) }
    var showVaultDialog by remember { mutableStateOf(false) }

    val previewTrophy = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_trophy_crest_1798572626794)
    } else null

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("لوحة المنافسة", style = MaterialTheme.typography.headlineLarge)
            ScrollableTabRow(
                selectedTabIndex = tab.ordinal,
                edgePadding = 0.dp,
                containerColor = Color.Transparent,
            ) {
                CompTab.entries.forEach { t ->
                    Tab(
                        selected = tab == t,
                        onClick = { tab = t },
                        text = { Text(t.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        when (tab) {
            CompTab.RANKING -> {
                val entries = when (period) {
                    LeaderboardPeriod.WEEKLY -> leaderboardWeekly
                    LeaderboardPeriod.MONTHLY -> leaderboardMonthly
                    LeaderboardPeriod.ALL_TIME -> leaderboardAll
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Crest Header
                    item {
                        MorakmeenCard(
                            containerColor = DeepNavy,
                            borderColor = MetallicGold.copy(alpha = 0.45f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_trophy_crest_1798572626794,
                                    contentDescription = "كأس الصدارة",
                                    placeholder = previewTrophy,
                                    error = previewTrophy,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(workspace.activeRoom.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(
                                        "${workspace.activeRoom.currentSeasonName} • نقاط مستقلة لكل غرفة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MetallicGold,
                                    )
                                    val leader = entries.firstOrNull()
                                    if (leader != null) {
                                        Text(
                                            "المتصدر: ${leader.user.displayName} (${leader.points} نقطة)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SuccessGreen,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Period selector
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            LeaderboardPeriod.entries.forEachIndexed { idx, p ->
                                SegmentedButton(
                                    selected = period == p,
                                    onClick = { period = p },
                                    shape = SegmentedButtonDefaults.itemShape(idx, LeaderboardPeriod.entries.size),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text(p.arabicLabel) }
                            }
                        }
                    }
                    // Team Leaderboard if teams exist
                    if (teamLeaderboard.isNotEmpty()) {
                        item {
                            Text("ترتيب الفرق", style = MaterialTheme.typography.titleMedium)
                        }
                        items(teamLeaderboard, key = { it.teamId }) { team ->
                            MorakmeenCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    GoldBadgePill(text = "#${team.rank}")
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(team.teamName, style = MaterialTheme.typography.titleSmall)
                                        Text("${team.memberCount} أعضاء", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${team.totalPoints} نقطة", style = MaterialTheme.typography.titleMedium, color = MetallicGold)
                                }
                            }
                        }
                    }
                    // Individual Rankings
                    item { Text("الترتيب الفردي", style = MaterialTheme.typography.titleMedium) }
                    items(entries, key = { it.user.id }) { entry ->
                        MorakmeenCard(
                            borderColor = when {
                                entry.rank == 1 -> MetallicGold.copy(alpha = 0.7f)
                                entry.isCurrentUser -> SuccessGreen.copy(alpha = 0.6f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    "#${entry.rank}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (entry.rank == 1) MetallicGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                                UserAvatar(entry.user.displayName, entry.user.avatarUri, entry.user.profileFrame, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.user.displayName + if (entry.isCurrentUser) " (أنت)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        "${entry.completedTasks} مكتملة • ${entry.pendingTasks} معلقة" +
                                            (if (entry.teamName != null) " • ${entry.teamName}" else ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${entry.points} ن", style = MaterialTheme.typography.titleMedium, color = MetallicGold)
                                    if (entry.differenceFromFirst > 0) {
                                        Text("-${entry.differenceFromFirst}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CompTab.CHALLENGES -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("التحديات النشطة", style = MaterialTheme.typography.titleMedium)
                            if (canManage) {
                                TextButton(onClick = { showChallengeDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("+ تحدٍ جديد")
                                }
                            }
                        }
                    }
                    if (workspace.challenges.isEmpty()) {
                        item {
                            MorakmeenCard {
                                Text("لا توجد تحديات نشطة بعد. أطلق تحدياً يومياً أو أسبوعياً لتحفيز الغرفة!", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(workspace.challenges, key = { it.id }) { ch ->
                            MorakmeenCard(borderColor = if (ch.isGlobal) MetallicGold.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        GoldBadgePill(text = if (ch.isGlobal) "تحدٍ عام" else "تحدي الغرفة")
                                        GoldBadgePill(
                                            text = "+${ch.rewardPoints} نقطة",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = SuccessGreen,
                                        )
                                    }
                                    Text(ch.title, style = MaterialTheme.typography.titleMedium)
                                    if (ch.description.isNotBlank()) {
                                        Text(ch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = { onClaimChallenge(ch.id) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("claim_challenge_${ch.id}"),
                                    ) { Text("أتممت التحدي — احسب النقاط") }
                                }
                            }
                        }
                    }

                    // Shared Room Goals
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("الأهداف الجماعية للغرفة", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showGoalDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("+ هدف مشترك")
                            }
                        }
                    }
                    items(workspace.sharedGoals, key = { it.id }) { goal ->
                        val progress = (goal.currentValue.toFloat() / goal.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)
                        MorakmeenCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${goal.currentValue} / ${goal.targetValue} ${goal.unitLabel}", color = if (goal.isAchieved) SuccessGreen else MetallicGold, style = MaterialTheme.typography.labelLarge)
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                                    color = if (goal.isAchieved) SuccessGreen else MetallicGold,
                                )
                                if (!goal.isAchieved) {
                                    OutlinedButton(
                                        onClick = { onContributeGoal(goal.id) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) { Text("ساهم بـ +1 ${goal.unitLabel}") }
                                } else {
                                    Text("تم تحقيق الهدف الجماعي 🎉", color = SuccessGreen, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            CompTab.EVENTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Seasons
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("المواسم", style = MaterialTheme.typography.titleMedium)
                            if (canManage) {
                                TextButton(onClick = { onCreateSeason("موسم ${workspace.seasons.size + 1}", 30) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("+ موسم جديد")
                                }
                            }
                        }
                    }
                    items(workspace.seasons, key = { it.id }) { s ->
                        MorakmeenCard {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(s.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${formatArabicDate(s.startsAt)} — ${formatArabicDate(s.endsAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                GoldBadgePill(text = if (s.isArchived) "مؤرشف" else "نشط")
                            }
                        }
                    }

                    // Friendly Tournaments
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("البطولات الودية", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showTournamentDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("+ بطولة")
                            }
                        }
                    }
                    items(workspace.tournaments, key = { it.id }) { t ->
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                                    GoldBadgePill(text = if (t.status == "FINISHED") "منتهية" else "جارية")
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(t.participantA, style = MaterialTheme.typography.titleSmall)
                                        Text("${t.scoreA}", style = MaterialTheme.typography.headlineMedium, color = MetallicGold)
                                    }
                                    Text("VS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(t.participantB, style = MaterialTheme.typography.titleSmall)
                                        Text("${t.scoreB}", style = MaterialTheme.typography.headlineMedium, color = SuccessGreen)
                                    }
                                }
                                if (canManage && t.status != "FINISHED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { onUpdateTournament(t, t.scoreA + 1, t.scoreB, false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("+1 ${t.participantA.take(6)}") }
                                        OutlinedButton(onClick = { onUpdateTournament(t, t.scoreA, t.scoreB + 1, false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("+1 ${t.participantB.take(6)}") }
                                        Button(onClick = { onUpdateTournament(t, t.scoreA, t.scoreB, true) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إنهاء") }
                                    }
                                }
                                if (t.winnerLabel != null) {
                                    Text("الفائز: ${t.winnerLabel} 🏆", color = SuccessGreen, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }

                    // Polls
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("التصويتات", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showPollDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("+ تصويت")
                            }
                        }
                    }
                    items(workspace.polls, key = { it.id }) { poll ->
                        val options = poll.optionsJson.split("|||")
                        val votes = workspace.pollVotes.filter { it.pollId == poll.id }
                        val myVote = votes.firstOrNull { it.userId == currentUser.id }?.optionIndex
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldBadgePill(text = poll.category)
                                Text(poll.question, style = MaterialTheme.typography.titleMedium)
                                options.forEachIndexed { idx, opt ->
                                    val count = votes.count { it.optionIndex == idx }
                                    val selected = myVote == idx
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onVotePoll(poll.id, idx) },
                                    ) {
                                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(opt, style = MaterialTheme.typography.bodyMedium)
                                            Text("$count صوت", style = MaterialTheme.typography.labelLarge, color = MetallicGold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Symbolic Reward Vault (no money/gambling!)
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("خزنة المكافآت الرمزية", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showVaultDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("+ مكافأة")
                            }
                        }
                    }
                    items(workspace.rewardVault, key = { it.id }) { item ->
                        MorakmeenCard {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MetallicGold)
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                GoldBadgePill(text = "${item.pointsGoal} ن")
                            }
                        }
                    }
                }
            }

            CompTab.REPORTS -> {
                val activeSet = remember(activeDays) { activeDays.toSet() }
                val last28Days = remember {
                    (27 downTo 0).map { offset ->
                        RoomRepository.todayKey(System.currentTimeMillis() - offset * 24L * 3600_000L)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("التقرير الأسبوعي", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("أنجزت هذا الأسبوع", "${weeklyReport.completedThisWeek}", Icons.Rounded.DoneAll, SuccessGreen, Modifier.weight(1f))
                            StatTile("نقاط الأسبوع", "+${weeklyReport.pointsEarnedThisWeek}", Icons.Rounded.TrendingUp, MetallicGold, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("مهام مؤجلة برفق", "${weeklyReport.postponedTasks}", Icons.Rounded.Schedule, InfoBlue, Modifier.weight(1f))
                            StatTile("تقدم الغرفة الكلي", "${weeklyReport.roomTotalCompleted}", Icons.Rounded.Groups, AmberStreak, Modifier.weight(1f))
                        }
                    }
                    // Visual Activity Calendar (last 28 days)
                    item {
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("تقويم النشاط (آخر 28 يوماً)", style = MaterialTheme.typography.titleMedium)
                                last28Days.chunked(7).forEach { week ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        week.forEach { dayKey ->
                                            val isActive = activeSet.contains(dayKey)
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isActive) SuccessGreen else MaterialTheme.colorScheme.surfaceContainerHigh),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    dayKey.takeLast(2),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isActive) MidnightNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Transparent Points History Ledger
                    item { Text("سجل النقاط الشفاف (الغرفة الحالية)", style = MaterialTheme.typography.titleMedium) }
                    if (workspace.pointHistory.isEmpty()) {
                        item {
                            Text("لا توجد معاملات نقاط بعد في هذه الغرفة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(workspace.pointHistory.take(25), key = { it.id }) { tx ->
                            MorakmeenCard {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(tx.reason, style = MaterialTheme.typography.bodyMedium)
                                        Text(formatDateTime(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "+${tx.deltaPoints}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChallengeDialog) {
        SimpleTwoFieldDialog(
            heading = "إطلاق تحدٍ جديد",
            label1 = "عنوان التحدي",
            label2 = "وصف التحدي",
            label3 = "النقاط (مثلاً 40)",
            default3 = "40",
            onDismiss = { showChallengeDialog = false },
            onConfirm = { t, d, pts ->
                onCreateChallenge(t, d, "WEEKLY", 3, pts.toIntOrNull() ?: 40)
                showChallengeDialog = false
            },
        )
    }
    if (showGoalDialog) {
        SimpleTwoFieldDialog(
            heading = "هدف مشترك للغرفة",
            label1 = "عنوان الهدف (مثلاً: 50 مهمة مذاكرة)",
            label2 = "الوحدة (مهمة / ساعة)",
            label3 = "الرقم المستهدف",
            default3 = "20",
            onDismiss = { showGoalDialog = false },
            onConfirm = { t, u, target ->
                onCreateGoal(t, target.toIntOrNull() ?: 20, u.ifEmpty { "مهمة" })
                showGoalDialog = false
            },
        )
    }
    if (showPollDialog) {
        SimpleTwoFieldDialog(
            heading = "إنشاء تصويت",
            label1 = "السؤال",
            label2 = "الخيارات مفصولة بفاصلة",
            label3 = "التصنيف (تحدي/مكافأة/نشاط)",
            default3 = "تحدي",
            onDismiss = { showPollDialog = false },
            onConfirm = { q, opts, cat ->
                onCreatePoll(q, opts.split(",", "،"), cat.ifEmpty { "تحدي" })
                showPollDialog = false
            },
        )
    }
    if (showTournamentDialog) {
        SimpleTwoFieldDialog(
            heading = "بطولة ودية",
            label1 = "اسم البطولة",
            label2 = "الطرف الأول",
            label3 = "الطرف الثاني",
            default3 = "",
            onDismiss = { showTournamentDialog = false },
            onConfirm = { title, a, b ->
                onCreateTournament(title, "INDIVIDUAL", a, b)
                showTournamentDialog = false
            },
        )
    }
    if (showVaultDialog) {
        SimpleTwoFieldDialog(
            heading = "مكافأة رمزية جديدة",
            label1 = "عنوان المكافأة (بدون مال/رهان)",
            label2 = "وصف مختصر",
            label3 = "هدف النقاط",
            default3 = "100",
            onDismiss = { showVaultDialog = false },
            onConfirm = { t, d, pts ->
                onAddRewardVault(t, d, pts.toIntOrNull() ?: 100)
                showVaultDialog = false
            },
        )
    }
}

@Composable
private fun SimpleTwoFieldDialog(
    heading: String,
    label1: String,
    label2: String,
    label3: String,
    default3: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var f1 by remember { mutableStateOf("") }
    var f2 by remember { mutableStateOf("") }
    var f3 by remember { mutableStateOf(default3) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(heading) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(f1, { f1 = it }, label = { Text(label1) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(f2, { f2 = it }, label = { Text(label2) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(f3, { f3 = it }, label = { Text(label3) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(f1, f2, f3) },
                enabled = f1.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("إنشاء") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}
