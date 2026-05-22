package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts ORDER BY createdAt DESC")
    fun getAllShortcuts(): Flow<List<Shortcut>>

    @Query("SELECT * FROM shortcuts WHERE id = :id")
    suspend fun getShortcutById(id: Int): Shortcut?

    @Query("SELECT * FROM shortcuts WHERE folder = :folder ORDER BY createdAt DESC")
    fun getShortcutsByFolder(folder: String): Flow<List<Shortcut>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: Shortcut): Long

    @Update
    suspend fun updateShortcut(shortcut: Shortcut)

    @Delete
    suspend fun deleteShortcut(shortcut: Shortcut)

    @Query("SELECT * FROM automations")
    fun getAllAutomations(): Flow<List<Automation>>

    @Query("SELECT * FROM automations WHERE id = :id")
    suspend fun getAutomationById(id: Int): Automation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomation(automation: Automation): Long

    @Update
    suspend fun updateAutomation(automation: Automation)

    @Delete
    suspend fun deleteAutomation(automation: Automation)

    @Query("SELECT * FROM automation_logs ORDER BY timestamp DESC LIMIT 100")
    fun getRecentLogs(): Flow<List<AutomationLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AutomationLog)

    @Query("DELETE FROM automation_logs")
    suspend fun clearLogs()
}
