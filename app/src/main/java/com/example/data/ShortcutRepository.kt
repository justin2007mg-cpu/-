package com.example.data

import kotlinx.coroutines.flow.Flow

class ShortcutRepository(private val dao: ShortcutDao) {
    val allShortcuts: Flow<List<Shortcut>> = dao.getAllShortcuts()
    val allAutomations: Flow<List<Automation>> = dao.getAllAutomations()
    val recentLogs: Flow<List<AutomationLog>> = dao.getRecentLogs()

    suspend fun getShortcutById(id: Int): Shortcut? = dao.getShortcutById(id)

    fun getShortcutsByFolder(folder: String): Flow<List<Shortcut>> = dao.getShortcutsByFolder(folder)

    suspend fun insertShortcut(shortcut: Shortcut): Long = dao.insertShortcut(shortcut)

    suspend fun updateShortcut(shortcut: Shortcut) = dao.updateShortcut(shortcut)

    suspend fun deleteShortcut(shortcut: Shortcut) = dao.deleteShortcut(shortcut)

    suspend fun getAutomationById(id: Int): Automation? = dao.getAutomationById(id)

    suspend fun insertAutomation(automation: Automation): Long = dao.insertAutomation(automation)

    suspend fun updateAutomation(automation: Automation) = dao.updateAutomation(automation)

    suspend fun deleteAutomation(automation: Automation) = dao.deleteAutomation(automation)

    suspend fun insertLog(log: AutomationLog) = dao.insertLog(log)

    suspend fun clearLogs() = dao.clearLogs()
}
