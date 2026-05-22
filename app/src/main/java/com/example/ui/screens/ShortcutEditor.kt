package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Action
import com.example.data.Shortcut
import com.example.engine.*
import com.example.viewmodel.QuickFlowViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutEditorScreen(
    viewModel: QuickFlowViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val editorName by viewModel.editorName.collectAsState()
    val editorColor by viewModel.editorColor.collectAsState()
    val editorIcon by viewModel.editorIcon.collectAsState()
    val editorFolder by viewModel.editorFolder.collectAsState()
    val editorActions by viewModel.editorActions.collectAsState()
    val runnerState by viewModel.runnerState.collectAsState()

    var showActionPicker by remember { mutableStateOf(false) }
    var showColorIconPicker by remember { mutableStateOf(false) }
    var showExecutionLog by remember { mutableStateOf(false) }

    val presetColors = listOf(
        0xFF007AFF.toInt(), // Blue
        0xFFFF2D55.toInt(), // Pink
        0xFFFF9500.toInt(), // Orange
        0xFF4CD964.toInt(), // Green
        0xFF5AC8FA.toInt(), // Teal/Cyan
        0xFF5856D6.toInt(), // Indigo
        0xFFE040FB.toInt(), // Purple
        0xFFFFE082.toInt(), // Soft Yellow
        0xFFF44336.toInt(), // Red
        0xFF37474F.toInt()  // Charcoal/Slate
    )

    val presetIcons = listOf(
        "wifi", "bluetooth", "volume_up", "light_mode", "battery_charging_full",
        "vibration", "flashlight_on", "content_copy", "notifications", "find_replace",
        "text_fields", "code", "public", "bolt", "casino", "hourglass_bottom"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editorName.isBlank()) "編輯新捷徑" else editorName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Running playback button
                    IconButton(onClick = {
                        val tmpShortcut = Shortcut(
                            name = editorName,
                            color = editorColor,
                            icon = editorIcon,
                            actions = editorActions,
                            folder = editorFolder
                        )
                        viewModel.runShortcut(tmpShortcut, "SIMULATOR")
                        showExecutionLog = true
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run Test", tint = Color(0xFF4CD964))
                    }

                    IconButton(onClick = {
                        viewModel.saveShortcut {
                            Toast.makeText(context, "捷徑儲存成功", Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    }, modifier = Modifier.testTag("save_shortcut_button")) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showActionPicker = true },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.testTag("add_action_fab")
            ) {
                Icon(Icons.Default.Add, "Add Action step")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // General Info Header Configs (Name, Icon, Folder, Color)
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Row with clickable color/icon badge and Title TextField
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(editorColor))
                                .clickable { showColorIconPicker = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = getIconVector(editorIcon),
                                contentDescription = "Change Style",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = editorName,
                                onValueChange = { viewModel.updateEditorName(it) },
                                label = { Text("捷徑名稱") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_shortcut_name"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Folder configuration
                    var folderText by remember(editorFolder) { mutableStateOf(editorFolder ?: "") }
                    OutlinedTextField(
                        value = folderText,
                        onValueChange = {
                            folderText = it
                            viewModel.updateEditorFolder(it.ifBlank { null })
                        },
                        label = { Text("資料夾分類（選填）") },
                        leadingIcon = { Icon(Icons.Default.FolderOpen, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_shortcut_folder")
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "提示：資料夾在主頁可作為分頁過濾您的快捷指令。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            // Steps section headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "工作流動作 (${editorActions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (editorActions.isNotEmpty()) {
                    Text(
                        text = "點按 ⇅ 排序 / ✕ 刪除",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (editorActions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.AltRoute,
                            contentDescription = "Empty Workflow",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "此捷徑尚無任何指令步驟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(onClick = { showActionPicker = true }) {
                            Text("新增第一個動作")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    itemsIndexed(editorActions, key = { _, action -> action.id }) { index, action ->
                        ActionCard(
                            action = action,
                            index = index,
                            totalCount = editorActions.size,
                            onMoveUp = { viewModel.moveStepUp(index) },
                            onMoveDown = { viewModel.moveStepDown(index) },
                            onDelete = { viewModel.removeActionFromEditor(action.id) },
                            onParamChanged = { key, valStr -> viewModel.updateActionParam(action.id, key, valStr) },
                            onOutputVarChanged = { viewModel.updateActionOutputVar(action.id, it) }
                        )
                    }
                }
            }
        }
    }

    // Dynamic Action Selector Bottom Sheet
    if (showActionPicker) {
        ActionPickerSheet(
            onDismiss = { showActionPicker = false },
            onActionSelected = { type ->
                viewModel.addActionToEditor(type)
                showActionPicker = false
            }
        )
    }

    // Color & Icon Customizer Dialog
    if (showColorIconPicker) {
        Dialog(onDismissRequest = { showColorIconPicker = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "捷徑風格樣式設計",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("選擇背景顏色", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetColors.take(5).forEach { colorInt ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorInt))
                                    .clickable { viewModel.updateEditorColor(colorInt) }
                                    .align(Alignment.CenterVertically)
                            ) {
                                if (editorColor == colorInt) {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.align(Alignment.Center))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetColors.drop(5).forEach { colorInt ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorInt))
                                    .clickable { viewModel.updateEditorColor(colorInt) }
                                    .align(Alignment.CenterVertically)
                            ) {
                                if (editorColor == colorInt) {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.align(Alignment.Center))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("選擇捷徑圖示", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Simple wrapped icons representation
                    val rows = presetIcons.chunked(4)
                    rows.forEach { iconRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            iconRow.forEach { iconName ->
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (editorIcon == iconName) Color(editorColor).copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable { viewModel.updateEditorIcon(iconName) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconVector(iconName),
                                        contentDescription = null,
                                        tint = if (editorIcon == iconName) Color(editorColor) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { showColorIconPicker = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("完成並確認")
                    }
                }
            }
        }
    }

    // Simulation Playing Monitor Modal Drawer / Overlay
    if (showExecutionLog) {
        Dialog(onDismissRequest = { showExecutionLog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "模擬執行除錯主機",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Action Runner Logging
                    when (val state = runnerState) {
                        is FlowExecutionState.Idle -> {
                            Text("尚未啟動。")
                        }
                        is FlowExecutionState.Running -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LinearProgressIndicator(
                                    progress = { state.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("正在執行動作步驟...", fontSize = 14.sp)
                            }
                        }
                        is FlowExecutionState.Success -> {
                            Column {
                                LogOutputBox(logs = state.logs)
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))) {
                                    Text(
                                        text = "✔ 回傳結果：\n${state.finalOutput?.toString() ?: "沒返回數據"}",
                                        color = Color(0xFF2E7D32),
                                        modifier = Modifier.padding(12.dp),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                        is FlowExecutionState.Error -> {
                            Column {
                                LogOutputBox(logs = state.logs)
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))) {
                                    Text(
                                        text = "✕ 在 [${state.actionName}] 執行出錯：\n" + state.message,
                                        color = Color(0xFFC62828),
                                        modifier = Modifier.padding(12.dp),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { showExecutionLog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("關閉模擬器")
                    }
                }
            }
        }
    }
}

@Composable
fun LogOutputBox(logs: List<String>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            logs.forEach { logLine ->
                Text(
                    text = logLine,
                    color = if (logLine.contains("[Error]") || logLine.contains("[Exception]")) Color.Red else Color.Green,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionCard(
    action: Action,
    index: Int,
    totalCount: Int,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onParamChanged: (String, String) -> Unit,
    onOutputVarChanged: (String) -> Unit
) {
    val def = ActionRegistry.getAction(action.type) ?: return

    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_card_${action.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Action step title row with controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(def.category.color)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getIconVector(def.iconName),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "步驟 ${index + 1}: ${action.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = def.category.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }

                // Move / Delete Operations Row
                IconButton(onClick = onMoveUp, enabled = index > 0, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.ArrowUpward, "Move Up", modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(onClick = onMoveDown, enabled = index < totalCount - 1, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.ArrowDownward, "Move Down", modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, "Delete Step", tint = Color.Red, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Params edit dynamic form list
            def.params.forEach { pDef ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    val currentVal = action.params[pDef.key] ?: pDef.defaultValue

                    Text(
                        text = pDef.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    when (pDef.type) {
                        ParamType.TEXT, ParamType.NUMBER -> {
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = { onParamChanged(pDef.key, it) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("action_param_${action.id}_${pDef.key}"),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        ParamType.TEXT_AREA -> {
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = { onParamChanged(pDef.key, it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .testTag("action_param_${action.id}_${pDef.key}"),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        ParamType.BOOLEAN -> {
                            val checked = currentVal.toBoolean()
                            Switch(
                                checked = checked,
                                onCheckedChange = { onParamChanged(pDef.key, it.toString()) }
                            )
                        }
                        ParamType.SELECT -> {
                            var expanded by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { expanded = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(currentVal)
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ArrowDropDown, null)
                                }
                                DropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    pDef.options.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt) },
                                            onClick = {
                                                onParamChanged(pDef.key, opt)
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Magic Variable Output customizer naming (if action returns output)
            if (def.hasOutput) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Attachment, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("輸出變數名稱：", fontSize = 12.sp)
                    var customVar by remember(action.outputVariable) { mutableStateOf(action.outputVariable ?: def.outputName) }
                    OutlinedTextField(
                        value = customVar,
                        onValueChange = {
                            customVar = it
                            onOutputVarChanged(it)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .width(140.dp)
                            .height(44.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPickerSheet(
    onDismiss: () -> Unit,
    onActionSelected: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "選擇動作指令",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                var activeCategory by remember { mutableStateOf<ActionCategory?>(null) }

                if (activeCategory == null) {
                    // Category List Grid Selection
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                    ) {
                        items(ActionCategory.values().toList().size) { index ->
                            val cat = ActionCategory.values()[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeCategory = cat }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(cat.color)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val rowIcon = when (cat) {
                                        ActionCategory.SYSTEM -> Icons.Default.Wifi
                                        ActionCategory.APPS -> Icons.Default.OpenInNew
                                        ActionCategory.MEDIA -> Icons.Default.MusicNote
                                        ActionCategory.NOTIFICATION -> Icons.Default.Notifications
                                        ActionCategory.NETWORK -> Icons.Default.Public
                                        ActionCategory.DEVICE -> Icons.Default.Vibration
                                        ActionCategory.TEXT -> Icons.Default.Code
                                        ActionCategory.FILES -> Icons.Default.FolderOpen
                                        ActionCategory.AI -> Icons.Default.Bolt
                                        ActionCategory.OTHERS -> Icons.Default.Terminal
                                    }
                                    Icon(rowIcon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(cat.displayName, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(Icons.Default.ChevronRight, null)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                } else {
                    // Category Action items selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeCategory = null }) {
                            Icon(Icons.Default.ArrowBack, "Back")
                        }
                        Text(
                            text = activeCategory!!.displayName,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val actionsToDisplay = ActionRegistry.allActions.filter { it.category == activeCategory }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(actionsToDisplay.size) { index ->
                            val actionDef = actionsToDisplay[index]
                            Card(
                                onClick = { onActionSelected(actionDef.type) },
                                modifier = Modifier.fillMaxWidth().testTag("pick_action_${actionDef.type}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = getIconVector(actionDef.iconName),
                                        contentDescription = null,
                                        tint = Color(activeCategory!!.color)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(actionDef.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(actionDef.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("關閉") }
                }
            }
        }
    }
}
