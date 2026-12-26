package com.aihub.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class AgentRecord(val id: String, val name: String, val role: String, val status: String)
data class SkillRecord(val id: String, val name: String, val description: String, val permission: String, val enabled: Boolean)
data class AutomationRecord(val id: Long, val name: String, val description: String, val status: String)

class AgentAutomationStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "aihub_agents_automation.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE automations (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, description TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE skills (id TEXT PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL, permission TEXT NOT NULL, enabled INTEGER NOT NULL)")
        seedSkills(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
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
        AgentRecord("main", "Main Agent", "Owns task planning, coordination, and approval flow.", "Active"),
        AgentRecord("androidharness", "AndroidHarness", "Candidate Android device-control agent. Requires a verified adapter and user permission.", "Not connected"),
        AgentRecord("lyra", "Lyra Code", "Candidate coding agent. Requires a verified local or remote bridge.", "Not connected"),
        AgentRecord("opencode", "OpenCode", "Candidate coding agent. Requires a verified provider and bridge.", "Not connected"),
        AgentRecord("lamsa", "Lamsa", "Candidate specialist agent. Compatibility must be verified.", "Not connected"),
        AgentRecord("codeassist", "CodeAssist", "Candidate coding assistant. Compatibility must be verified.", "Not connected"),
        AgentRecord("past-da-king", "Past-da-king", "Experimental candidate. Availability and interface are unverified.", "Unverified")
    )
    val policySummary = "One Main Agent owns the plan. Delegate only independent specialist work. " +
        "Limit parallel agents, pass only relevant context, validate outputs, and request approval for consequential actions."
}
