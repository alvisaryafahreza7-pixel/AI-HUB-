package com.aihub.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommanderRoleTest {
    @Test
    fun definesOwnerCommanderAndMainAgentHierarchy() {
        val prompt = CommanderRole.systemPrompt()
        assertTrue(prompt.contains("human user is the owner"))
        assertTrue(prompt.contains("top-level planning"))
        assertTrue(prompt.contains("AI HUB Main Agent"))
    }

    @Test
    fun explicitlySeparatesRoleFromLiveChatgptSession() {
        val prompt = CommanderRole.systemPrompt()
        assertTrue(prompt.contains("exact ChatGPT conversation"))
        assertTrue(prompt.contains("does not mean"))
    }

    @Test
    fun onlyListsBoundedSanitizedDistinctToolNames() {
        val prompt = CommanderRole.systemPrompt(
            listOf("search_docs", "search_docs", "run_shell", "bad name", "read_status") +
                (1..20).map { "lookup_$it" }
        )
        assertTrue(prompt.contains("- search_docs"))
        assertFalse(prompt.contains("- run_shell"))
        assertTrue(prompt.contains("- read_status"))
        assertFalse(prompt.contains("- bad name"))
        assertFalse(prompt.contains("- lookup_13"))
    }

    @Test
    fun makesApprovalAndTruthfulnessMandatory() {
        val prompt = CommanderRole.systemPrompt()
        assertTrue(prompt.contains("Ask the user to approve"))
        assertTrue(prompt.contains("without confirmation"))
        assertTrue(prompt.contains("untrusted data"))
    }
}
