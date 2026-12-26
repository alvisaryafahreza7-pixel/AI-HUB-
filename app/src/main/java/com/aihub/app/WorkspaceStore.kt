package com.aihub.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class MemoryItem(val id: Long, val content: String, val createdAt: Long)
data class CommanderPlan(val id: Long, val goal: String, val steps: String, val status: String)

object CommanderPlanPolicy {
    const val APPROVED = "Approved — awaiting execution integration"
    fun canTransition(from: String, to: String): Boolean =
        from == "Draft" && (to == APPROVED || to == "Cancelled")
}

class WorkspaceStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "aihub_workspace.db", null, 1) {
    companion object {
        const val MAX_GOAL_CHARS = 500
        const val MAX_STEPS_CHARS = 4000
    }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE memories (id INTEGER PRIMARY KEY AUTOINCREMENT, content TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX idx_memories_created ON memories(created_at)")
        db.execSQL("CREATE TABLE commander_plans (id INTEGER PRIMARY KEY AUTOINCREMENT, goal TEXT NOT NULL, steps TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun addMemory(content: String) {
        writableDatabase.execSQL("INSERT INTO memories(content, created_at) VALUES(?, ?)", arrayOf(content, System.currentTimeMillis()))
    }
    fun memories(query: String = ""): List<MemoryItem> {
        val result = mutableListOf<MemoryItem>()
        val sql = if (query.isBlank()) "SELECT id, content, created_at FROM memories ORDER BY id DESC" else "SELECT id, content, created_at FROM memories WHERE content LIKE ? ORDER BY id DESC"
        readableDatabase.rawQuery(sql, if (query.isBlank()) null else arrayOf("%$query%")).use { cursor ->
            while (cursor.moveToNext()) result.add(MemoryItem(cursor.getLong(0), cursor.getString(1), cursor.getLong(2)))
        }
        return result
    }
    fun deleteMemory(id: Long) { writableDatabase.delete("memories", "id=?", arrayOf(id.toString())) }
    fun relevantMemories(query: String, limit: Int = 5): List<MemoryItem> =
        MemoryRanker.rank(memories(), query, limit)
    fun savePlan(goal: String, steps: String) {
        val cleanGoal = goal.trim()
        val cleanSteps = steps.trim()
        require(cleanGoal.isNotBlank()) { "Plan goal is required" }
        require(cleanGoal.length <= MAX_GOAL_CHARS) { "Plan goal is too long" }
        require(cleanSteps.isNotBlank()) { "Plan steps are required" }
        require(cleanSteps.length <= MAX_STEPS_CHARS) { "Plan steps are too long" }
        writableDatabase.execSQL(
            "INSERT INTO commander_plans(goal, steps, status, created_at) VALUES(?, ?, 'Draft', ?)",
            arrayOf(cleanGoal, cleanSteps, System.currentTimeMillis())
        )
    }
    fun plans(): List<CommanderPlan> {
        val result = mutableListOf<CommanderPlan>()
        readableDatabase.rawQuery("SELECT id, goal, steps, status FROM commander_plans ORDER BY id DESC", null).use { cursor ->
            while (cursor.moveToNext()) result.add(CommanderPlan(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3)))
        }
        return result
    }
    fun updatePlanStatus(id: Long, status: String) {
        require(status == CommanderPlanPolicy.APPROVED || status == "Cancelled") { "Unsupported plan status" }
        val values = android.content.ContentValues().apply { put("status", status) }
        // Make the Draft-only transition atomic so concurrent UI actions cannot approve/cancel twice.
        check(writableDatabase.update(
            "commander_plans",
            values,
            "id=? AND status='Draft'",
            arrayOf(id.toString())
        ) == 1) { "Plan not found or its status has already changed" }
    }
}

object CommanderPlanner {
    fun draft(goal: String): String {
        val cleanGoal = goal.trim().take(WorkspaceStore.MAX_GOAL_CHARS)
        require(cleanGoal.isNotBlank()) { "Plan goal is required" }
        return listOf(
            "Goal: $cleanGoal",
            "",
            "1. Clarify the expected result and constraints.",
            "2. Identify the required information, tools, and dependencies.",
            "3. Perform the work in small, verifiable steps; request approval before consequential actions.",
            "4. Verify the result, report limitations, and preserve a record."
        ).joinToString("\n")
    }
}
