package com.example.ui.screens.tasks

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.TaskEntity
import com.example.data.local.TaskSubtaskEntity
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.state.RoomWorkspaceState
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningRed

private enum class TaskFilter(val label: String) {
    ALL("الكل"),
    ACTIVE("قيد العمل"),
    COMPLETED("مكتملة"),
    SHARED("مشتركة"),
    DAILY("يومية"),
    WEEKLY("أسبوعية"),
}

@Composable
fun TasksScreen(
    currentUser: PublicUser,
    workspace: RoomWorkspaceState,
    usersDirectory: Map<String, PublicUser>,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onCreateTask: (String, String, String, TaskDifficulty, TaskRecurrence, Boolean, String, Long?, String, String?, List<String>) -> Unit,
    onUpdateTask: (String, String, String, String, TaskDifficulty, String, String?, Long?) -> Unit,
    onStatusChange: (String, TaskStatus) -> Unit,
    onPostpone: (String, Int) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddSubtask: (String, String) -> Unit,
    onToggleSubtask: (String, Boolean) -> Unit,
) {
    if (workspace.activeRoom == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
            NoRoomEmptyState(onCreateRoom = onCreateRoom, onJoinRoom = onJoinRoom)
        }
        return
    }

    var filter by remember { mutableStateOf(TaskFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val filtered = remember(workspace.tasks, filter) {
        workspace.tasks.filter { task ->
            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> task.status == TaskStatus.NOT_STARTED.name || task.status == TaskStatus.IN_PROGRESS.name || task.status == TaskStatus.OVERDUE.name
                TaskFilter.COMPLETED -> task.status == TaskStatus.COMPLETED.name
                TaskFilter.SHARED -> task.isShared
                TaskFilter.DAILY -> task.recurrence == TaskRecurrence.DAILY.name
                TaskFilter.WEEKLY -> task.recurrence == TaskRecurrence.WEEKLY.name
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("المهام", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        workspace.activeRoom.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicGold,
                    )
                }
                GoldBadgePill(
                    text = "${workspace.tasks.count { it.status == TaskStatus.COMPLETED.name }} / ${workspace.tasks.size} مكتملة",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = SuccessGreen,
                )
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(48.dp))
                        Text("لا توجد مهام في هذا القسم", style = MaterialTheme.typography.titleMedium)
                        Text("اضغط زر + لإضافة مهمة جديدة وكسب النقاط.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            subtasks = workspace.subtasksByTask[task.id].orEmpty(),
                            assigneeName = usersDirectory[task.assignedUserId]?.displayName ?: "عضو",
                            onStatusChange = { onStatusChange(task.id, it) },
                            onPostpone = { onPostpone(task.id, 1) },
                            onEdit = { editingTask = task },
                            onDelete = { onDeleteTask(task.id) },
                            onAddSubtask = { title -> onAddSubtask(task.id, title) },
                            onToggleSubtask = onToggleSubtask,
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MetallicGold,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_task_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "إضافة مهمة جديدة")
        }
    }

    if (showCreateDialog) {
        TaskEditorDialog(
            titleHeading = "مهمة جديدة",
            existing = null,
            members = workspace.members,
            defaultAssigneeId = currentUser.id,
            onDismiss = { showCreateDialog = false },
            onSave = { title, desc, cat, diff, rec, shared, assignee, deadline, notes, proof, subs ->
                onCreateTask(title, desc, cat, diff, rec, shared, assignee, deadline, notes, proof, subs)
                showCreateDialog = false
            },
        )
    }

    editingTask?.let { t ->
        TaskEditorDialog(
            titleHeading = "تعديل المهمة",
            existing = t,
            members = workspace.members,
            defaultAssigneeId = t.assignedUserId,
            onDismiss = { editingTask = null },
            onSave = { title, desc, cat, diff, _, _, _, deadline, notes, proof, _ ->
                onUpdateTask(t.id, title, desc, cat, diff, notes, proof, deadline)
                editingTask = null
            },
        )
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    subtasks: List<TaskSubtaskEntity>,
    assigneeName: String,
    onStatusChange: (TaskStatus) -> Unit,
    onPostpone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (String, Boolean) -> Unit,
) {
    val status = runCatching { TaskStatus.valueOf(task.status) }.getOrDefault(TaskStatus.NOT_STARTED)
    val difficulty = runCatching { TaskDifficulty.valueOf(task.difficulty) }.getOrDefault(TaskDifficulty.MEDIUM)
    val recurrence = runCatching { TaskRecurrence.valueOf(task.recurrence) }.getOrDefault(TaskRecurrence.NONE)
    var expanded by remember { mutableStateOf(false) }
    var newSubtask by remember { mutableStateOf("") }

    val statusColor = when (status) {
        TaskStatus.COMPLETED -> SuccessGreen
        TaskStatus.IN_PROGRESS -> InfoBlue
        TaskStatus.OVERDUE -> WarningRed
        TaskStatus.CANCELLED -> MaterialTheme.colorScheme.outline
        TaskStatus.NOT_STARTED -> MetallicGold
    }

    MorakmeenCard(
        onClick = { expanded = !expanded },
        borderColor = if (status == TaskStatus.COMPLETED) SuccessGreen.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.fillMaxWidth().testTag("task_card_${task.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        onStatusChange(if (status == TaskStatus.COMPLETED) TaskStatus.IN_PROGRESS else TaskStatus.COMPLETED)
                    },
                    modifier = Modifier.testTag("toggle_task_done_${task.id}"),
                ) {
                    Icon(
                        if (status == TaskStatus.COMPLETED) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "تبديل الإكمال",
                        tint = if (status == TaskStatus.COMPLETED) SuccessGreen else MetallicGold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (status == TaskStatus.COMPLETED) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${task.category} • $assigneeName${if (task.isShared) " • مشتركة" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                GoldBadgePill(text = "+${task.pointValue}")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GoldBadgePill(
                    text = status.arabicLabel,
                    containerColor = statusColor.copy(alpha = 0.14f),
                    contentColor = statusColor,
                )
                GoldBadgePill(
                    text = difficulty.arabicLabel,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (recurrence != TaskRecurrence.NONE) {
                    GoldBadgePill(
                        text = recurrence.arabicLabel,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = InfoBlue,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (task.deadlineAt != null) {
                    Text(formatArabicDate(task.deadlineAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (task.description.isNotBlank()) {
                    Text(task.description, style = MaterialTheme.typography.bodyMedium)
                }
                if (task.notes.isNotBlank()) {
                    Text("ملاحظات: ${task.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!task.proofUri.isNullOrBlank()) {
                    AsyncImage(
                        model = task.proofUri,
                        contentDescription = "مرفق إثبات الإنجاز",
                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
                // Subtasks
                if (subtasks.isNotEmpty()) {
                    Text("الخطوات الفرعية:", style = MaterialTheme.typography.labelLarge)
                    subtasks.forEach { st ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { onToggleSubtask(st.id, !st.isDone) },
                        ) {
                            Checkbox(checked = st.isDone, onCheckedChange = { onToggleSubtask(st.id, it) })
                            Text(
                                st.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = if (st.isDone) TextDecoration.LineThrough else TextDecoration.None
                                ),
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newSubtask,
                        onValueChange = { newSubtask = it },
                        placeholder = { Text("خطوة فرعية...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        if (newSubtask.isNotBlank()) {
                            onAddSubtask(newSubtask)
                            newSubtask = ""
                        }
                    }) { Icon(Icons.Rounded.AddCircle, contentDescription = "إضافة خطوة فرعية", tint = MetallicGold) }
                }
                // Action Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onPostpone, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تأجيل يوم")
                    }
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل المهمة")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المهمة", tint = WarningRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    titleHeading: String,
    existing: TaskEntity?,
    members: List<RoomMemberUi>,
    defaultAssigneeId: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, TaskDifficulty, TaskRecurrence, Boolean, String, Long?, String, String?, List<String>) -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "مذاكرة") }
    var difficulty by remember {
        mutableStateOf(existing?.let { runCatching { TaskDifficulty.valueOf(it.difficulty) }.getOrNull() } ?: TaskDifficulty.MEDIUM)
    }
    var recurrence by remember {
        mutableStateOf(existing?.let { runCatching { TaskRecurrence.valueOf(it.recurrence) }.getOrNull() } ?: TaskRecurrence.NONE)
    }
    var isShared by remember { mutableStateOf(existing?.isShared ?: false) }
    var assigneeId by remember { mutableStateOf(defaultAssigneeId) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var proofUri by remember { mutableStateOf(existing?.proofUri) }
    var deadlineDays by remember { mutableStateOf(1) }
    var subtasksRaw by remember { mutableStateOf("") }

    val proofPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) proofUri = uri.toString() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleHeading) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المهمة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("الوصف") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("التصنيف / المادة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("الصعوبة والنقاط المقترحة:", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskDifficulty.entries.forEach { d ->
                        FilterChip(
                            selected = difficulty == d,
                            onClick = { difficulty = d },
                            label = { Text("${d.arabicLabel} (${d.defaultPoints})") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (existing == null) {
                    Text("التكرار:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskRecurrence.entries.forEach { r ->
                            FilterChip(
                                selected = recurrence == r,
                                onClick = { recurrence = r },
                                label = { Text(r.arabicLabel) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isShared, onCheckedChange = { isShared = it })
                        Text("مهمة مشتركة لكل الغرفة", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!isShared && members.size > 1) {
                        Text("إسناد إلى:", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            members.forEach { m ->
                                FilterChip(
                                    selected = assigneeId == m.user.id,
                                    onClick = { assigneeId = m.user.id },
                                    label = { Text(m.user.displayName) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = subtasksRaw,
                        onValueChange = { subtasksRaw = it },
                        label = { Text("خطوات فرعية (مفصولة بفاصلة)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text("الموعد المستهدف:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "اليوم", 1 to "غداً", 3 to "+3 أيام", 7 to "أسبوع").forEach { (d, lbl) ->
                        FilterChip(
                            selected = deadlineDays == d,
                            onClick = { deadlineDays = d },
                            label = { Text(lbl) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات إضافية") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = {
                        proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (proofUri == null) "إرفاق صورة إثبات (اختياري)" else "تم إرفاق الصورة — تغيير")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val deadline = existing?.deadlineAt ?: (System.currentTimeMillis() + deadlineDays * 24L * 3600_000L)
                    val subs = subtasksRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(title, description, category, difficulty, recurrence, isShared, assigneeId, deadline, notes, proofUri, subs)
                },
                enabled = title.trim().length >= 2,
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_task_btn"),
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}
