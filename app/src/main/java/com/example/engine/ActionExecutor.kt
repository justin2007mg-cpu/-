package com.example.engine

import android.content.Context
import android.util.Log
import com.example.data.Action
import com.example.data.Shortcut
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class FlowExecutionState {
    object Idle : FlowExecutionState()
    data class Running(val currentActionId: String?, val progress: Float) : FlowExecutionState()
    data class Success(val finalOutput: Any?, val logs: List<String>) : FlowExecutionState()
    data class Error(val actionName: String, val message: String, val logs: List<String>) : FlowExecutionState()
}

class ActionExecutor(private val context: Context) {

    private val _executionState = MutableStateFlow<FlowExecutionState>(FlowExecutionState.Idle)
    val executionState = _executionState.asStateFlow()

    private val executionLogs = mutableListOf<String>()

    /**
     * Executes an entire Shortcut workflow step-by-step
     */
    suspend fun execute(shortcut: Shortcut, initialInput: Any? = null, onStepCompleted: (String, ActionResult) -> Unit = { _, _ -> }): ActionResult {
        _executionState.value = FlowExecutionState.Running(null, 0f)
        executionLogs.clear()
        executionLogs.add("Starting execution of shortcut '${shortcut.name}'")

        val variables = mutableMapOf<String, Any>()
        var lastOutput: Any? = initialInput
        val totalSteps = shortcut.actions.size

        if (totalSteps == 0) {
            executionLogs.add("No actions to perform.")
            _executionState.value = FlowExecutionState.Success(lastOutput, executionLogs)
            return ActionResult(true, lastOutput, "Completed: Empty Shortcut")
        }

        for (index in shortcut.actions.indices) {
            val action = shortcut.actions[index]
            val actionId = action.id
            val actionDef = ActionRegistry.getAction(action.type)

            _executionState.value = FlowExecutionState.Running(actionId, index.toFloat() / totalSteps)

            if (actionDef == null) {
                val errorMsg = "Action type '${action.type}' is unrecognized or deprecated."
                executionLogs.add("[Error] Step ${index + 1}: $errorMsg")
                _executionState.value = FlowExecutionState.Error(action.label, errorMsg, executionLogs)
                return ActionResult(false, null, errorMsg)
            }

            executionLogs.add("Executing step ${index + 1}: ${action.label} (${actionDef.name})")

            // Evaluate parameters (Replace Magic Variables)
            val evaluatedParams = mutableMapOf<String, String>()
            for ((key, value) in action.params) {
                evaluatedParams[key] = evaluateStringTemplates(value, variables, lastOutput)
            }

            try {
                // Execute individual registered action def
                val stepResult = actionDef.run(context, evaluatedParams, variables, lastOutput)

                onStepCompleted(actionId, stepResult)

                if (stepResult.isSuccess) {
                    lastOutput = stepResult.output
                    if (stepResult.logMessage.isNotEmpty()) {
                        executionLogs.add(" -> [Info] ${stepResult.logMessage}")
                    }
                    // Save to custom output parameter context variable if configured
                    val outputVarName = action.outputVariable?.ifBlank { null } ?: actionDef.outputName
                    variables[outputVarName] = lastOutput ?: ""
                    variables["last_result"] = lastOutput ?: ""

                    executionLogs.add(" -> Saved result under magic variable '{$outputVarName}' = \"${lastOutput.toString().take(60)}\"")
                } else {
                    val err = stepResult.errorMessage ?: "Unknown execution interruption"
                    executionLogs.add(" -> [Error] Action failed: $err")
                    _executionState.value = FlowExecutionState.Error(action.label, err, executionLogs)
                    return ActionResult(false, null, err)
                }
            } catch (e: Exception) {
                val crashMsg = e.message ?: "Runtime Exception"
                Log.e("ActionExecutor", "Crash playing step", e)
                executionLogs.add(" -> [Exception] Crashed: $crashMsg")
                _executionState.value = FlowExecutionState.Error(action.label, crashMsg, executionLogs)
                return ActionResult(false, null, crashMsg)
            }
        }

        executionLogs.add("Workflow completed successfully.")
        _executionState.value = FlowExecutionState.Success(lastOutput, executionLogs)
        return ActionResult(true, lastOutput, "Shortcut finished playing")
    }

    /**
     * Resolves references to variables {var_name} or {last_result}
     */
    private fun evaluateStringTemplates(template: String, variables: Map<String, Any>, lastOutput: Any?): String {
        if (!template.contains("{") || !template.contains("}")) return template

        var result = template
        if (lastOutput != null) {
            result = result.replace("{last_output}", lastOutput.toString())
            result = result.replace("{Result}", lastOutput.toString())
            result = result.replace("{last_result}", lastOutput.toString())
        } else {
            result = result.replace("{last_output}", "")
            result = result.replace("{Result}", "")
            result = result.replace("{last_result}", "")
        }

        for ((key, value) in variables) {
            result = result.replace("{$key}", value.toString())
        }

        return result
    }
}
