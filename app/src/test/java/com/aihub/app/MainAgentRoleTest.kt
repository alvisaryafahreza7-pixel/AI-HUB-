package com.aihub.app

import org.junit.Assert.assertTrue
import org.junit.Test

class MainAgentRoleTest {
    @Test fun definesCommanderMainEmbeddedHierarchy() {
        val prompt = MainAgentRole.systemPrompt()
        assertTrue(prompt.contains("Commander is the top-level planning"))
        assertTrue(prompt.contains("Embedded Agent is a first-party specialist"))
        assertTrue(prompt.contains("External agents are unavailable"))
    }


    @Test fun embeddedAgentIsListedAsFirstPartyWithoutPretendingItIsAnExternalAdapter() {
        val embedded = AgentOrchestrator.defaultProfiles.firstOrNull { it.id == "embedded" }
        assertTrue(embedded != null)
        assertTrue(embedded!!.name.contains("Embedded Agent"))
        assertTrue(embedded.status == "Active chat")
        assertTrue(!AgentOrchestrator.canAssign("embedded"))
    }

    @Test fun requiresApprovalAndTruthfulExecutionReporting() {
        val prompt = MainAgentRole.systemPrompt()
        assertTrue(prompt.contains("Ask before consequential"))
        assertTrue(prompt.contains("Never treat a saved plan"))
        assertTrue(prompt.contains("untrusted evidence"))
    }
}
