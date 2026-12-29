package com.example.ui.screens.account

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AchievementEntity
import com.example.data.local.NotificationEntity
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AccountScreen(
    user: PublicUser,
    totalPoints: Int,
    roomCount: Int,
    achievementsCount: Int,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onOpenMyRooms: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSuperAdmin: () -> Unit,
    onUpdateProfile: (String, String?, ProfileTitle, ProfileFrame, String) -> Unit,
    onLogout: () -> Unit,
) {
    val level = UserLevel.fromPoints(totalPoints)
    val levelSpan = (level.nextPoints - level.minPoints).coerceAtLeast(1)
    val progress = ((totalPoints - level.minPoints).toFloat() / levelSpan).coerceIn(0f, 1f)
    var showEditProfile by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.statusBarsPadding())
            MorakmeenCard(
                containerColor = DeepNavy,
                borderColor = MetallicGold.copy(alpha = 0.5f),
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        UserAvatar(user.displayName, user.avatarUri, user.profileFrame, size = 64.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(user.displayName, style = MaterialTheme.typography.headlineMedium, color = androidx.compose.ui.graphics.Color.White)
                            Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = DarkInkMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GoldBadgePill(user.profileTitle.arabicLabel)
                                if (user.isSuperAdmin) {
                                    GoldBadgePill("مدير عام", containerColor = WarningRedContainerDark, contentColor = WarningRed)
                                }
                            }
                        }
                        IconButton(onClick = { showEditProfile = true }, modifier = Modifier.testTag("edit_profile_btn")) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل الملف الشخصي", tint = MetallicGold)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المستوى: ${level.arabicLabel}", style = MaterialTheme.typography.labelLarge, color = MetallicGold)
                            Text("$totalPoints / ${level.nextPoints} نقطة", style = MaterialTheme.typography.labelSmall, color = DarkInkMuted)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = MetallicGold,
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("مجموع نقاطي", "$totalPoints", Icons.Rounded.Stars, MetallicGold, Modifier.weight(1f))
                StatTile("غرفي", "$roomCount", Icons.Rounded.Groups, InfoBlue, Modifier.weight(1f))
                StatTile("الأوسمة", "$achievementsCount", Icons.Rounded.WorkspacePremium, SuccessGreen, Modifier.weight(1f))
            }
        }

        item {
            MorakmeenCard {
                Column {
                    AccountMenuRow("غرفي", "إدارة والانتقال بين الغرف المعزولة", Icons.Rounded.MeetingRoom, onOpenMyRooms)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountMenuRow("الإنجازات والأوسمة", "عرض جميع الشارات والمستويات", Icons.Rounded.EmojiEvents, onOpenAchievements)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountMenuRow("الإحصائيات", "ملخص نشاطك وتقدمك عبر الوقت", Icons.Rounded.BarChart, onOpenStatistics)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountMenuRow("الإعدادات والأمان", "كلمة المرور، الإشعارات، الويدجت", Icons.Rounded.Settings, onOpenSettings)
                    if (user.isSuperAdmin) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AccountMenuRow(
                            "لوحة المدير العام",
                            "إدارة المستخدمين والغرف والبلاغات وسجل التدقيق",
                            Icons.Rounded.AdminPanelSettings,
                            onOpenSuperAdmin,
                            tint = MetallicGold,
                            testTag = "open_super_admin_btn",
                        )
                    }
                }
            }
        }

        item {
            MorakmeenCard {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, contentDescription = null, tint = MetallicGold)
                        Text("الوضع الليلي الفاخر", style = MaterialTheme.typography.titleSmall)
                    }
                    Switch(checked = darkTheme, onCheckedChange = onToggleTheme, modifier = Modifier.testTag("theme_toggle_switch"))
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("logout_btn"),
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, tint = WarningRed)
                Spacer(Modifier.width(8.dp))
                Text("تسجيل الخروج بأمان", color = WarningRed)
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            user = user,
            totalPoints = totalPoints,
            onDismiss = { showEditProfile = false },
            onSave = { name, uri, title, frame ->
                onUpdateProfile(name, uri, title, frame, user.profileBackground)
                showEditProfile = false
            },
        )
    }
}

@Composable
private fun AccountMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileDialog(
    user: PublicUser,
    totalPoints: Int,
    onDismiss: () -> Unit,
    onSave: (String, String?, ProfileTitle, ProfileFrame) -> Unit,
) {
    var name by remember { mutableStateOf(user.displayName) }
    var avatarUri by remember { mutableStateOf(user.avatarUri) }
    var title by remember { mutableStateOf(user.profileTitle) }
    var frame by remember { mutableStateOf(user.profileFrame) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri.toString()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تخصيص الملف الشخصي") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UserAvatar(name.ifEmpty { "م" }, avatarUri, frame, size = 56.dp)
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("اختيار صورة")
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("الاسم الظاهر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("اللقب:", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileTitle.entries.forEach { t ->
                        val unlocked = totalPoints >= t.unlockPoints
                        FilterChip(
                            selected = title == t,
                            onClick = { if (unlocked) title = t },
                            enabled = unlocked,
                            label = { Text(if (unlocked) t.arabicLabel else "${t.arabicLabel} (${t.unlockPoints})") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Text("إطار الصورة:", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileFrame.entries.forEach { f ->
                        FilterChip(
                            selected = frame == f,
                            onClick = { frame = f },
                            label = { Text(f.arabicLabel) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, avatarUri, title, frame) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}

@Composable
fun AchievementsScreen(
    achievements: List<AchievementEntity>,
    totalPoints: Int,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val allLevels = UserLevel.entries
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("الإنجازات والمستويات", style = MaterialTheme.typography.headlineMedium)
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("مستويات المراكمين", style = MaterialTheme.typography.titleMedium) }
            items(allLevels) { lvl ->
                val unlocked = totalPoints >= lvl.minPoints
                MorakmeenCard(borderColor = if (unlocked) MetallicGold else MaterialTheme.colorScheme.outlineVariant) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (unlocked) Icons.Rounded.Verified else Icons.Rounded.Lock, contentDescription = null, tint = if (unlocked) MetallicGold else MaterialTheme.colorScheme.outline)
                        Text(lvl.arabicLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text("${lvl.minPoints}+ نقطة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Text("الأوسمة المكتسبة (${achievements.size})", style = MaterialTheme.typography.titleMedium) }
            if (achievements.isEmpty()) {
                item {
                    MorakmeenCard { Text("أكمل أول مهمة لتحصل على وسام «البداية القوية»!", modifier = Modifier.padding(16.dp)) }
                }
            } else {
                items(achievements) { ach ->
                    MorakmeenCard(borderColor = SuccessGreen.copy(alpha = 0.5f)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MetallicGold)
                            Column(Modifier.weight(1f)) {
                                Text(ach.titleArabic, style = MaterialTheme.typography.titleSmall)
                                Text(ach.descriptionArabic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatArabicDate(ach.earnedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatisticsScreen(
    totalPoints: Int,
    roomCount: Int,
    streakDays: Int,
    weeklyReport: WeeklyReportSummary,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("الإحصائيات", style = MaterialTheme.typography.headlineMedium)
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("إجمالي النقاط", "$totalPoints", Icons.Rounded.Stars, MetallicGold, Modifier.weight(1f))
                StatTile("عدد الغرف", "$roomCount", Icons.Rounded.Groups, InfoBlue, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("سلسلة النشاط", "$streakDays يوم", Icons.Rounded.LocalFireDepartment, AmberStreak, Modifier.weight(1f))
                StatTile("مكتمل هذا الأسبوع", "${weeklyReport.completedThisWeek}", Icons.Rounded.CheckCircle, SuccessGreen, Modifier.weight(1f))
            }
            MorakmeenCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("مؤشر الإنتاجية المتوازنة", style = MaterialTheme.typography.titleMedium)
                    Text("• مهام قيد الإنجاز: ${weeklyReport.pendingTasks}", style = MaterialTheme.typography.bodyMedium)
                    Text("• مهام مؤجلة برفق (دون خصم): ${weeklyReport.postponedTasks}", style = MaterialTheme.typography.bodyMedium)
                    Text("• نقاط مكتسبة هذا الأسبوع: +${weeklyReport.pointsEarnedThisWeek}", style = MaterialTheme.typography.bodyMedium, color = SuccessGreen)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    notifTasks: Boolean,
    notifMessages: Boolean,
    notifCompetition: Boolean,
    notifAnnouncements: Boolean,
    onBack: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleNotif: (String, Boolean) -> Unit,
    onChangePassword: (String, String, String) -> Unit,
    onDeleteAccount: (String) -> Unit,
) {
    BackHandler { onBack() }
    var curPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var deletePass by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()),
    ) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("الإعدادات والأمان", style = MaterialTheme.typography.headlineMedium)
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MorakmeenCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("المظهر والإشعارات", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الوضع الليلي")
                        Switch(darkTheme, onToggleTheme)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إشعارات المهام والمواعيد")
                        Switch(notifTasks, { onToggleNotif("tasks", it) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إشعارات الرسائل")
                        Switch(notifMessages, { onToggleNotif("messages", it) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("تحديثات المنافسة والتحديات")
                        Switch(notifCompetition, { onToggleNotif("competition", it) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إعلانات الغرف والإدارة")
                        Switch(notifAnnouncements, { onToggleNotif("announcements", it) })
                    }
                }
            }

            MorakmeenCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تغيير كلمة المرور", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(curPass, { curPass = it }, label = { Text("كلمة المرور الحالية") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newPass, { newPass = it }, label = { Text("كلمة المرور الجديدة") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(confirmPass, { confirmPass = it }, label = { Text("تأكيد كلمة المرور الجديدة") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onChangePassword(curPass, newPass, confirmPass); curPass = ""; newPass = ""; confirmPass = "" },
                        enabled = curPass.isNotEmpty() && newPass.length >= 6 && newPass == confirmPass,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("تحديث كلمة المرور") }
                }
            }

            MorakmeenCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MetallicGold)
                        Text("ويدجت الشاشة الرئيسية الأصلية", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "التطبيق يتضمن 3 أحجام ويدجت Android أصلية (صغير، متوسط، كبير). اضغط مطولاً على الشاشة الرئيسية لجهازك > الأدوات (Widgets) > المراكمين، وستتمكن من اختيار غرفة مختلفة لكل ويدجت مع دعم العمل بدون إنترنت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            MorakmeenCard(borderColor = WarningRed.copy(alpha = 0.5f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حذف الحساب بأمان", style = MaterialTheme.typography.titleMedium, color = WarningRed)
                    Text("سيتم إلغاء الجلسات ورموز الاسترداد وإخفاء بيانات حسابك بشكل دائم.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("طلب حذف الحساب", color = WarningRed) }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false; deletePass = "" },
            title = { Text("تأكيد حذف الحساب") },
            text = {
                OutlinedTextField(
                    deletePass,
                    { deletePass = it },
                    label = { Text("أدخل كلمة المرور للتأكيد") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = { onDeleteAccount(deletePass); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningRed),
                    enabled = deletePass.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("حذف نهائي") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, contentDescription = "رجوع") }
            Text("الإشعارات", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (notifications.any { !it.isRead }) {
                TextButton(onClick = onMarkAllRead, modifier = Modifier.heightIn(min = 48.dp)) { Text("قراءة الكل") }
            }
        }
        if (notifications.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد إشعارات حالياً", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(notifications, key = { it.id }) { n ->
                    MorakmeenCard(
                        onClick = { onMarkRead(n.id) },
                        borderColor = if (!n.isRead) MetallicGold.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(formatDateTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
