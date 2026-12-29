package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.RoomEntity
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.state.RoomWorkspaceState
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    user: PublicUser,
    rooms: List<RoomEntity>,
    activeRoomId: String?,
    workspace: RoomWorkspaceState,
    unreadNotifications: Int,
    streakDays: Int,
    myRank: Int,
    myPointsInRoom: Int,
    onSelectRoom: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onOpenMyRooms: () -> Unit,
    onOpenRoomDetails: (String) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleRestMode: (Boolean) -> Unit,
    onCompleteTask: (String) -> Unit,
    onPostponeTask: (String) -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798572626085)
    } else null

    val pendingTasks = workspace.tasks.filter {
        it.status == TaskStatus.NOT_STARTED.name ||
            it.status == TaskStatus.IN_PROGRESS.name ||
            it.status == TaskStatus.OVERDUE.name
    }
    val dailyQuote = MOTIVATIONAL_MESSAGES[(streakDays + pendingTasks.size) % MOTIVATIONAL_MESSAGES.size]
    val pinnedAnnouncement = workspace.announcements.firstOrNull { it.isGlobal || it.isPinned }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner Header
        item {
            Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                AsyncImage(
                    model = R.drawable.img_hero_banner_1798572626085,
                    contentDescription = "بانر المراكمين",
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MidnightNavy.copy(alpha = 0.2f),
                                MidnightNavy.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.background,
                            )
                        )
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UserAvatar(user.displayName, user.avatarUri, user.profileFrame, size = 40.dp)
                        Column {
                            Text(
                                "أهلاً، ${user.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                user.profileTitle.arabicLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MetallicGold,
                            )
                        }
                    }
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = WarningRed) {
                                    Text(unreadNotifications.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_btn"),
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = "الإشعارات", tint = Color.White)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "المراكمين",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                    )
                    Text(
                        "راكمنا كتير... بس هنخلّصها سوا!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicGold,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Rest Mode Toggle Banner (Wellbeing first!)
        item {
            MorakmeenCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                containerColor = if (user.restModeEnabled) SuccessGreenContainerDark else MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = if (user.restModeEnabled) SuccessGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        if (user.restModeEnabled) Icons.Rounded.Spa else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (user.restModeEnabled) SuccessGreen else MetallicGold,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (user.restModeEnabled) "وضع الراحة مفعّل" else "رسالة اليوم",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (user.restModeEnabled) SuccessGreen else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            if (user.restModeEnabled) "خذ نفسك بهدوء، بدون أي خصومات أو ضغوط." else dailyQuote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    Switch(
                        checked = user.restModeEnabled,
                        onCheckedChange = onToggleRestMode,
                        modifier = Modifier.testTag("rest_mode_switch"),
                    )
                }
            }
        }

        // Empty state when user hasn't joined any room yet (NO auto-join!)
        if (rooms.isEmpty()) {
            item {
                NoRoomEmptyState(onCreateRoom = onCreateRoom, onJoinRoom = onJoinRoom)
            }
            return@LazyColumn
        }

        // Room Switcher Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("غرفتك النشطة", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenMyRooms, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("كل الغرف (${rooms.size})")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rooms.forEach { room ->
                        val selected = room.id == activeRoomId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRoom(room.id) },
                            label = { Text(room.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    AssistChip(
                        onClick = onCreateRoom,
                        label = { Text("جديدة") },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    AssistChip(
                        onClick = onJoinRoom,
                        label = { Text("دخول بكود") },
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        // Pinned / Global Announcement
        if (pinnedAnnouncement != null) {
            item {
                MorakmeenCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    borderColor = MetallicGold.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MetallicGold)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                if (pinnedAnnouncement.isGlobal) "إعلان عام • ${pinnedAnnouncement.title}" else pinnedAnnouncement.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(pinnedAnnouncement.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 2x2 Stats Grid (isolated to active room!)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "نقاطي بهذه الغرفة",
                        value = "$myPointsInRoom",
                        icon = Icons.Rounded.Stars,
                        accent = MetallicGold,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "ترتيبي الحالي",
                        value = if (myRank > 0) "#$myRank" else "—",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "مهام معلقة",
                        value = "${pendingTasks.size}",
                        icon = Icons.Rounded.TaskAlt,
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "سلسلة الأيام",
                        value = "$streakDays يوم",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = AmberStreak,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Active Room Info Quick Card
        workspace.activeRoom?.let { room ->
            item {
                MorakmeenCard(
                    onClick = { onOpenRoomDetails(room.id) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("home_active_room_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MeetingRoom, contentDescription = null, tint = MetallicGold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${workspace.members.size}/${room.memberLimit} أعضاء • ${room.currentSeasonName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "تفاصيل الغرفة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Quick Tasks Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("مهامك القادمة", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenTasks, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("عرض الكل")
                }
            }
        }

        if (pendingTasks.isEmpty()) {
            item {
                MorakmeenCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(32.dp))
                        Text("مافيش مهام معلقة حالياً!", style = MaterialTheme.typography.titleSmall)
                        Text("أضف مهمة جديدة من تبويب المهام وابدأ جمع النقاط.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(pendingTasks.take(3), key = { it.id }) { task ->
                MorakmeenCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IconButton(
                            onClick = { onCompleteTask(task.id) },
                            modifier = Modifier.testTag("home_complete_task_${task.id}"),
                        ) {
                            Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "إتمام المهمة", tint = MetallicGold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("+${task.pointValue} نقطة", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
                                Text(task.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onPostponeTask(task.id) }) {
                            Icon(Icons.Rounded.Schedule, contentDescription = "تأجيل بدون خصم", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Recent Room Activity
        if (workspace.activityLogs.isNotEmpty()) {
            item {
                Text(
                    "آخر الأنشطة في الغرفة",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
            items(workspace.activityLogs.take(4), key = { it.id }) { log ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    Text(
                        log.summaryArabic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(formatTimeShort(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
