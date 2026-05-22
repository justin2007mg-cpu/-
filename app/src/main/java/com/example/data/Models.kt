package com.example.data

import androidx.room.*

data class Action(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: String,               // e.g. "WIFI", "VIBRATE", "GEMINI", "IF", "WAIT", etc.
    val label: String,              // Human readable label
    val params: Map<String, String> = emptyMap(),  // Raw input fields (stored as key-value pairs)
    val outputVariable: String? = null // Magic Variable output name, if any
)

@Entity(tableName = "shortcuts")
data class Shortcut(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val color: Int,                 // Color ARGB or resource reference index
    val icon: String,                // Icon identifier
    val actions: List<Action> = emptyList(),
    val folder: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automations")
data class Automation(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val triggerType: String,        // e.g. "TIME", "BATTERY", "WIFI_CONNECT"
    val triggerParams: Map<String, String> = emptyMap(),
    val shortcutId: Int,            // Links to Shortcut id
    val isEnabled: Boolean = true,
    val askBeforeRunning: Boolean = false,
    val runInBackground: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_logs")
data class AutomationLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val shortcutName: String,
    val triggerType: String,
    val status: String,             // "SUCCESS", "FAILED", "TRIGGERED"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
