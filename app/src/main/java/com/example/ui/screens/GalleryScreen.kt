package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Action
import com.example.data.Shortcut
import com.example.viewmodel.QuickFlowViewModel

data class GalleryTemplate(
    val id: String,
    val name: String,
    val description: String,
    val color: Int,
    val icon: String,
    val actions: List<Action>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    viewModel: QuickFlowViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val templates = listOf(
        GalleryTemplate(
            id = "ai_teller",
            name = "AI 創意大師",
            description = "呼叫智商高超的 Gemini 寫一段原創笑話，並透過 TextToSpeech 發音朗讀出來！",
            color = 0xFF673AB7.toInt(), // Deep Purple
            icon = "bolt",
            actions = listOf(
                Action(
                    type = "AI_GEMINI",
                    label = "詢問 Gemini AI",
                    params = mapOf("prompt" to "寫一個關於極簡自動化好處的簡短幽默笑話 (不超過100字)"),
                    outputVariable = "Joke"
                ),
                Action(
                    type = "MEDIA_TTS",
                    label = "朗讀內容 (TTS)",
                    params = mapOf("text" to "{Joke}", "pitch" to "1.1")
                )
            )
        ),
        GalleryTemplate(
            id = "sys_health",
            name = "裝置健康檢測",
            description = "循序評估電池、發出震動訊號並推播精緻通知提醒。",
            color = 0xFF4CD964.toInt(), // Green
            icon = "battery_charging_full",
            actions = listOf(
                Action(
                    type = "SYSTEM_BATTERY",
                    label = "電池用量檢測",
                    outputVariable = "BatteryPercent"
                ),
                Action(
                    type = "DEVICE_VIBRATE",
                    label = "硬體馬達震動",
                    params = mapOf("duration" to "400")
                ),
                Action(
                    type = "NOTIFICATION_SHOW",
                    label = "發送系統推播",
                    params = mapOf("title" to "檢測完畢", "body" to "診斷結束。目前剩餘電量計有 {BatteryPercent}%！")
                )
            )
        ),
        GalleryTemplate(
            id = "web_ping",
            name = "隨機格言看板",
            description = "連上 GitHub 遠端網路 endpoint，撈取文雅心靈禪宗格言。",
            color = 0xFF5856D6.toInt(), // Indigo
            icon = "public",
            actions = listOf(
                Action(
                    type = "NETWORK_HTTP",
                    label = "HTTP 請求 (zen)",
                    params = mapOf("url" to "https://api.github.com/zen", "method" to "GET"),
                    outputVariable = "ZenQuote"
                ),
                Action(
                    type = "NOTIFICATION_SHOW",
                    label = "顯示推播提示",
                    params = mapOf("title" to "每日禪思", "body" to "{ZenQuote}")
                )
            )
        ),
        GalleryTemplate(
            id = "flash_timer",
            name = "晚安安全提示",
            description = "閃爍後相機手電筒，倒數 5 秒後震動提醒。",
            color = 0xFFFF9500.toInt(), // Orange
            icon = "flashlight_on",
            actions = listOf(
                Action(
                    type = "DEVICE_FLASHLIGHT",
                    label = "點亮手電筒",
                    params = mapOf("state" to "On")
                ),
                Action(
                    type = "OTHERS_TIMER",
                    label = "等待倒數",
                    params = mapOf("duration" to "3")
                ),
                Action(
                    type = "DEVICE_FLASHLIGHT",
                    label = "熄滅手電筒",
                    params = mapOf("state" to "Off")
                ),
                Action(
                    type = "DEVICE_VIBRATE",
                    label = "最終確認震動",
                    params = mapOf("duration" to "600")
                )
            )
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("探索推薦庫") }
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
            Text(
                text = "捷徑推薦精選",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "為您推薦的高頻生活與 AI 自動化捷徑範本，一鍵匯入立即玩轉！",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(templates, key = { it.id }) { temp ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gallery_item_${temp.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(temp.color)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconVector(temp.icon),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = temp.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "包含 ${temp.actions.size} 個動作",
                                        fontSize = 11.sp,
                                        color = Color(temp.color),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = temp.description,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 17.sp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    viewModel.initEditor(null)
                                    viewModel.updateEditorName(temp.name)
                                    viewModel.updateEditorColor(temp.color)
                                    viewModel.updateEditorIcon(temp.icon)
                                    viewModel.updateEditorFolder("推薦模版")
                                    temp.actions.forEach { act ->
                                        // Load manual payload
                                        viewModel.addActionToEditor(act.type)
                                    }
                                    viewModel.saveShortcut {
                                        Toast.makeText(context, "成功匯入 [${temp.name}]！", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(temp.color)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_gallery_btn_${temp.id}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("一鍵取得捷徑範本", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
