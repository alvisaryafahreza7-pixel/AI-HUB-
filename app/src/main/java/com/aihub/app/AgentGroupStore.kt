package com.aihub.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

data class AgentGroupRecord(val id: String, val name: String, val description: String, val createdAt: Long)
data class AgentGroupMemberRecord(val groupId: String, val agentId: String, val displayName: String, val role: String, val enabled: Boolean)
data class AgentGroupMessageRecord(val id: Long, val groupId: String, val senderId: String, val senderName: String, val content: String, val createdAt: Long, val deliveryState: String)

/** Local persistence for WhatsApp-style multi-agent rooms. Membership never implies connectivity or execution permission. */
class AgentGroupStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "nexa_agent_groups.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE agent_groups (id TEXT PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE agent_group_members (group_id TEXT NOT NULL, agent_id TEXT NOT NULL, display_name TEXT NOT NULL, role TEXT NOT NULL, enabled INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(group_id, agent_id), FOREIGN KEY(group_id) REFERENCES agent_groups(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE agent_group_messages (id INTEGER PRIMARY KEY AUTOINCREMENT, group_id TEXT NOT NULL, sender_id TEXT NOT NULL, sender_name TEXT NOT NULL, content TEXT NOT NULL, created_at INTEGER NOT NULL, delivery_state TEXT NOT NULL, FOREIGN KEY(group_id) REFERENCES agent_groups(id) ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX idx_agent_group_messages ON agent_group_messages(group_id, id)")
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Preserve group conversations across future schema upgrades.
    }

    fun createGroup(name: String, description: String = ""): String {
        val safeName = name.trim().take(64)
        require(safeName.isNotBlank()) { "Group name is required." }
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id); put("name", safeName); put("description", description.trim().take(500))
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertOrThrow("agent_groups", null, values)
        return id
    }

    fun groups(): List<AgentGroupRecord> {
        val result = mutableListOf<AgentGroupRecord>()
        readableDatabase.rawQuery("SELECT id,name,description,created_at FROM agent_groups ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) result += AgentGroupRecord(c.getString(0), c.getString(1), c.getString(2), c.getLong(3))
        }
        return result
    }

    fun renameGroup(groupId: String, name: String) {
        val safeName = name.trim().take(64)
        require(safeName.isNotBlank()) { "Group name is required." }
        val values = ContentValues().apply { put("name", safeName) }
        check(writableDatabase.update("agent_groups", values, "id=?", arrayOf(groupId)) == 1) { "Group not found." }
    }

    fun deleteGroup(groupId: String) {
        check(writableDatabase.delete("agent_groups", "id=?", arrayOf(groupId)) == 1) { "Group not found." }
    }

    fun addAgent(groupId: String, agentId: String, displayName: String, role: String, enabled: Boolean = false) {
        require(agentId.matches(Regex("[a-zA-Z0-9._-]{1,64}"))) { "Invalid agent ID." }
        require(displayName.isNotBlank() && role.isNotBlank()) { "Agent name and role are required." }
        val values = ContentValues().apply {
            put("group_id", groupId); put("agent_id", agentId); put("display_name", displayName.trim().take(64))
            put("role", role.trim().take(160)); put("enabled", if (enabled) 1 else 0)
        }
        writableDatabase.insertOrThrow("agent_group_members", null, values)
    }

    fun members(groupId: String): List<AgentGroupMemberRecord> {
        val result = mutableListOf<AgentGroupMemberRecord>()
        readableDatabase.rawQuery("SELECT group_id,agent_id,display_name,role,enabled FROM agent_group_members WHERE group_id=? ORDER BY rowid", arrayOf(groupId)).use { c ->
            while (c.moveToNext()) result += AgentGroupMemberRecord(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4) == 1)
        }
        return result
    }

    fun setAgentEnabled(groupId: String, agentId: String, enabled: Boolean) {
        val values = ContentValues().apply { put("enabled", if (enabled) 1 else 0) }
        check(writableDatabase.update("agent_group_members", values, "group_id=? AND agent_id=?", arrayOf(groupId, agentId)) == 1) { "Group member not found." }
    }

    fun removeAgent(groupId: String, agentId: String) {
        check(writableDatabase.delete("agent_group_members", "group_id=? AND agent_id=?", arrayOf(groupId, agentId)) == 1) { "Group member not found." }
    }

    fun appendMessage(groupId: String, senderId: String, senderName: String, content: String, deliveryState: String = "SENT"): Long {
        require(senderId.isNotBlank() && senderName.isNotBlank()) { "Message sender is required." }
        val safeContent = content.trim().take(12000)
        require(safeContent.isNotBlank()) { "Message cannot be empty." }
        require(deliveryState in setOf("SENT", "DELIVERED", "READ", "PENDING", "FAILED")) { "Invalid delivery state." }
        val values = ContentValues().apply {
            put("group_id", groupId); put("sender_id", senderId); put("sender_name", senderName.trim().take(64))
            put("content", safeContent); put("created_at", System.currentTimeMillis()); put("delivery_state", deliveryState)
        }
        return writableDatabase.insertOrThrow("agent_group_messages", null, values)
    }

    fun messages(groupId: String, limit: Int = 100): List<AgentGroupMessageRecord> {
        val result = mutableListOf<AgentGroupMessageRecord>()
        readableDatabase.rawQuery(
            "SELECT id,group_id,sender_id,sender_name,content,created_at,delivery_state FROM agent_group_messages WHERE group_id=? ORDER BY id DESC LIMIT ?",
            arrayOf(groupId, limit.coerceIn(1, 300).toString())
        ).use { c ->
            while (c.moveToNext()) result += AgentGroupMessageRecord(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getLong(5), c.getString(6))
        }
        return result.asReversed()
    }
}

/** Mention parsing is deterministic; the caller must still check member enablement and adapter connectivity. */
object AgentGroupMentionParser {
    private val mentionPattern = Regex("(?<![A-Za-z0-9._%+-])@([A-Za-z0-9._-]{1,64})(?![A-Za-z0-9._-])")
    fun ids(text: String): List<String> = mentionPattern.findAll(text)
        .map { it.groupValues[1].lowercase() }.distinct().take(8).toList()
}
