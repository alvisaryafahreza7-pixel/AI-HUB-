package com.aihub.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class AgentRecord(val id: String, val name: String, val role: String, val status: String)
data class SkillRecord(val id: String, val name: String, val description: String, val permission: String, val enabled: Boolean)
data class AutomationRecord(val id: Long, val name: String, val description: String, val status: String)
data class AgentTaskRecord(val id: Long, val title: String, val details: String, val assigneeId: String, val status: String, val createdAt: Long)

object AgentTaskPolicy {
    fun allowedTransitions(status: String): Set<String> = when (status) {
        "Draft" -> setOf("Approved", "Cancelled")
        "Approved" -> setOf("In progress", "Cancelled")
        "In progress" -> setOf("Completed", "Blocked", "Failed", "Cancelled")
        "Blocked" -> setOf("In progress", "Cancelled")
        "Failed" -> setOf("Approved", "Cancelled")
        else -> emptySet()
    }
    fun canTransition(from: String, to: String): Boolean = to in allowedTransitions(from)
}

class AgentAutomationStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "aihub_agents_automation.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE automations (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, description TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE skills (id TEXT PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL, permission TEXT NOT NULL, enabled INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE agent_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, details TEXT NOT NULL, assignee_id TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL)")
        seedSkills(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("CREATE TABLE IF NOT EXISTS agent_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, details TEXT NOT NULL, assignee_id TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }
    private fun seedSkills(db: SQLiteDatabase) {
        val defaults = listOf(
            SkillRecord("research", "Research", "Collect and summarize information from approved sources.", "Network read", false),
            SkillRecord("knowledge", "Knowledge Search", "Search local saved notes and conversation context.", "Local data read", true),
            SkillRecord("mcp-read", "MCP Read Tools", "Use approved read-only tools from connected MCP servers.", "MCP read-only", false),
            SkillRecord("device", "Android Device Actions", "Request supported Android actions with explicit approval.", "Device action approval", false),
            SkillRecord("automation", "Automation", "Prepare scheduled task drafts for later activation.", "Schedule and notification approval", false)
        )
        defaults.forEach { s ->
            db.execSQL("INSERT OR IGNORE INTO skills(id,name,description,permission,enabled) VALUES(?,?,?,?,?)",
                arrayOf(s.id,s.name,s.description,s.permission,if(s.enabled) 1 else 0))
        }
    }
    fun skills(): List<SkillRecord> {
        val out=mutableListOf<SkillRecord>()
        readableDatabase.rawQuery("SELECT id,name,description,permission,enabled FROM skills ORDER BY name",null).use { c ->
            while(c.moveToNext()) out.add(SkillRecord(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getInt(4)==1))
        }
        return out
    }
    fun setSkillEnabled(id:String, enabled:Boolean) {
        writableDatabase.execSQL("UPDATE skills SET enabled=? WHERE id=?",arrayOf(if(enabled) 1 else 0,id))
    }
    fun addAgentTask(title: String, details: String, assigneeId: String): Long {
        require(title.isNotBlank()) { "Task title is required" }
        require(AgentOrchestrator.canAssign(assigneeId)) { "This agent is not connected and cannot receive executable tasks yet." }
        val values = android.content.ContentValues().apply {
            put("title", title.trim().take(120))
            put("details", details.trim().take(4000))
            put("assignee_id", assigneeId)
            put("status", "Draft")
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow("agent_tasks", null, values)
    }
    fun agentTasks(): List<AgentTaskRecord> {
        val out = mutableListOf<AgentTaskRecord>()
        readableDatabase.rawQuery("SELECT id,title,details,assignee_id,status,created_at FROM agent_tasks ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) out.add(AgentTaskRecord(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getLong(5)))
        }
        return out
    }
    fun updateAgentTaskStatus(id: Long, status: String) {
        require(status in setOf("Approved", "Completed", "Cancelled")) { "Unsupported task status" }
        val current = agentTasks().firstOrNull { it.id == id } ?: throw IllegalArgumentException("Task not found")
        require(AgentTaskPolicy.canTransition(current.status, status)) { "Invalid task status transition" }
        val values = android.content.ContentValues().apply { put("status", status) }
        check(writableDatabase.update("agent_tasks", values, "id=?", arrayOf(id.toString())) == 1) { "Task update failed" }
    }
    fun addAutomation(name:String, description:String) {
        writableDatabase.execSQL("INSERT INTO automations(name,description,status,created_at) VALUES(?,?,'Draft',?)",
            arrayOf(name,description,System.currentTimeMillis()))
    }
    fun automations():List<AutomationRecord> {
        val out=mutableListOf<AutomationRecord>()
        readableDatabase.rawQuery("SELECT id,name,description,status FROM automations ORDER BY id DESC",null).use { c ->
            while(c.moveToNext()) out.add(AutomationRecord(c.getLong(0),c.getString(1),c.getString(2),c.getString(3)))
        }
        return out
    }
}
object AgentOrchestrator {
    // These are honest local registry entries, not claims that external apps are connected.
    val defaultProfiles = listOf(
        AgentRecord("chatgpt-commander", "ChatGPT Main Commander", "Top-level planning and direction role. A live in-app connection requires a separately configured secure API or connector.", "External — not linked"),
        AgentRecord("main", "AI HUB Main Agent", "Local execution coordinator. Receives approved plans and coordinates available tools.", "Active"),
        AgentRecord("androidharness", "AndroidHarness", "Candidate Android device-control agent. Requires a verified adapter and user permission.", "Not connected"),
        AgentRecord("lyra", "Lyra Code", "Candidate coding agent. Requires a verified local or remote bridge.", "Not connected"),
        AgentRecord("opencode", "OpenCode", "Candidate coding agent. Requires a verified provider and bridge.", "Not connected"),
        AgentRecord("lamsa", "Lamsa", "Candidate specialist agent. Compatibility must be verified.", "Not connected"),
        AgentRecord("codeassist", "CodeAssist", "Candidate coding assistant. Compatibility must be verified.", "Not connected"),
        AgentRecord("past-da-king", "Past-da-king", "Experimental candidate. Availability and interface are unverified.", "Unverified")
    )
    fun canAssign(agentId: String): Boolean = defaultProfiles.any { it.id == agentId && (it.status == "Active" || it.status == "Connected") }
    val policySummary = "One Main Agent owns the plan. Delegate only independent specialist work. " +
        "Limit parallel agents, pass only relevant context, validate outputs, and request approval for consequential actions."
}
