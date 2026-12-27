package com.aihub.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Separate durable conversation for the native embedded agent.
 * It intentionally does not mix messages with the general AI chat archive.
 */
class EmbeddedAgentStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "aihub_embedded_agent.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                role TEXT NOT NULL CHECK(role IN ('user','assistant')),
                content TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_embedded_messages_id ON messages(id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Preserve the embedded agent's local conversation.
    }

    fun append(role: String, content: String) {
        require(role == "user" || role == "assistant") { "Unsupported embedded-agent message role." }
        require(content.isNotBlank()) { "Message content is required." }
        val values = ContentValues().apply {
            put("role", role)
            put("content", content.take(12000))
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertOrThrow("messages", null, values)
    }

    fun loadAll(limit: Int = 80): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()
        readableDatabase.rawQuery(
            "SELECT role,content FROM messages ORDER BY id DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 200).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(ChatMessage(cursor.getString(0), cursor.getString(1)))
            }
        }
        return result.asReversed()
    }

    fun clear() {
        writableDatabase.delete("messages", null, null)
    }
}
