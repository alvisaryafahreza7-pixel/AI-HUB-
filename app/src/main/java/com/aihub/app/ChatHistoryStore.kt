package com.aihub.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ChatHistoryStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "aihub_chat_history.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_messages_created ON messages(id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep existing chat history when schema versions change.
    }

    fun append(role: String, content: String) {
        val values = ContentValues().apply {
            put("role", role)
            put("content", content)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertOrThrow("messages", null, values)
    }

    fun loadAll(): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()
        readableDatabase.query(
            "messages",
            arrayOf("role", "content", "created_at"),
            null,
            null,
            null,
            null,
            "id ASC"
        ).use { cursor ->
            val roleIndex = cursor.getColumnIndexOrThrow("role")
            val contentIndex = cursor.getColumnIndexOrThrow("content")
            val createdAtIndex = cursor.getColumnIndexOrThrow("created_at")
            while (cursor.moveToNext()) {
                result.add(ChatMessage(cursor.getString(roleIndex), cursor.getString(contentIndex), createdAt = cursor.getLong(createdAtIndex)))
            }
        }
        return result
    }

    fun count(): Long = readableDatabase.rawQuery("SELECT COUNT(*) FROM messages", null).use {
        if (it.moveToFirst()) it.getLong(0) else 0L
    }
}
