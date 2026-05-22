package com.example.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.engine.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class QuickFlowViewModel(
    application: Application,
    private val repository: ShortcutRepository
) : AndroidViewModel(application) {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val shortcutAdapter = moshi.adapter(Shortcut::class.java)

    // Repository flows
    val allShortcuts = repository.allShortcuts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allAutomations = repository.allAutomations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentLogs = repository.recentLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current folder filtering ("" or folder name)
    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder = _selectedFolder.asStateFlow()

    val filteredShortcuts = combine(allShortcuts, selectedFolder) { list, folder ->
        if (folder == null) list else list.filter { it.folder == folder }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableFolders = allShortcuts.map { list ->
        list.mapNotNull { it.folder }.distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- SHORTCUT EDITOR STATES ---
    private val _editingShortcut = MutableStateFlow<Shortcut?>(null)
    val editingShortcut = _editingShortcut.asStateFlow()

    private val _editorActions = MutableStateFlow<List<Action>>(emptyList())
    val editorActions = _editorActions.asStateFlow()

    private val _editorName = MutableStateFlow("")
    val editorName = _editorName.asStateFlow()

    private val _editorColor = MutableStateFlow(0xFF007AFF.toInt()) // Default blue
    val editorColor = _editorColor.asStateFlow()

    private val _editorIcon = MutableStateFlow("terminal")
    val editorIcon = _editorIcon.asStateFlow()

    private val _editorFolder = MutableStateFlow<String?>(null)
    val editorFolder = _editorFolder.asStateFlow()

    // --- RUNTIME EXECUTION STATES ---
    private val executor = ActionExecutor(application.applicationContext)
    val runnerState = executor.executionState

    private val _runningShortcutId = MutableStateFlow<Int?>(null)
    val runningShortcutId = _runningShortcutId.asStateFlow()

    // Editor Actions Management
    fun initEditor(shortcut: Shortcut?) {
        _editingShortcut.value = shortcut
        if (shortcut != null) {
            _editorActions.value = shortcut.actions
            _editorName.value = shortcut.name
            _editorColor.value = shortcut.color
            _editorIcon.value = shortcut.icon
            _editorFolder.value = shortcut.folder
        } else {
            _editorActions.value = emptyList()
            _editorName.value = ""
            _editorColor.value = 0xFF007AFF.toInt()
            _editorIcon.value = "terminal"
            _editorFolder.value = null
        }
    }

    fun updateEditorName(name: String) {
        _editorName.value = name
    }

    fun updateEditorColor(color: Int) {
        _editorColor.value = color
    }

    fun updateEditorIcon(icon: String) {
        _editorIcon.value = icon
    }

    fun updateEditorFolder(folder: String?) {
        _editorFolder.value = folder
    }

    fun addActionToEditor(type: String) {
        val def = ActionRegistry.getAction(type) ?: return
        val defaultParams = def.params.associate { it.key to it.defaultValue }
        val newAction = Action(
            type = def.type,
            label = def.name,
            params = defaultParams,
            outputVariable = if (def.hasOutput) def.outputName else null
        )
        _editorActions.value = _editorActions.value + newAction
    }

    fun removeActionFromEditor(actionId: String) {
        _editorActions.value = _editorActions.value.filter { it.id != actionId }
    }

    fun updateActionParam(actionId: String, key: String, value: String) {
        _editorActions.value = _editorActions.value.map { action ->
            if (action.id == actionId) {
                val updatedParams = action.params.toMutableMap().apply { put(key, value) }
                action.copy(params = updatedParams)
            } else {
                action
            }
        }
    }

    fun updateActionOutputVar(actionId: String, varName: String) {
        _editorActions.value = _editorActions.value.map { action ->
            if (action.id == actionId) {
                action.copy(outputVariable = varName)
            } else {
                action
            }
        }
    }

    fun reorderEditorSteps(fromIndex: Int, toIndex: Int) {
        val list = _editorActions.value.toMutableList()
        if (fromIndex in list.indices && toIndex in list.indices) {
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            _editorActions.value = list
        }
    }

    fun moveStepUp(index: Int) {
        if (index > 0) {
            reorderEditorSteps(index, index - 1)
        }
    }

    fun moveStepDown(index: Int) {
        if (index < _editorActions.value.size - 1) {
            reorderEditorSteps(index, index + 1)
        }
    }

    // Save and Persist
    fun saveShortcut(onComplete: () -> Unit) {
        val currentName = _editorName.value.ifBlank { "Untitled Shortcut" }
        val currentActions = _editorActions.value
        val currentColor = _editorColor.value
        val currentIcon = _editorIcon.value
        val currentFolder = _editorFolder.value

        val existing = _editingShortcut.value
        viewModelScope.launch {
            if (existing != null) {
                val updated = existing.copy(
                    name = currentName,
                    color = currentColor,
                    icon = currentIcon,
                    actions = currentActions,
                    folder = currentFolder
                )
                repository.updateShortcut(updated)
            } else {
                val created = Shortcut(
                    name = currentName,
                    color = currentColor,
                    icon = currentIcon,
                    actions = currentActions,
                    folder = currentFolder
                )
                repository.insertShortcut(created)
            }
            onComplete()
        }
    }

    fun deleteShortcut(shortcut: Shortcut) {
        viewModelScope.launch {
            repository.deleteShortcut(shortcut)
        }
    }

    fun selectFolder(folder: String?) {
        _selectedFolder.value = folder
    }

    // --- RUNTIME CONTROLLER ---
    fun runShortcut(shortcut: Shortcut, triggerType: String = "MANUAL") {
        viewModelScope.launch {
            _runningShortcutId.value = shortcut.id
            val result = executor.execute(shortcut)

            // Log details in DB
            val log = AutomationLog(
                shortcutName = shortcut.name,
                triggerType = triggerType,
                status = if (result.isSuccess) "SUCCESS" else "FAILED",
                message = if (result.isSuccess) {
                    "Completed: ${result.output?.toString()?.take(50) ?: "No output"}"
                } else {
                    result.errorMessage ?: "Failed to execute"
                }
            )
            repository.insertLog(log)
            _runningShortcutId.value = null
        }
    }

    // --- AUTOMATIONS ---
    fun addAutomation(triggerType: String, triggerParams: Map<String, String>, shortcutId: Int) {
        viewModelScope.launch {
            val auto = Automation(
                triggerType = triggerType,
                triggerParams = triggerParams,
                shortcutId = shortcutId
            )
            repository.insertAutomation(auto)
        }
    }

    fun deleteAutomation(automation: Automation) {
        viewModelScope.launch {
            repository.deleteAutomation(automation)
        }
    }

    fun toggleAutomation(automation: Automation) {
        viewModelScope.launch {
            repository.updateAutomation(automation.copy(isEnabled = !automation.isEnabled))
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    // --- IMPORT / EXPORT (.qflow JSON BASE64 payload) ---
    fun exportShortcutToQflow(shortcut: Shortcut): String {
        return try {
            val json = shortcutAdapter.toJson(shortcut)
            Base64.encodeToString(json.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }

    fun importShortcutFromQflow(b64: String): Boolean {
        return try {
            val bytes = Base64.decode(b64, Base64.NO_WRAP)
            val json = String(bytes)
            val shortcut = shortcutAdapter.fromJson(json)
            if (shortcut != null) {
                viewModelScope.launch {
                    val cleanCopy = shortcut.copy(id = 0, createdAt = System.currentTimeMillis())
                    repository.insertShortcut(cleanCopy)
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    // Class Factory implementation
    class Factory(
        private val application: Application,
        private val repository: ShortcutRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(QuickFlowViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return QuickFlowViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
