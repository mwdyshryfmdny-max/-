package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

private enum class AdminTab(val label: String) {
    STATS("الإحصائيات"),
    USERS("المستخدمون"),
    ROOMS("الغرف"),
    REPORTS("البلاغات"),
    GLOBAL("إدارة المنصة"),
    AUDIT("سجل التدقيق"),
}

@Composable
fun SuperAdminScreen(
    currentUser: PublicUser,
    totalUsers: Int,
    activeRooms: Int,
    completedTasks: Int,
    openReports: Int,
    users: List<PublicUser>,
    rooms: List<RoomEntity>,
    reports: List<ReportEntity>,
    globalAnnouncements: List<RoomAnnouncementEntity>,
    globalChallenges: List<ChallengeEntity>,
    auditLogs: List<AdminAuditLogEntity>,
    appSettings: List<AppSettingEntity>,
    onBack: () -> Unit,
    onSetUserStatus: (String, AccountStatus) -> Unit,
    onSetUserRole: (String, GlobalRole) -> Unit,
    onSetRoomStatus: (String, RoomStatus) -> Unit,
    onResolveReport: (String, ReportStatus, String) -> Unit,
    onPublishAnnouncement: (String, String) -> Unit,
    onCreateGlobalChallenge: (String, String, Int) -> Unit,
    onBroadcastNotification: (String?, String, String) -> Unit,
    onSaveSetting: (String, String) -> Unit,
) {
    BackHandler { onBack() }

    if (!currentUser.isSuperAdmin) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("غير مصرح: هذه اللوحة مخصصة للمدير العام فقط")
        }
        return
    }

    var tab by remember { mutableStateOf(AdminTab.STATS) }
    var search by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MetallicGold)
            Spacer(Modifier.width(8.dp))
            Text("لوحة المدير العام", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        }

        ScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 12.dp, containerColor = Color.Transparent) {
            AdminTab.entries.forEach { t ->
                Tab(selected = tab == t, onClick = { tab = t }, text = { Text(t.label) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }

        when (tab) {
            AdminTab.STATS -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("إجمالي المستخدمين", "$totalUsers", Icons.Rounded.People, InfoBlue, Modifier.weight(1f))
                            StatTile("غرف نشطة", "$activeRooms", Icons.Rounded.MeetingRoom, MetallicGold, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("مهام مكتملة", "$completedTasks", Icons.Rounded.TaskAlt, SuccessGreen, Modifier.weight(1f))
                            StatTile("بلاغات مفتوحة", "$openReports", Icons.Rounded.Report, WarningRed, Modifier.weight(1f))
                        }
                    }
                    item {
                        MorakmeenCard(borderColor = MetallicGold.copy(alpha = 0.45f)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("حالة الحماية والخصوصية", style = MaterialTheme.typography.titleMedium)
                                Text("• كلمات المرور ورموز الاسترداد مشفّرة بالكامل ولا تُعرض لأي مدير.", style = MaterialTheme.typography.bodySmall)
                                Text("• جميع العمليات الإدارية تُسجل في سجل تدقيق دائم غير قابل للتعديل.", style = MaterialTheme.typography.bodySmall)
                                Text("• المزامنة السحابية بين الأجهزة تتطلب ربط خادم خلفي مستقل عند النشر.", style = MaterialTheme.typography.bodySmall, color = MetallicGold)
                            }
                        }
                    }
                }
            }

            AdminTab.USERS -> {
                val filtered = users.filter {
                    search.isBlank() || it.displayName.contains(search, true) || it.username.contains(search, true)
                }
                Column(Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("بحث بالاسم أو اسم المستخدم...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("admin_user_search"),
                    )
                    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { u ->
                            MorakmeenCard {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        UserAvatar(u.displayName, u.avatarUri, u.profileFrame, size = 40.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text("@${u.username} • ${u.globalRole.arabicLabel} • ${formatArabicDate(u.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        GoldBadgePill(
                                            text = u.accountStatus.arabicLabel,
                                            containerColor = if (u.accountStatus == AccountStatus.ACTIVE) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                            contentColor = if (u.accountStatus == AccountStatus.ACTIVE) SuccessGreen else WarningRed,
                                        )
                                    }
                                    if (u.id != currentUser.id) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    onSetUserStatus(u.id, if (u.accountStatus == AccountStatus.ACTIVE) AccountStatus.SUSPENDED else AccountStatus.ACTIVE)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) { Text(if (u.accountStatus == AccountStatus.ACTIVE) "إيقاف" else "تفعيل") }
                                            OutlinedButton(
                                                onClick = {
                                                    onSetUserRole(u.id, if (u.globalRole == GlobalRole.SUPER_ADMIN) GlobalRole.USER else GlobalRole.SUPER_ADMIN)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) { Text(if (u.globalRole == GlobalRole.SUPER_ADMIN) "خفض الصلاحية" else "ترقية لمدير") }
                                            TextButton(
                                                onClick = { onSetUserStatus(u.id, AccountStatus.DELETED) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) { Text("حذف", color = WarningRed) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.ROOMS -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rooms, key = { it.id }) { room ->
                        val status = runCatching { RoomStatus.valueOf(room.status) }.getOrDefault(RoomStatus.ACTIVE)
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(room.name, style = MaterialTheme.typography.titleMedium)
                                    GoldBadgePill(status.arabicLabel)
                                }
                                Text("الحد الأقصى: ${room.memberLimit} • أُنشئت ${formatArabicDate(room.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onSetRoomStatus(room.id, if (status == RoomStatus.ACTIVE) RoomStatus.SUSPENDED else RoomStatus.ACTIVE) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(if (status == RoomStatus.ACTIVE) "تعليق الغرفة" else "إعادة تفعيل")
                                    }
                                    TextButton(onClick = { onSetRoomStatus(room.id, RoomStatus.CLOSED) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("إغلاق", color = WarningRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.REPORTS -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (reports.isEmpty()) {
                        item { MorakmeenCard { Text("لا توجد بلاغات حالياً.", modifier = Modifier.padding(18.dp)) } }
                    } else {
                        items(reports, key = { it.id }) { rep ->
                            val st = runCatching { ReportStatus.valueOf(rep.status) }.getOrDefault(ReportStatus.OPEN)
                            MorakmeenCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        GoldBadgePill(st.arabicLabel)
                                        Text(formatDateTime(rep.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                                    if (st == ReportStatus.OPEN) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onResolveReport(rep.id, ReportStatus.RESOLVED, "تمت المراجعة واتخاذ الإجراء") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تم الحل") }
                                            OutlinedButton(onClick = { onResolveReport(rep.id, ReportStatus.DISMISSED, "البلاغ غير مطابق") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("رفض") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.GLOBAL -> {
                var annTitle by remember { mutableStateOf("") }
                var annBody by remember { mutableStateOf("") }
                var chTitle by remember { mutableStateOf("") }
                var chDesc by remember { mutableStateOf("") }
                var chPts by remember { mutableStateOf("50") }
                var notifTitle by remember { mutableStateOf("") }
                var notifBody by remember { mutableStateOf("") }
                var settingKey by remember { mutableStateOf("default_daily_bonus") }
                var settingVal by remember { mutableStateOf("10") }

                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("نشر إعلان عام للمنصة (${globalAnnouncements.size})", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(annTitle, { annTitle = it }, label = { Text("عنوان الإعلان") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(annBody, { annBody = it }, label = { Text("نص الإعلان") }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onPublishAnnouncement(annTitle, annBody); annTitle = ""; annBody = "" }, enabled = annTitle.isNotBlank() && annBody.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("نشر الإعلان") }
                            }
                        }
                    }
                    item {
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("تحدٍ عام لجميع الغرف (${globalChallenges.size})", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(chTitle, { chTitle = it }, label = { Text("عنوان التحدي") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(chDesc, { chDesc = it }, label = { Text("الوصف") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(chPts, { chPts = it }, label = { Text("النقاط") }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onCreateGlobalChallenge(chTitle, chDesc, chPts.toIntOrNull() ?: 50); chTitle = ""; chDesc = "" }, enabled = chTitle.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("إطلاق التحدي") }
                            }
                        }
                    }
                    item {
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إرسال إشعار جماعي لكل المستخدمين", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(notifTitle, { notifTitle = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(notifBody, { notifBody = it }, label = { Text("الرسالة") }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onBroadcastNotification(null, notifTitle, notifBody); notifTitle = ""; notifBody = "" }, enabled = notifTitle.isNotBlank() && notifBody.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("إرسال للجميع") }
                            }
                        }
                    }
                    item {
                        MorakmeenCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إعدادات التطبيق (${appSettings.size})", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(settingKey, { settingKey = it }, label = { Text("المفتاح") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(settingVal, { settingVal = it }, label = { Text("القيمة") }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onSaveSetting(settingKey, settingVal) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("حفظ الإعداد") }
                            }
                        }
                    }
                }
            }

            AdminTab.AUDIT -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(auditLogs, key = { it.id }) { log ->
                        MorakmeenCard {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    GoldBadgePill(log.action)
                                    Text(formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(log.details, style = MaterialTheme.typography.bodyMedium)
                                Text("بواسطة: ${log.actorDisplayName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
