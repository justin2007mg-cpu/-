package com.example.engine

import android.content.Context

enum class ActionCategory(val displayName: String, val color: Int) {
    SYSTEM("System Controls", 0xFF007AFF.toInt()),     // Blue
    APPS("Applications", 0xFFE040FB.toInt()),           // Purple
    MEDIA("Media & Audio", 0xFFFF2D55.toInt()),         // Pink
    NOTIFICATION("Notifications", 0xFFFF9500.toInt()), // Orange
    NETWORK("Web & Network", 0xFF5856D6.toInt()),       // Purple Blue
    DEVICE("Device Features", 0xFF4CD964.toInt()),      // Green
    TEXT("Text & Regex", 0xFF5AC8FA.toInt()),           // Teal
    FILES("Files & Storage", 0xFF8E8E93.toInt()),       // Gray
    AI("AI & Gemini", 0xFF673AB7.toInt()),             // Deep Purple
    OTHERS("Utility & More", 0xFFFFCC00.toInt())        // Yellow
}

data class ParameterDef(
    val key: String,
    val label: String,
    val type: ParamType,
    val defaultValue: String = "",
    val options: List<String> = emptyList() // For Spinner/Select types
)

enum class ParamType {
    TEXT,
    NUMBER,
    BOOLEAN,
    SELECT,
    TEXT_AREA
}

abstract class ActionDef(
    val type: String,
    val name: String,
    val description: String,
    val category: ActionCategory,
    val iconName: String, // Material icon string or drawable name
    val params: List<ParameterDef> = emptyList(),
    val hasOutput: Boolean = false,
    val outputName: String = "Result"
) {
    /**
     * Executes the action within the flow context.
     * @param context Android Application / Service Context
     * @param inputParams Evaluated parameters (subbed with variable values)
     * @param variables Map of current variable states
     * @param lastOutput The output from the immediate preceding action
     * @return Execution result object which contains the output data and status messages
     */
    abstract suspend fun run(
        context: Context,
        inputParams: Map<String, String>,
        variables: Map<String, Any>,
        lastOutput: Any?
    ): ActionResult
}

data class ActionResult(
    val isSuccess: Boolean,
    val output: Any? = null,
    val logMessage: String = "",
    val errorMessage: String? = null
)
