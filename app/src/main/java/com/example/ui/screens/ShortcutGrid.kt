package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Shortcut
import com.example.viewmodel.QuickFlowViewModel

// Map material names to icon definitions
@Composable
fun getIconVector(name: String): ImageVector {
    return when (name) {
        "wifi" -> Icons.Default.Wifi
        "bluetooth" -> Icons.Default.Bluetooth
        "volume_up" -> Icons.Default.VolumeUp
        "light_mode" -> Icons.Default.LightMode
        "battery_charging_full" -> Icons.Default.BatteryChargingFull
        "vibration" -> Icons.Default.Vibration
        "flashlight_on" -> Icons.Default.FlashlightOn
        "content_copy" -> Icons.Default.ContentCopy
        "notifications" -> Icons.Default.Notifications
        "find_replace" -> Icons.Default.FindReplace
        "text_fields" -> Icons.Default.TextFields
        "code" -> Icons.Default.Code
        "public" -> Icons.Default.Public
        "bolt" -> Icons.Default.Bolt
        "casino" -> Icons.Default.Casino
        "hourglass_bottom" -> Icons.Default.HourglassBottom
        "music_note" -> Icons.Default.MusicNote
        "message" -> Icons.Default.Message
        "call" -> Icons.Default.Call
        "home" -> Icons.Default.Home
        "build" -> Icons.Default.Build
        "settings" -> Icons.Default.Settings
        "star" -> Icons.Default.Star
        "favorite" -> Icons.Default.Favorite
        "edit" -> Icons.Default.Edit
        else -> Icons.Default.Terminal
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyShortcutsScreen(
    viewModel: QuickFlowViewModel,
    onNavigateToEditor: (Shortcut?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shortcuts by viewModel.filteredShortcuts.collectAsState()
    val folders by viewModel.availableFolders.collectAsState()
    val activeFolder by viewModel.selectedFolder.collectAsState()
    val runningId by viewModel.runningShortcutId.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importPayload by remember { mutableStateOf("") }
    var selectedShortcutForOptions by remember { mutableStateOf<Shortcut?>(null) }

    val matchedShortcuts = remember(shortcuts, searchQuery) {
        if (searchQuery.isBlank()) shortcuts else {
            shortcuts.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("我的捷徑") },
                actions = {
                    IconButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.testTag("import_qflow_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Import .qflow")
                    }
                    IconButton(onClick = { onNavigateToEditor(null) }) {
                        Icon(Icons.Default.Add, contentDescription = "New Shortcut")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToEditor(null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_shortcut_fab")
            ) {
                Icon(Icons.Default.Add, "New Shortcut")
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
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("搜尋捷徑...") },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("search_shortcuts_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            )

            // Folders Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeFolder == null,
                    onClick = { viewModel.selectFolder(null) },
                    label = { Text("全部") },
                    shape = RoundedCornerShape(20.dp)
                )

                folders.forEach { folder ->
                    FilterChip(
                        selected = activeFolder == folder,
                        onClick = { viewModel.selectFolder(folder) },
                        label = { Text(folder) },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            if (matchedShortcuts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.SmartButton,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isBlank()) "尚無捷徑，開始點擊右下角新增一個！" else "找不到相符的捷徑",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(matchedShortcuts) { shortcut ->
                        ShortcutCard(
                            shortcut = shortcut,
                            isRunning = runningId == shortcut.id,
                            onClick = { viewModel.runShortcut(shortcut) },
                            onLongClick = { selectedShortcutForOptions = shortcut },
                            onEdit = { onNavigateToEditor(shortcut) }
                        )
                    }
                }
            }
        }
    }

    // Modal Sheet Options
    selectedShortcutForOptions?.let { shortcut ->
        AlertDialog(
            onDismissRequest = { selectedShortcutForOptions = null },
            title = { Text(shortcut.name, fontWeight = FontWeight.Bold) },
            text = { Text("選擇捷徑的操作選項：") },
            confirmButton = {
                TextButton(onClick = {
                    onNavigateToEditor(shortcut)
                    selectedShortcutForOptions = null
                }) {
                    Text("編輯名稱與動作")
                }
            },
            dismissButton = {
                Column {
                    val clipboard = LocalClipboardManager.current
                    TextButton(onClick = {
                        val exported = viewModel.exportShortcutToQflow(shortcut)
                        clipboard.setText(AnnotatedString(exported))
                        Toast.makeText(context, "已複製 .qflow 代碼到剪貼簿", Toast.LENGTH_SHORT).show()
                        selectedShortcutForOptions = null
                    }) {
                        Text("匯出到剪貼簿 (.qflow)")
                    }
                    TextButton(
                        onClick = {
                            viewModel.deleteShortcut(shortcut)
                            selectedShortcutForOptions = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("刪除捷徑")
                    }
                }
            }
        )
    }

    // Import Dialog
    if (showImportDialog) {
        Dialog(onDismissRequest = { showImportDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("匯入 QuickFlow 捷徑", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = importPayload,
                        onValueChange = { importPayload = it },
                        placeholder = { Text("貼上 Base64 壓縮的 .qflow 代碼") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .testTag("import_qflow_input"),
                        maxLines = 5
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showImportDialog = false }) {
                            Text("取消")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            if (importPayload.isNotBlank()) {
                                val success = viewModel.importShortcutFromQflow(importPayload.trim())
                                if (success) {
                                    Toast.makeText(context, "成功匯入捷徑", Toast.LENGTH_SHORT).show()
                                    showImportDialog = false
                                } else {
                                    Toast.makeText(context, "格式錯誤，無法解析", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) {
                            Text("驗證並啟用")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortcutCard(
    shortcut: Shortcut,
    isRunning: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("shortcut_card_${shortcut.id}"),
        colors = CardDefaults.cardColors(
            containerColor = Color(shortcut.color)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Icon(
                    imageVector = getIconVector(shortcut.icon),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = shortcut.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!shortcut.folder.isNullOrEmpty()) {
                    Text(
                        text = "📁 ${shortcut.folder}",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
            }

            Box(
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Run",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
