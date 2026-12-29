package com.example.ui.screens.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MessageEntity
import com.example.data.model.MOTIVATIONAL_MESSAGES
import com.example.data.model.PublicUser
import com.example.data.model.RoomRole
import com.example.ui.components.*
import com.example.ui.state.RoomWorkspaceState
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningRed

private enum class MsgTab(val label: String) {
    GROUP("دردشة الغرفة"),
    PRIVATE("رسائل خاصة"),
    BOARD("الإعلانات"),
}

@Composable
fun MessagesScreen(
    currentUser: PublicUser,
    workspace: RoomWorkspaceState,
    usersDirectory: Map<String, PublicUser>,
    privatePartnerId: String?,
    privateMessages: List<MessageEntity>,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onSendMessage: (String, String?, Boolean) -> Unit,
    onOpenPrivateChat: (String?) -> Unit,
    onPostAnnouncement: (String, String, Boolean) -> Unit,
    onReportMessage: (String?, String?, String?, String) -> Unit,
) {
    if (workspace.activeRoom == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
            NoRoomEmptyState(onCreateRoom = onCreateRoom, onJoinRoom = onJoinRoom)
        }
        return
    }

    var tab by remember { mutableStateOf(MsgTab.GROUP) }
    var draft by remember { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var reportReason by remember { mutableStateOf("") }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    val canAnnounce = workspace.myMembership?.role in listOf(RoomRole.OWNER.name, RoomRole.ADMIN.name) || currentUser.isSuperAdmin
    val otherMembers = workspace.members.filter { it.user.id != currentUser.id }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("التواصل", style = MaterialTheme.typography.headlineLarge)
            TabRow(selectedTabIndex = tab.ordinal, containerColor = Color.Transparent) {
                MsgTab.entries.forEach { t ->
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
            MsgTab.GROUP -> {
                MessageThread(
                    messages = workspace.groupMessages,
                    currentUserId = currentUser.id,
                    usersDirectory = usersDirectory,
                    draft = draft,
                    onDraftChange = { draft = it },
                    onSend = { body, motivational ->
                        onSendMessage(body, null, motivational)
                        if (!motivational) draft = ""
                    },
                    onReport = { reportTarget = it },
                    modifier = Modifier.weight(1f),
                )
            }

            MsgTab.PRIVATE -> {
                if (privatePartnerId == null) {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (otherMembers.isEmpty()) {
                            item {
                                MorakmeenCard {
                                    Text(
                                        "ادعُ أعضاء آخرين للغرفة لبدء الرسائل الخاصة المعزولة بينكم.",
                                        modifier = Modifier.padding(18.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        } else {
                            items(otherMembers, key = { it.user.id }) { m ->
                                MorakmeenCard(onClick = { onOpenPrivateChat(m.user.id) }) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        UserAvatar(m.user.displayName, m.user.avatarUri, m.user.profileFrame)
                                        Column(Modifier.weight(1f)) {
                                            Text(m.user.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text(m.role.arabicLabel, style = MaterialTheme.typography.bodySmall, color = MetallicGold)
                                        }
                                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "فتح محادثة خاصة")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val partnerName = usersDirectory[privatePartnerId]?.displayName ?: "عضو"
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onOpenPrivateChat(null) }) {
                            Icon(Icons.Rounded.ArrowForward, contentDescription = "العودة")
                        }
                        Text("محادثة خاصة مع $partnerName", style = MaterialTheme.typography.titleMedium)
                    }
                    MessageThread(
                        messages = privateMessages,
                        currentUserId = currentUser.id,
                        usersDirectory = usersDirectory,
                        draft = draft,
                        onDraftChange = { draft = it },
                        onSend = { body, motivational ->
                            onSendMessage(body, privatePartnerId, motivational)
                            if (!motivational) draft = ""
                        },
                        onReport = { reportTarget = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            MsgTab.BOARD -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (workspace.announcements.isEmpty()) {
                            item {
                                MorakmeenCard {
                                    Text("لا توجد إعلانات بعد.", modifier = Modifier.padding(18.dp))
                                }
                            }
                        } else {
                            items(workspace.announcements, key = { it.id }) { ann ->
                                MorakmeenCard(
                                    borderColor = if (ann.isGlobal) MetallicGold else MaterialTheme.colorScheme.outlineVariant,
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (ann.isGlobal) GoldBadgePill("إعلان عام")
                                            if (ann.isPinned) GoldBadgePill("مثبّت", containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = SuccessGreen)
                                        }
                                        Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                        Text(ann.body, style = MaterialTheme.typography.bodyMedium)
                                        Text(formatDateTime(ann.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (canAnnounce) {
                        FloatingActionButton(
                            onClick = { showAnnouncementDialog = true },
                            containerColor = MetallicGold,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        ) { Icon(Icons.Rounded.Campaign, contentDescription = "نشر إعلان") }
                    }
                }
            }
        }
    }

    reportTarget?.let { msg ->
        AlertDialog(
            onDismissRequest = { reportTarget = null; reportReason = "" },
            title = { Text("الإبلاغ عن رسالة") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("سبب البلاغ") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportMessage(msg.roomId, msg.senderUserId, msg.id, reportReason)
                        reportTarget = null
                        reportReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningRed),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("إرسال البلاغ") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var pinned by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("نشر إعلان للغرفة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(body, { body = it }, label = { Text("محتوى الإعلان") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text("تثبيت أعلى الغرفة")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onPostAnnouncement(title, body, pinned); showAnnouncementDialog = false },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("نشر") }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun MessageThread(
    messages: List<MessageEntity>,
    currentUserId: String,
    usersDirectory: Map<String, PublicUser>,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: (String, Boolean) -> Unit,
    onReport: (MessageEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "ابدأ المحادثة برسالة تحفيزية لأعضاء الغرفة!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderUserId == currentUserId
                val senderName = usersDirectory[msg.senderUserId]?.displayName ?: "عضو"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.Start else Arrangement.End,
                ) {
                    Surface(
                        color = when {
                            msg.isMotivational -> MaterialTheme.colorScheme.primaryContainer
                            isMine -> DeepNavy
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.widthIn(max = 290.dp),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isMine) {
                                Text(senderName, style = MaterialTheme.typography.labelSmall, color = MetallicGold)
                            }
                            Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(formatTimeShort(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (isMine) {
                                    Icon(
                                        if (msg.isRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                        contentDescription = "حالة القراءة",
                                        tint = if (msg.isRead) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else {
                                    IconButton(
                                        onClick = { onReport(msg) },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(28.dp),
                                    ) {
                                        Icon(Icons.Rounded.Flag, contentDescription = "بلاغ", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Motivational Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MOTIVATIONAL_MESSAGES.take(4).forEach { quote ->
                AssistChip(
                    onClick = { onSend(quote, true) },
                    label = { Text(quote.take(26)) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MetallicGold) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        // Composer
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = { Text("اكتب رسالة...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("message_input"),
            )
            IconButton(
                onClick = { if (draft.isNotBlank()) onSend(draft, false) },
                modifier = Modifier.testTag("send_message_btn"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = MetallicGold)
            }
        }
    }
}
