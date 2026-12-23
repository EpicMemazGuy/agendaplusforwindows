package com.example.data.db

import com.example.desktop.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

/**
 * Desktop replacement for the Android Room database.
 * Uses SQLite JDBC and stores everything locally in %APPDATA%\AgendaPlus\agendaplus.db.
 */
class AgendaDatabase private constructor(private val dbFile: File) {
    private val dao: CustomScheduleDao = SqliteCustomScheduleDao(dbFile)

    fun customScheduleDao(): CustomScheduleDao = dao

    companion object {
        @Volatile
        private var instance: AgendaDatabase? = null

        fun getInstance(context: Context): AgendaDatabase {
            return instance ?: synchronized(this) {
                instance ?: AgendaDatabase(File(context.applicationContext.filesDir, "agendaplus.db"))
                    .also { instance = it }
            }
        }
    }
}

private class SqliteCustomScheduleDao(private val dbFile: File) : CustomScheduleDao {
    private val lock = Any()
    private val connection: Connection
    private val state = MutableStateFlow<List<CustomScheduleItem>>(emptyList())

    init {
        dbFile.parentFile?.mkdirs()
        connection = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")
        connection.createStatement().use { st ->
            st.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS custom_schedule_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL DEFAULT '',
                    startTime TEXT NOT NULL,
                    endTime TEXT NOT NULL,
                    dateIso TEXT NOT NULL DEFAULT '',
                    daysOfWeekCsv TEXT NOT NULL DEFAULT '',
                    isRecurring INTEGER NOT NULL DEFAULT 0,
                    colorKey TEXT NOT NULL DEFAULT 'BLUE',
                    isCompleted INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
        }
        state.value = queryAll()
    }

    private fun queryAll(): List<CustomScheduleItem> = synchronized(lock) {
        val out = mutableListOf<CustomScheduleItem>()
        connection.prepareStatement("SELECT * FROM custom_schedule_items ORDER BY startTime ASC, id ASC").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) out.add(rs.toItem())
            }
        }
        out
    }

    private fun ResultSet.toItem(): CustomScheduleItem = CustomScheduleItem(
        id = getLong("id"),
        title = getString("title") ?: "",
        description = getString("description") ?: "",
        startTime = getString("startTime") ?: "08:30",
        endTime = getString("endTime") ?: "09:15",
        dateIso = getString("dateIso") ?: "",
        daysOfWeekCsv = getString("daysOfWeekCsv") ?: "",
        isRecurring = getInt("isRecurring") != 0,
        colorKey = getString("colorKey") ?: "BLUE",
        isCompleted = getInt("isCompleted") != 0,
        createdAt = getLong("createdAt")
    )

    private fun refresh() {
        state.value = queryAll()
    }

    override fun observeAll(): Flow<List<CustomScheduleItem>> = state

    override suspend fun getAllOnce(): List<CustomScheduleItem> = withContext(Dispatchers.IO) { queryAll() }

    override suspend fun upsert(item: CustomScheduleItem): Long = withContext(Dispatchers.IO) {
        val newId = synchronized(lock) {
            if (item.id <= 0L) {
                connection.prepareStatement(
                    "INSERT INTO custom_schedule_items (title, description, startTime, endTime, dateIso, daysOfWeekCsv, isRecurring, colorKey, isCompleted, createdAt) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS
                ).use { ps ->
                    bindItem(ps, item)
                    ps.executeUpdate()
                    ps.generatedKeys.use { keys -> if (keys.next()) keys.getLong(1) else 0L }
                }
            } else {
                connection.prepareStatement(
                    "INSERT OR REPLACE INTO custom_schedule_items (id, title, description, startTime, endTime, dateIso, daysOfWeekCsv, isRecurring, colorKey, isCompleted, createdAt) VALUES (?,?,?,?,?,?,?,?,?,?,?)"
                ).use { ps ->
                    ps.setLong(1, item.id)
                    bindItem(ps, item, offset = 2)
                    ps.executeUpdate()
                }
                item.id
            }
        }
        refresh()
        newId
    }

    private fun bindItem(ps: java.sql.PreparedStatement, item: CustomScheduleItem, offset: Int = 1) {
        ps.setString(offset, item.title)
        ps.setString(offset + 1, item.description)
        ps.setString(offset + 2, item.startTime)
        ps.setString(offset + 3, item.endTime)
        ps.setString(offset + 4, item.dateIso)
        ps.setString(offset + 5, item.daysOfWeekCsv)
        ps.setInt(offset + 6, if (item.isRecurring) 1 else 0)
        ps.setString(offset + 7, item.colorKey)
        ps.setInt(offset + 8, if (item.isCompleted) 1 else 0)
        ps.setLong(offset + 9, item.createdAt)
    }

    override suspend fun upsertAll(items: List<CustomScheduleItem>) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            connection.autoCommit = false
            try {
                items.forEach { item ->
                    if (item.id <= 0L) {
                        connection.prepareStatement(
                            "INSERT INTO custom_schedule_items (title, description, startTime, endTime, dateIso, daysOfWeekCsv, isRecurring, colorKey, isCompleted, createdAt) VALUES (?,?,?,?,?,?,?,?,?,?)"
                        ).use { ps -> bindItem(ps, item); ps.executeUpdate() }
                    } else {
                        connection.prepareStatement(
                            "INSERT OR REPLACE INTO custom_schedule_items (id, title, description, startTime, endTime, dateIso, daysOfWeekCsv, isRecurring, colorKey, isCompleted, createdAt) VALUES (?,?,?,?,?,?,?,?,?,?,?)"
                        ).use { ps ->
                            ps.setLong(1, item.id)
                            bindItem(ps, item, offset = 2)
                            ps.executeUpdate()
                        }
                    }
                }
                connection.commit()
            } catch (t: Throwable) {
                runCatching { connection.rollback() }
                throw t
            } finally {
                connection.autoCommit = true
            }
        }
        refresh()
    }

    override suspend fun updateCompletion(id: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            connection.prepareStatement("UPDATE custom_schedule_items SET isCompleted = ? WHERE id = ?").use { ps ->
                ps.setInt(1, if (completed) 1 else 0)
                ps.setLong(2, id)
                ps.executeUpdate()
            }
        }
        refresh()
    }

    override suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            connection.prepareStatement("DELETE FROM custom_schedule_items WHERE id = ?").use { ps ->
                ps.setLong(1, id)
                ps.executeUpdate()
            }
        }
        refresh()
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            connection.createStatement().use { it.executeUpdate("DELETE FROM custom_schedule_items") }
        }
        refresh()
    }
}
