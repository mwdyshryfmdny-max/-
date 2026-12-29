package com.example.ui.screens.rooms

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.local.RoomEntity
import com.example.data.local.RoomInvitationEntity
import com.example.data.local.RoomSettingsEntity
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.state.RoomWorkspaceState
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningRed

@Composable
fun MyRoomsScreen(
    rooms: List<RoomEntity>,
    activeRoomId: String?,
    onBack: () -> Unit,
    onSelectRoom: (String) -> Unit,
    onOpenDetails: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
) {
    BackHandler { onBack() }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("غرفي (${rooms.size})", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onJoinRoom, modifier = Modifier.testTag("myrooms_join_btn")) {
                Icon(Icons.Rounded.Key, contentDescription = "انضمام بكود", tint = MetallicGold)
            }
            IconButton(onClick = onCreateRoom, modifier = Modifier.testTag("myrooms_create_btn")) {
                Icon(Icons.Rounded.Add, contentDescription = "إنشاء غرفة", tint = MetallicGold)
            }
        }
        if (rooms.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                NoRoomEmptyState(onCreateRoom = onCreateRoom, onJoinRoom = onJoinRoom)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(rooms, key = { it.id }) { room ->
                    val type = runCatching { CompetitionType.valueOf(room.competitionType) }.getOrDefault(CompetitionType.GROUP)
                    MorakmeenCard(
                        onClick = { onSelectRoom(room.id); onBack() },
                        borderColor = if (room.id == activeRoomId) MetallicGold else MaterialTheme.colorScheme.outlineVariant,
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = MetallicGold)
                            Column(Modifier.weight(1f)) {
                                Text(room.name, style = MaterialTheme.typography.titleMedium)
                                Text("${type.arabicLabel} • حد الأعضاء ${room.memberLimit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onSelectRoom(room.id); onOpenDetails(room.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("إدارة")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateRoomScreen(
    onBack: () -> Unit,
    onCreate: (String, String, CompetitionType, RoomPrivacy, Int) -> Unit,
) {
    BackHandler { onBack() }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CompetitionType.GROUP) }
    var privacy by remember { mutableStateOf(RoomPrivacy.APPROVAL_REQUIRED) }
    var limit by remember { mutableStateOf("20") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("إنشاء غرفة جديدة", style = MaterialTheme.typography.headlineMedium)
        }
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("اسم الغرفة *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("create_room_name_input"))
            OutlinedTextField(desc, { desc = it }, label = { Text("وصف الغرفة وهدفها") }, modifier = Modifier.fillMaxWidth())

            Text("نوع المنافسة:", style = MaterialTheme.typography.titleSmall)
            CompetitionType.entries.forEach { t ->
                MorakmeenCard(
                    onClick = { type = t; if (t == CompetitionType.DUO) limit = "2" },
                    borderColor = if (type == t) MetallicGold else MaterialTheme.colorScheme.outlineVariant,
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = type == t, onClick = { type = t; if (t == CompetitionType.DUO) limit = "2" })
                        Text(t.arabicLabel, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Text("الخصوصية والانضمام:", style = MaterialTheme.typography.titleSmall)
            RoomPrivacy.entries.forEach { p ->
                MorakmeenCard(
                    onClick = { privacy = p },
                    borderColor = if (privacy == p) MetallicGold else MaterialTheme.colorScheme.outlineVariant,
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = privacy == p, onClick = { privacy = p })
                        Column {
                            Text(p.arabicLabel, style = MaterialTheme.typography.titleSmall)
                            Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (type != CompetitionType.DUO) {
                OutlinedTextField(limit, { limit = it }, label = { Text("الحد الأقصى للأعضاء") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            Button(
                onClick = { onCreate(name, desc, type, privacy, limit.toIntOrNull() ?: 20) },
                enabled = name.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("create_room_submit_btn"),
            ) { Text("إنشاء الغرفة وتوليد كود الدعوة") }
        }
    }
}

@Composable
fun JoinRoomScreen(
    onBack: () -> Unit,
    onJoin: (String) -> Unit,
) {
    BackHandler { onBack() }
    var code by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("الانضمام لغرفة", style = MaterialTheme.typography.headlineMedium)
        }
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("أدخل كود الدعوة الخاص بالغرفة للتحقق منه وطلب الانضمام.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase() },
                label = { Text("كود الدعوة") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("join_room_code_input"),
            )
            Button(
                onClick = { onJoin(code) },
                enabled = code.trim().length >= 4,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("join_room_submit_btn"),
            ) { Text("التحقق والانضمام") }
            Text(
                "ملاحظة أمان: يتم التحقق من صلاحية الكود وتاريخ الانتهاء وحد الأعضاء وسلطة موافقة المالك قبل منح العضوية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun RoomDetailsScreen(
    currentUser: PublicUser,
    workspace: RoomWorkspaceState,
    usersDirectory: Map<String, PublicUser>,
    onBack: () -> Unit,
    onCreateInvitation: (String, Int?, Boolean) -> Unit,
    onRevokeInvitation: (RoomInvitationEntity) -> Unit,
    onReviewRequest: (String, Boolean) -> Unit,
    onSetMemberRole: (String, String, RoomRole) -> Unit,
    onTransferOwnership: (String, String) -> Unit,
    onRemoveMember: (String, String) -> Unit,
    onUpdateSettings: (RoomSettingsEntity) -> Unit,
    onCreateTeam: (String, String) -> Unit,
    onLeaveRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onCopyToast: (String) -> Unit,
) {
    BackHandler { onBack() }
    val room = workspace.activeRoom ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("الغرفة غير متاحة") }
        return
    }
    val myRole = workspace.myMembership?.role?.let { runCatching { RoomRole.valueOf(it) }.getOrNull() } ?: RoomRole.MEMBER
    val isOwner = myRole == RoomRole.OWNER || currentUser.isSuperAdmin
    val canManage = isOwner || myRole == RoomRole.ADMIN
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var newTeamName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
                Column(Modifier.weight(1f)) {
                    Text(room.name, style = MaterialTheme.typography.headlineMedium)
                    Text("دورك: ${myRole.arabicLabel}", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
                }
            }
        }

        // Invitations (visible to Owner / Admin)
        if (canManage) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("أكواد الدعوة والروابط", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onCreateInvitation(room.id, 72, false) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("+ كود (72س)")
                        }
                    }
                    OutlinedButton(
                        onClick = { onCreateInvitation(room.id, null, true) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("إعادة توليد الكود وإلغاء السابق") }
                }
            }
            items(workspace.invitations, key = { it.id }) { inv ->
                MorakmeenCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(inv.code, style = MaterialTheme.typography.titleLarge, color = if (inv.isRevoked) WarningRed else MetallicGold)
                            Text(
                                if (inv.isRevoked) "ملغى" else "مستخدم ${inv.useCount} مرة" + (if (inv.expiresAt != null) " • ينتهي ${formatArabicDate(inv.expiresAt)}" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!inv.isRevoked) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(inv.code))
                                onCopyToast("تم نسخ الكود: ${inv.code}")
                            }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الكود") }
                            IconButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "انضم معي إلى غرفة «${room.name}» في تطبيق المراكمين!\nكود الدعوة: ${inv.code}\nhttps://almorakmeen.app/join/${inv.code}")
                                }
                                context.startActivity(Intent.createChooser(share, "مشاركة دعوة الغرفة"))
                            }) { Icon(Icons.Rounded.Share, contentDescription = "مشاركة الدعوة") }
                            IconButton(onClick = { onRevokeInvitation(inv) }) {
                                Icon(Icons.Rounded.Block, contentDescription = "إلغاء الكود", tint = WarningRed)
                            }
                        }
                    }
                }
            }

            // Pending Join Requests
            if (workspace.pendingRequests.isNotEmpty()) {
                item {
                    Text("طلبات الانضمام المعلقة (${workspace.pendingRequests.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
                }
                items(workspace.pendingRequests, key = { it.id }) { req ->
                    val applicant = usersDirectory[req.userId]
                    MorakmeenCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(applicant?.displayName ?: "مستخدم", style = MaterialTheme.typography.titleSmall)
                                Text("عبر الكود ${req.invitationCodeUsed}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onReviewRequest(req.id, true) }) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "قبول", tint = SuccessGreen)
                            }
                            IconButton(onClick = { onReviewRequest(req.id, false) }) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "رفض", tint = WarningRed)
                            }
                        }
                    }
                }
            }

            // Room Settings
            workspace.settings?.let { st ->
                item {
                    MorakmeenCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("إعدادات الغرفة", style = MaterialTheme.typography.titleMedium)
                            SettingToggleRow("السماح للأعضاء بإنشاء المهام", st.allowMembersCreateTasks) {
                                onUpdateSettings(st.copy(allowMembersCreateTasks = it))
                            }
                            SettingToggleRow("السماح للأعضاء بإنشاء التصويتات", st.allowMembersCreatePolls) {
                                onUpdateSettings(st.copy(allowMembersCreatePolls = it))
                            }
                            SettingToggleRow("السماح بالرسائل الخاصة بين الأعضاء", st.allowPrivateMessages) {
                                onUpdateSettings(st.copy(allowPrivateMessages = it))
                            }
                        }
                    }
                }
            }

            // Teams Creation
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(newTeamName, { newTeamName = it }, label = { Text("إنشاء فريق جديد") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = { if (newTeamName.isNotBlank()) { onCreateTeam(room.id, newTeamName); newTeamName = "" } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("إضافة") }
                }
            }
        }

        // Members List
        item {
            Text("الأعضاء (${workspace.members.size}/${room.memberLimit})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
        }
        items(workspace.members, key = { it.user.id }) { m ->
            MorakmeenCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UserAvatar(m.user.displayName, m.user.avatarUri, m.user.profileFrame, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(m.user.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("${m.role.arabicLabel} • ${m.pointsInRoom} نقطة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isOwner && m.role != RoomRole.OWNER && m.user.id != currentUser.id) {
                        IconButton(onClick = {
                            onSetMemberRole(room.id, m.user.id, if (m.role == RoomRole.ADMIN) RoomRole.MEMBER else RoomRole.ADMIN)
                        }) {
                            Icon(Icons.Rounded.Security, contentDescription = "تبديل إشراف", tint = MetallicGold)
                        }
                        IconButton(onClick = { onTransferOwnership(room.id, m.user.id) }) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "نقل الملكية", tint = SuccessGreen)
                        }
                    }
                    if (canManage && m.role != RoomRole.OWNER && m.user.id != currentUser.id) {
                        IconButton(onClick = { onRemoveMember(room.id, m.user.id) }) {
                            Icon(Icons.Rounded.PersonRemove, contentDescription = "إزالة العضو", tint = WarningRed)
                        }
                    }
                }
            }
        }

        // Leave / Delete Actions
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (myRole != RoomRole.OWNER) {
                    OutlinedButton(
                        onClick = { onLeaveRoom(room.id) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("مغادرة الغرفة", color = WarningRed) }
                }
                if (isOwner) {
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = WarningRed),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("إغلاق وحذف الغرفة نهائياً") }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = "حذف غرفة «${room.name}»",
            body = "سيتم حذف الغرفة وأكواد الدعوة وإعداداتها بشكل دائم.",
            confirmText = "حذف نهائي",
            onConfirm = { showDeleteConfirm = false; onDeleteRoom(room.id) },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
