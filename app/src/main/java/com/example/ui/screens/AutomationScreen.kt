package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.data.Automation
import com.example.data.AutomationLog
import com.example.viewmodel.QuickFlowViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationScreen(
    viewModel: QuickFlowViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val automations by viewModel.allAutomations.collectAsState()
    val logs by viewModel.recentLogs.collectAsState()
    val shortcuts by viewModel.allShortcuts.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: 自動化規則, 1: 執行日誌
    var showCreateDialog by remember { mutableStateOf(false) }

    // Create state configurations
    var selectedShortcutId by remember { mutableStateOf<Int?>(null) }
    var selectedTriggerType by remember { mutableStateOf("TIME") }
    var triggerVal by remember { mutableStateOf("") }

    val triggerTypes = listOf(
        "TIME" to "定時觸發",
        "BATTERY" to "電量變化觸發",
        "WIFI" to "連上指定 WiFi",
        "BLUETOOTH" to "進入/離開位置",
        "CHARGING" to "連接充電器"
    )

    LaunchedEffect(shortcuts) {
        if (selectedShortcutId == null && shortcuts.isNotEmpty()) {
            selectedShortcutId = shortcuts.first().id
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("個人自動化") },
                actions = {
                    if (activeTab == 0) {
                        IconButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.testTag("add_automation_button")
                        ) {
                            Icon(Icons.Default.Add, "New Automation")
                        }
                    } else {
                        IconButton(onClick = { viewModel.clearAllLogs() }) {
                            Icon(Icons.Default.DeleteSweep, "Clear Logs")
                        }
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // iOS Tab-style switcher
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }) {
                    Text("自動化規則", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                }
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }) {
                    Text("執行日誌", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (activeTab == 0) {
                // Automation Rules view list
                if (automations.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = "",
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("沒有設定任何自動化觸發指令", style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { showCreateDialog = true }) {
                                Text("建立我的第一個自動化")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(automations, key = { it.id }) { automation ->
                            val boundShortcutName = shortcuts.find { it.id == automation.shortcutId }?.name ?: "已刪除的捷徑"

                            Card(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("automation_card_${automation.id}"),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val triggerIcon = when (automation.triggerType) {
                                            "TIME" -> Icons.Default.Schedule
                                            "BATTERY" -> Icons.Default.BatteryChargingFull
                                            "WIFI" -> Icons.Default.Wifi
                                            else -> Icons.Default.ElectricBolt
                                        }
                                        Icon(triggerIcon, null, tint = MaterialTheme.colorScheme.primary)
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        val triggerTypeDisplayName = triggerTypes.find { it.first == automation.triggerType }?.second ?: "自訂觸發"
                                        Text(
                                            text = "$triggerTypeDisplayName: ${automation.triggerParams["value"] ?: "無參數"}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "執行捷徑：$boundShortcutName",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Switch(
                                        checked = automation.isEnabled,
                                        onCheckedChange = { viewModel.toggleAutomation(automation) },
                                        modifier = Modifier.testTag("automation_switch_${automation.id}")
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    IconButton(onClick = { viewModel.deleteAutomation(automation) }) {
                                        Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // History logs list
                if (logs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("目前沒有執行日誌", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(logs, key = { it.id }) { log ->
                            LogItem(log = log)
                        }
                    }
                }
            }
        }
    }

    // Modal Create dialog
    if (showCreateDialog) {
        Dialog(onDismissRequest = { showCreateDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "建立自動化觸發指令",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (shortcuts.isEmpty()) {
                        Text(
                            "請先至主頁撰寫並儲存至少一個捷徑，才能建立關聯的自動化規則！",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = { showCreateDialog = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("關閉")
                        }
                    } else {
                        // 1. Trigger Type SELECT
                        Text("1. 選擇觸發事件類型：", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        var triggerExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            val activeLabel = triggerTypes.find { it.first == selectedTriggerType }?.second ?: selectedTriggerType
                            OutlinedButton(
                                onClick = { triggerExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(activeLabel)
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(Icons.Default.ArrowDropDown, null)
                            }
                            DropdownMenu(expanded = triggerExpanded, onDismissRequest = { triggerExpanded = false }) {
                                triggerTypes.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item.second) },
                                        onClick = {
                                            selectedTriggerType = item.first
                                            triggerExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 2. Trigger Parameter input
                        val paramLabel = when (selectedTriggerType) {
                            "TIME" -> "設定定時 (例如： 08:30)"
                            "BATTERY" -> "設定電量閥值 % (例如： 20)"
                            "WIFI" -> "設定相符 WiFi SSID"
                            else -> "觸發參數內容 (選填)"
                        }
                        Text("2. 設定触發參數：", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        OutlinedTextField(
                            value = triggerVal,
                            onValueChange = { triggerVal = it },
                            placeholder = { Text(paramLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("automation_trigger_val_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // 3. Link to shortcut SELECT
                        Text("3. 選擇要執行的捷徑標的：", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        var shortcutExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            val pickedShortcut = shortcuts.find { it.id == selectedShortcutId }
                            val label = pickedShortcut?.name ?: "挑選捷徑"
                            OutlinedButton(
                                onClick = { shortcutExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(label)
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(Icons.Default.ArrowDropDown, null)
                            }
                            DropdownMenu(expanded = shortcutExpanded, onDismissRequest = { shortcutExpanded = false }) {
                                shortcuts.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item.name) },
                                        onClick = {
                                            selectedShortcutId = item.id
                                            shortcutExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showCreateDialog = false }) {
                                Text("取消")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = {
                                val sId = selectedShortcutId
                                if (sId != null && triggerVal.isNotBlank()) {
                                    viewModel.addAutomation(
                                        triggerType = selectedTriggerType,
                                        triggerParams = mapOf("value" to triggerVal),
                                        shortcutId = sId
                                    )
                                    Toast.makeText(context, "自動化規則新增成功", Toast.LENGTH_SHORT).show()
                                    showCreateDialog = false
                                    triggerVal = ""
                                } else {
                                    Toast.makeText(context, "請完整填寫觸發規格！", Toast.LENGTH_SHORT).show()
                                }
                            }, modifier = Modifier.testTag("confirm_create_automation")) {
                                Text("確認建立")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LogItem(log: AutomationLog) {
    val df = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val formattedTime = df.format(Date(log.timestamp))

    Card(
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (log.status == "SUCCESS") Color(0xFFE8F5E9) else Color(0xFFFFEBEE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (log.status == "SUCCESS") Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (log.status == "SUCCESS") Color(0xFF2E7D32) else Color(0xFFC62828),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.shortcutName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = log.message,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedTime,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Text(
                    text = log.triggerType,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
