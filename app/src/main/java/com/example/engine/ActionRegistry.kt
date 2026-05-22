package com.example.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.*
import kotlin.coroutines.resume

object ActionRegistry {
    private val actionsMap = mutableMapOf<String, ActionDef>()

    val allActions: List<ActionDef>
        get() = actionsMap.values.toList()

    init {
        registerAllActions()
    }

    private fun register(action: ActionDef) {
        actionsMap[action.type] = action
    }

    fun getAction(type: String): ActionDef? {
        return actionsMap[type]
    }

    private fun registerAllActions() {
        // --- CATEGORY: SYSTEM CONTROLS ---

        register(object : ActionDef(
            type = "SYSTEM_WIFI",
            name = "WiFi Settings",
            description = "Toggle WiFi (or open settings on modern Android)",
            category = ActionCategory.SYSTEM,
            iconName = "wifi",
            params = listOf(
                ParameterDef("state", "Desired State", ParamType.SELECT, "Toggle", listOf("On", "Off", "Toggle"))
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val state = inputParams["state"] ?: "Toggle"
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                if (wifiManager != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    try {
                        @Suppress("DEPRECATION")
                        val current = wifiManager.isWifiEnabled
                        val target = when (state) {
                            "On" -> true
                            "Off" -> false
                            else -> !current
                        }
                        @Suppress("DEPRECATION")
                        wifiManager.isWifiEnabled = target
                        return ActionResult(isSuccess = true, output = target, logMessage = "WiFi state set to $target")
                    } catch (e: Exception) {
                        Log.e("ActionRegistry", "WiFi setting failed", e)
                    }
                }
                // Fallback for modern Android
                try {
                    val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    return ActionResult(isSuccess = true, logMessage = "Opened WiFi settings panel")
                } catch (e: Exception) {
                    return ActionResult(isSuccess = false, errorMessage = "Could not open WiFi settings: ${e.message}")
                }
            }
        })

        register(object : ActionDef(
            type = "SYSTEM_BLUETOOTH",
            name = "Bluetooth Settings",
            description = "Open device Bluetooth configuration center",
            category = ActionCategory.SYSTEM,
            iconName = "bluetooth",
            params = emptyList()
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                return try {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    ActionResult(isSuccess = true, logMessage = "Opened Bluetooth menu")
                } catch (e: Exception) {
                    ActionResult(isSuccess = false, errorMessage = "Failed to open Bluetooth menu: ${e.message}")
                }
            }
        })

        register(object : ActionDef(
            type = "SYSTEM_VOLUME",
            name = "Adjust Volume",
            description = "Change system media playback volume directly",
            category = ActionCategory.SYSTEM,
            iconName = "volume_up",
            params = listOf(
                ParameterDef("level", "Volume Level (0-15)", ParamType.NUMBER, "7")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    ?: return ActionResult(isSuccess = false, errorMessage = "AudioManager not available")
                val limit = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = ((inputParams["level"]?.toIntOrNull() ?: 7)).coerceIn(0, limit)
                return try {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
                    ActionResult(isSuccess = true, output = target, logMessage = "Volume adjusted to $target / $limit")
                } catch (e: Exception) {
                    ActionResult(isSuccess = false, errorMessage = "Failed to set volume: " + e.message)
                }
            }
        })

        register(object : ActionDef(
            type = "SYSTEM_BRIGHTNESS",
            name = "Screen Brightness",
            description = "Adjust device backlight value (requires system writes authorization)",
            category = ActionCategory.SYSTEM,
            iconName = "light_mode",
            params = listOf(
                ParameterDef("level", "Backlight (0-255)", ParamType.NUMBER, "128")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val targetVal = (inputParams["level"]?.toIntOrNull() ?: 128).coerceIn(0, 255)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(context)) {
                    // Log permission shortfall and guide setting
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, "QuickFlow: Brightness needs Write Settings Permission!", Toast.LENGTH_LONG).show()
                    }
                    try {
                        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                        return ActionResult(isSuccess = true, logMessage = "Prompted user for system write authorization")
                    } catch (e: Exception) {
                        return ActionResult(isSuccess = false, errorMessage = "Could not launch permission drawer")
                    }
                }
                return try {
                    Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, targetVal)
                    ActionResult(isSuccess = true, output = targetVal, logMessage = "Backlight intensity aligned to $targetVal")
                } catch (e: Exception) {
                    ActionResult(isSuccess = false, errorMessage = "Backlight adjust error: " + e.message)
                }
            }
        })

        register(object : ActionDef(
            type = "SYSTEM_BATTERY",
            name = "Check Battery Level",
            description = "Exposes current charging statistics to action flow",
            category = ActionCategory.SYSTEM,
            iconName = "battery_charging_full",
            hasOutput = true,
            outputName = "BatteryLevel"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val batteryStatus = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 50
                return ActionResult(isSuccess = true, output = pct, logMessage = "Evaluated battery proportion at $pct%")
            }
        })

        // --- CATEGORY: DEVICE FEATURES ---

        register(object : ActionDef(
            type = "DEVICE_VIBRATE",
            name = "Vibrate Device",
            description = "Trigger a physical haptic pulse",
            category = ActionCategory.DEVICE,
            iconName = "vibration",
            params = listOf(
                ParameterDef("duration", "Duration (ms)", ParamType.NUMBER, "300")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val ms = inputParams["duration"]?.toLongOrNull() ?: 300L
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                return if (vibrator != null && vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(ms)
                    }
                    ActionResult(isSuccess = true, output = ms, logMessage = "Emitted physical vibration for $ms ms")
                } else {
                    ActionResult(isSuccess = false, errorMessage = "Hardware motor not found")
                }
            }
        })

        register(object : ActionDef(
            type = "DEVICE_FLASHLIGHT",
            name = "Toggle Flashlight",
            description = "Directly switch on/off the back camera flash",
            category = ActionCategory.DEVICE,
            iconName = "flashlight_on",
            params = listOf(
                ParameterDef("state", "Light State", ParamType.SELECT, "On", listOf("On", "Off"))
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val command = inputParams["state"] ?: "On"
                val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
                return try {
                    val id = cameraManager?.cameraIdList?.firstOrNull()
                    if (id != null) {
                        val state = command == "On"
                        cameraManager.setTorchMode(id, state)
                        ActionResult(isSuccess = true, output = state, logMessage = "Flashlight status updated to $command")
                    } else {
                        ActionResult(isSuccess = false, errorMessage = "Camera hardware unavailable")
                    }
                } catch (e: Exception) {
                    ActionResult(isSuccess = false, errorMessage = "Hardware call error: ${e.message}")
                }
            }
        })

        register(object : ActionDef(
            type = "DEVICE_CLIPBOARD_COPY",
            name = "Copy to Clipboard",
            description = "Write input text directly into Android clipboard cache",
            category = ActionCategory.DEVICE,
            iconName = "content_copy",
            params = listOf(
                ParameterDef("text", "Text to Copy", ParamType.TEXT_AREA, "Sample Flow Text")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val payload = inputParams["text"] ?: lastOutput?.toString() ?: ""
                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                return if (manager != null) {
                    val clip = ClipData.newPlainText("QuickFlow output", payload)
                    manager.setPrimaryClip(clip)
                    ActionResult(isSuccess = true, output = payload, logMessage = "Copied payload safely into system clipboard")
                } else {
                    ActionResult(isSuccess = false, errorMessage = "Clipboard not initialized")
                }
            }
        })

        // --- CATEGORY: MEDIA & AUDIO ---

        register(object : ActionDef(
            type = "MEDIA_TTS",
            name = "Speak Text (TTS)",
            description = "Synthesize typed phrases using voice engines",
            category = ActionCategory.MEDIA,
            iconName = "volume_up",
            params = listOf(
                ParameterDef("text", "Spoken Message", ParamType.TEXT_AREA, "Greeting from Quick Flow!"),
                ParameterDef("pitch", "Voice Pitch (0.5 - 2.0)", ParamType.NUMBER, "1.0")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val words = inputParams["text"] ?: lastOutput?.toString() ?: "No text supplied"
                val p = inputParams["pitch"]?.toFloatOrNull() ?: 1.0f

                return suspendCancellableCoroutine { cont ->
                    var ttsObj: TextToSpeech? = null
                    ttsObj = TextToSpeech(context) { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            ttsObj?.let { tts ->
                                tts.language = Locale.getDefault()
                                tts.setPitch(p)
                                val paramId = "qf_tts_${System.currentTimeMillis()}"
                                tts.speak(words, TextToSpeech.QUEUE_FLUSH, null, paramId)
                                cont.resume(ActionResult(isSuccess = true, output = words, logMessage = "Voice synthesis succeeded: \"$words\""))
                            }
                        } else {
                            cont.resume(ActionResult(isSuccess = false, errorMessage = "Speech engine failure"))
                        }
                    }
                }
            }
        })

        // --- CATEGORY: NOTIFICATIONS ---

        register(object : ActionDef(
            type = "NOTIFICATION_SHOW",
            name = "Alert Notification",
            description = "Display a modern native notification banner",
            category = ActionCategory.NOTIFICATION,
            iconName = "notifications",
            params = listOf(
                ParameterDef("title", "Caption Title", ParamType.TEXT, "QuickFlow Alert"),
                ParameterDef("body", "Body Content", ParamType.TEXT_AREA, "Your automated workflow completed successfully.")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val header = inputParams["title"] ?: "QuickFlow Notification"
                val body = inputParams["body"] ?: lastOutput?.toString() ?: "Empty trigger content"

                val mgr = NotificationManagerCompat.from(context)
                val chanId = "quickflow_exec_alerts"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannelCompat.Builder(chanId, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                        .setName("QuickFlow Workflow Alerts")
                        .setDescription("Alerts originating from shortcut playbacks")
                        .build()
                    mgr.createNotificationChannel(channel)
                }

                val notification = NotificationCompat.Builder(context, chanId)
                    .setContentTitle(header)
                    .setContentText(body)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .build()

                return renderNotificationSafely(mgr, 1001, notification, body)
            }
        })

        // --- CATEGORY: TEXT OPERATIONS ---

        register(object : ActionDef(
            type = "TEXT_REPLACE",
            name = "Replace Text",
            description = "Substitute target text patterns in a message",
            category = ActionCategory.TEXT,
            iconName = "find_replace",
            params = listOf(
                ParameterDef("source", "Source Material", ParamType.TEXT_AREA, ""),
                ParameterDef("pattern", "Find Term", ParamType.TEXT, ""),
                ParameterDef("replacement", "Replace With", ParamType.TEXT, "")
            ),
            hasOutput = true,
            outputName = "ReplacedText"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val rawMaterial = inputParams["source"]?.ifEmpty { null } ?: lastOutput?.toString() ?: ""
                val find = inputParams["pattern"] ?: ""
                val replace = inputParams["replacement"] ?: ""
                val out = rawMaterial.replace(find, replace)
                return ActionResult(isSuccess = true, output = out, logMessage = "Replaced '$find' with '$replace'")
            }
        })

        register(object : ActionDef(
            type = "TEXT_TRANSFORM",
            name = "Convert Case",
            description = "Force UPPER or lower casing of letters",
            category = ActionCategory.TEXT,
            iconName = "text_fields",
            params = listOf(
                ParameterDef("source", "Source String", ParamType.TEXT_AREA, ""),
                ParameterDef("mode", "Casing Scheme", ParamType.SELECT, "UPPERCASE", listOf("UPPERCASE", "lowercase"))
            ),
            hasOutput = true,
            outputName = "TransformedText"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val body = inputParams["source"]?.ifEmpty { null } ?: lastOutput?.toString() ?: ""
                val op = inputParams["mode"] ?: "UPPERCASE"
                val res = if (op == "UPPERCASE") body.uppercase() else body.lowercase()
                return ActionResult(isSuccess = true, output = res, logMessage = "Case converted using mode $op")
            }
        })

        register(object : ActionDef(
            type = "TEXT_BASE64",
            name = "Base64 Coding",
            description = "Encode or Decode text to match secure protocols",
            category = ActionCategory.TEXT,
            iconName = "code",
            params = listOf(
                ParameterDef("source", "Payload", ParamType.TEXT_AREA, ""),
                ParameterDef("mode", "Operation", ParamType.SELECT, "Encode", listOf("Encode", "Decode"))
            ),
            hasOutput = true,
            outputName = "Base64Output"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val input = inputParams["source"]?.ifEmpty { null } ?: lastOutput?.toString() ?: ""
                val op = inputParams["mode"] ?: "Encode"
                return try {
                    if (op == "Encode") {
                        val enc = Base64.encodeToString(input.toByteArray(), Base64.NO_WRAP)
                        ActionResult(isSuccess = true, output = enc, logMessage = "Base64 encoding completed")
                    } else {
                        val dec = String(Base64.decode(input, Base64.NO_WRAP))
                        ActionResult(isSuccess = true, output = dec, logMessage = "Base64 decoding completed")
                    }
                } catch (e: Exception) {
                    ActionResult(isSuccess = false, errorMessage = "Base64 transformation failed: ${e.message}")
                }
            }
        })

        // --- CATEGORY: WEB & NETWORK ---

        register(object : ActionDef(
            type = "NETWORK_HTTP",
            name = "HTTP API Client",
            description = "Fetch data or invoke third party endpoints using GET/POST requests",
            category = ActionCategory.NETWORK,
            iconName = "public",
            params = listOf(
                ParameterDef("url", "Endpoint URL", ParamType.TEXT, "https://api.github.com/zen"),
                ParameterDef("method", "Request Method", ParamType.SELECT, "GET", listOf("GET", "POST")),
                ParameterDef("body", "POST JSON/Body", ParamType.TEXT_AREA, "{}")
            ),
            hasOutput = true,
            outputName = "HttpResponse"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val rawUrl = inputParams["url"] ?: "https://api.github.com/zen"
                val actionMethod = inputParams["method"] ?: "GET"
                val requestBodyPayload = inputParams["body"] ?: "{}"

                val client = OkHttpClient.Builder()
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val requestBuilder = Request.Builder().url(rawUrl)
                if (actionMethod == "POST") {
                    val media = "application/json; charset=utf-8".toMediaTypeOrNull()
                    requestBuilder.post(requestBodyPayload.toRequestBody(media))
                } else {
                    requestBuilder.get()
                }

                // Add simple User-Agent header for API compatibility
                requestBuilder.header("User-Agent", "QuickFlow-Android-Automation")

                return suspendCancellableCoroutine<ActionResult> { continuation ->
                    client.newCall(requestBuilder.build()).enqueue(object : Callback {
                        override fun onFailure(call: Call, e: java.io.IOException) {
                            continuation.resume(ActionResult(isSuccess = false, errorMessage = "HTTP connection failed: ${e.message}"))
                        }

                        override fun onResponse(call: Call, response: Response) {
                            response.use { resp ->
                                if (resp.isSuccessful) {
                                    val stringResult = resp.body?.string() ?: ""
                                    continuation.resume(ActionResult(isSuccess = true, output = stringResult, logMessage = "HTTP Call successfully executed"))
                                } else {
                                    continuation.resume(ActionResult(isSuccess = false, errorMessage = "Server responded with status code ${resp.code}"))
                                }
                            }
                        }
                    })
                }
            }
        })

        // --- CATEGORY: AI & GEMINI ---

        register(object : ActionDef(
            type = "AI_GEMINI",
            name = "Ask Gemini AI",
            description = "Send a prompt request to the Google Gemini AI generative text engine",
            category = ActionCategory.AI,
            iconName = "bolt",
            params = listOf(
                ParameterDef("prompt", "Prompt Message", ParamType.TEXT_AREA, "Write a funny 2-sentence poem about automation.")
            ),
            hasOutput = true,
            outputName = "AiResponse"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val promptText = inputParams["prompt"]?.ifEmpty { null } ?: lastOutput?.toString() ?: "Explain shortcuts briefly."
                val devKey = BuildConfig.GEMINI_API_KEY
                if (devKey.isBlank() || devKey == "MY_GEMINI_API_KEY") {
                    return ActionResult(isSuccess = false, errorMessage = "Gemini Key missing! Ensure GEMINI_API_KEY is configured in AI Studio Secrets.")
                }

                val client = OkHttpClient.Builder()
                    .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val model = "gemini-3.5-flash"
                val restUrl = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$devKey"

                val jsonPayload = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", promptText)
                                })
                            })
                        })
                    })
                }

                val body = jsonPayload.toString().toRequestBody("application/json".toMediaTypeOrNull())
                val request = Request.Builder().url(restUrl).post(body).build()

                return suspendCancellableCoroutine<ActionResult> { continuation ->
                    client.newCall(request).enqueue(object : Callback {
                        override fun onFailure(call: Call, e: java.io.IOException) {
                            continuation.resume(ActionResult(isSuccess = false, errorMessage = "Gemini REST execution failed: ${e.message}"))
                        }

                        override fun onResponse(call: Call, response: Response) {
                            response.use { resp ->
                                if (resp.isSuccessful) {
                                    try {
                                        val respStr = resp.body?.string() ?: ""
                                        val candidates = JSONObject(respStr).getJSONArray("candidates")
                                        val content = candidates.getJSONObject(0).getJSONObject("content")
                                        val generatedText = content.getJSONArray("parts").getJSONObject(0).getString("text")
                                        continuation.resume(ActionResult(isSuccess = true, output = generatedText, logMessage = "Gemini synthesized generative output successfully"))
                                    } catch (e: Exception) {
                                        continuation.resume(ActionResult(isSuccess = false, errorMessage = "Failed to parse Gemini response: ${e.message}"))
                                    }
                                } else {
                                    continuation.resume(ActionResult(isSuccess = false, errorMessage = "Gemini service declined. Code: ${resp.code}"))
                                }
                            }
                        }
                    })
                }
            }
        })

        // --- CATEGORY: UTILITY & MORE ---

        register(object : ActionDef(
            type = "OTHERS_RANDOM",
            name = "Random Number Generator",
            description = "Generates a pseudo-random value in custom boundary limits",
            category = ActionCategory.OTHERS,
            iconName = "casino",
            params = listOf(
                ParameterDef("min", "Minimum boundary", ParamType.NUMBER, "1"),
                ParameterDef("max", "Maximum boundary", ParamType.NUMBER, "100")
            ),
            hasOutput = true,
            outputName = "RandomValue"
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val minVal = inputParams["min"]?.toIntOrNull() ?: 1
                val maxVal = inputParams["max"]?.toIntOrNull() ?: 100
                if (minVal >= maxVal) {
                    return ActionResult(isSuccess = true, output = minVal, logMessage = "Bounds invalid. Used min: $minVal")
                }
                val resultVal = (minVal..maxVal).random()
                return ActionResult(isSuccess = true, output = resultVal, logMessage = "Generated range value: $resultVal")
            }
        })

        register(object : ActionDef(
            type = "OTHERS_TIMER",
            name = "Wait Delay (Wait)",
            description = "Sleep/pause execution for standard duration",
            category = ActionCategory.OTHERS,
            iconName = "hourglass_bottom",
            params = listOf(
                ParameterDef("duration", "Duration (seconds)", ParamType.NUMBER, "1")
            )
        ) {
            override suspend fun run(context: Context, inputParams: Map<String, String>, variables: Map<String, Any>, lastOutput: Any?): ActionResult {
                val sec = inputParams["duration"]?.toLongOrNull() ?: 1L
                val ms = (sec * 1000).coerceAtLeast(100L)
                return try {
                    kotlinx.coroutines.delay(ms)
                    ActionResult(isSuccess = true, logMessage = "Delayed flow for $sec second(s)")
                } catch (e: Exception) {
                    ActionResult(isSuccess = false, errorMessage = "Delay interrupted: ${e.message}")
                }
            }
        })
    }

    private fun renderNotificationSafely(mgr: NotificationManagerCompat, id: Int, item: android.app.Notification, description: String): ActionResult {
        return try {
            mgr.notify(id, item)
            ActionResult(isSuccess = true, output = description, logMessage = "Visual notification posted: $description")
        } catch (e: SecurityException) {
            ActionResult(isSuccess = true, output = description, logMessage = "Mock notification posted (No permission granted): $description")
        }
    }
}
