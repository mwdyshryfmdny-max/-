package com.example.ui.screens.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GoldBadgePill
import com.example.ui.components.MorakmeenCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningRed

private enum class AuthMode { LOGIN, REGISTER, RECOVER, ADMIN_SETUP }

@Composable
fun AuthScreen(
    superAdminExists: Boolean,
    authError: String?,
    onClearError: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String, String?) -> Unit,
    onSetupSuperAdmin: (String, String, String, String) -> Unit,
    onRecover: (String, String, String, String, (String) -> Unit) -> Unit,
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recoveryCode by remember { mutableStateOf("") }
    var avatarUri by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }
    var freshRecoveryAfterReset by remember { mutableStateOf<String?>(null) }

    val clipboard = LocalClipboardManager.current
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) avatarUri = uri.toString() }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798572626085)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        // Branded Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_hero_banner_1798572626085,
                contentDescription = "شعار المراكمين",
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MidnightNavy.copy(alpha = 0.25f),
                                MidnightNavy.copy(alpha = 0.88f),
                                MaterialTheme.colorScheme.background,
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GoldBadgePill(text = "AL MORAKMEEN")
                Text(
                    text = "المراكمين",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                )
                Text(
                    text = "راكمنا كتير... بس هنخلّصها سوا!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MetallicGold,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Mode Switch Tabs
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    AuthMode.LOGIN to "دخول",
                    AuthMode.REGISTER to "حساب جديد",
                    AuthMode.RECOVER to "استرداد",
                )
                tabs.forEachIndexed { idx, (tabMode, label) ->
                    SegmentedButton(
                        selected = mode == tabMode,
                        onClick = {
                            mode = tabMode
                            onClearError()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(label) }
                }
            }

            if (!authError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = WarningRed)
                        Text(authError, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            AnimatedContent(targetState = mode, label = "auth_mode") { currentMode ->
                MorakmeenCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = when (currentMode) {
                                AuthMode.LOGIN -> "تسجيل الدخول بحسابك"
                                AuthMode.REGISTER -> "إنشاء حساب مستقل جديد"
                                AuthMode.RECOVER -> "استرداد الحساب برمز الأمان"
                                AuthMode.ADMIN_SETUP -> "إعداد المدير العام الأول"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = when (currentMode) {
                                AuthMode.LOGIN -> "بدون بريد إلكتروني أو حساب Google — فقط اسم المستخدم وكلمة المرور."
                                AuthMode.REGISTER -> "ستحصل على رمز استرداد خاص بعد التسجيل لحماية حسابك."
                                AuthMode.RECOVER -> "أدخل رمز الاسترداد السري لإعادة تعيين كلمة المرور."
                                AuthMode.ADMIN_SETUP -> "إعداد أولي آمن لمرة واحدة فقط لإنشاء حساب المدير العام، ثم يُقفل تلقائياً."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (currentMode == AuthMode.REGISTER) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                UserAvatar(
                                    displayName = displayName.ifEmpty { "م" },
                                    avatarUri = avatarUri,
                                    size = 56.dp,
                                    modifier = Modifier.clickable {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                )
                                TextButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (avatarUri == null) "صورة شخصية (اختياري)" else "تغيير الصورة")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it; onClearError() },
                            label = { Text("اسم المستخدم (إنجليزي وأرقام)") },
                            leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("auth_username_input"),
                        )

                        if (currentMode == AuthMode.REGISTER || currentMode == AuthMode.ADMIN_SETUP) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it; onClearError() },
                                label = { Text("الاسم الظاهر") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_display_name_input"),
                            )
                        }

                        if (currentMode == AuthMode.RECOVER) {
                            OutlinedTextField(
                                value = recoveryCode,
                                onValueChange = { recoveryCode = it; onClearError() },
                                label = { Text("رمز الاسترداد (MRK-XXXX-XXXX-XXXX)") },
                                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_recovery_code_input"),
                            )
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; onClearError() },
                            label = { Text(if (currentMode == AuthMode.RECOVER) "كلمة المرور الجديدة" else "كلمة المرور") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "إظهار أو إخفاء كلمة المرور",
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                        )

                        if (currentMode != AuthMode.LOGIN) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it; onClearError() },
                                label = { Text("تأكيد كلمة المرور") },
                                leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_input"),
                            )
                        }

                        Button(
                            onClick = {
                                when (currentMode) {
                                    AuthMode.LOGIN -> onLogin(username, password)
                                    AuthMode.REGISTER -> onRegister(username, displayName, password, confirmPassword, avatarUri)
                                    AuthMode.ADMIN_SETUP -> onSetupSuperAdmin(username, displayName, password, confirmPassword)
                                    AuthMode.RECOVER -> onRecover(username, recoveryCode, password, confirmPassword) { fresh ->
                                        freshRecoveryAfterReset = fresh
                                        mode = AuthMode.LOGIN
                                        password = ""
                                        confirmPassword = ""
                                        recoveryCode = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("auth_submit_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                when (currentMode) {
                                    AuthMode.LOGIN -> "تسجيل الدخول"
                                    AuthMode.REGISTER -> "إنشاء الحساب"
                                    AuthMode.RECOVER -> "استرداد وتعيين كلمة مرور جديدة"
                                    AuthMode.ADMIN_SETUP -> "تفعيل حساب المدير العام"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }

            // One-time Super Admin Setup Entry (hidden forever once claimed)
            if (!superAdminExists) {
                MorakmeenCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    borderColor = MetallicGold.copy(alpha = 0.55f),
                    onClick = {
                        mode = if (mode == AuthMode.ADMIN_SETUP) AuthMode.LOGIN else AuthMode.ADMIN_SETUP
                        onClearError()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("first_run_super_admin_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MetallicGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إعداد المدير العام الأول", style = MaterialTheme.typography.titleSmall, color = MetallicGold)
                            Text(
                                "أول تشغيل للتطبيق — أنشئ حساب الإدارة العليا الآن ثم سيُقفل هذا الخيار نهائياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MetallicGold)
                    }
                }
            }

            // Honest architecture notice
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    Text(
                        "كلمات المرور ورموز الاسترداد مشفّرة بـ PBKDF2-SHA256 مع حماية ضد تخمين كلمات المرور (قفل مؤقت بعد 5 محاولات). البيانات تعمل الآن محلياً في قاعدة Room SQLite آمنة — للمزامنة السحابية بين الأجهزة يلزم ربط خادم خلفي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (freshRecoveryAfterReset != null) {
        RecoveryCodeDialog(
            code = freshRecoveryAfterReset!!,
            onCopy = { clipboard.setText(AnnotatedString(freshRecoveryAfterReset!!)) },
            onDismiss = { freshRecoveryAfterReset = null },
        )
    }
}

@Composable
fun RecoveryCodeDialog(
    code: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    var acknowledged by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (acknowledged) onDismiss() },
        icon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = MetallicGold) },
        title = { Text("احفظ رمز الاسترداد الآن", textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "لن يظهر هذا الرمز مرة أخرى ولا يمكن حتى للإدارة رؤيته. احتفظ به في مكان آمن لاستعادة حسابك إذا نسيت كلمة المرور.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    color = DeepNavy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.titleMedium,
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = { onCopy(); copied = true },
                            modifier = Modifier.testTag("copy_recovery_code_btn"),
                        ) {
                            Icon(
                                if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ رمز الاسترداد",
                                tint = if (copied) SuccessGreen else MetallicGold,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { acknowledged = !acknowledged },
                ) {
                    Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                    Text("قمت بحفظ رمز الاسترداد في مكان آمن", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                enabled = acknowledged,
                modifier = Modifier.heightIn(min = 48.dp).testTag("recovery_saved_continue_btn"),
            ) { Text("متابعة") }
        },
    )
}
