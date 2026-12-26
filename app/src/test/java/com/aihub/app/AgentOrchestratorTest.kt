package com.aihub.app

import org.junit.Assert.assertTrue
import org.junit.Test

class AgentOrchestratorTest {
    @Test
    fun policyKeepsUserApprovalAndMainAgentOwnership() {
        assertTrue(AgentOrchestrator.policySummary.contains("Main Agent"))
        assertTrue(AgentOrchestrator.policySummary.contains("approval"))
    }
    @Test
    fun registryListsMainAgentAndSixExternalCandidatesWithoutClaimingConnections() {
        assertTrue(AgentOrchestrator.defaultProfiles.size == 8)
        assertTrue(AgentOrchestrator.defaultProfiles.first().id == "chatgpt-commander")
        assertTrue(AgentOrchestrator.defaultProfiles.first().status == "External — not linked")
        assertTrue(AgentOrchestrator.defaultProfiles[1].id == "main")
        assertTrue(AgentOrchestrator.defaultProfiles.filter { it.id != "main" && it.id != "chatgpt-commander" }.all {
            it.status == "Not connected" || it.status == "Unverified"
        })
    }

    @Test
    fun onlyActiveOrConnectedAgentsCanReceiveTasks() {
        assertTrue(AgentOrchestrator.canAssign("main"))
        assertTrue(!AgentOrchestrator.canAssign("chatgpt-commander"))
        assertTrue(!AgentOrchestrator.canAssign("androidharness"))
        assertTrue(!AgentOrchestrator.canAssign("lyra"))
    }

    @Test
    fun taskBoardAllowsOnlySafeManualStatusTransitions() {
        assertTrue(AgentTaskPolicy.canTransition("Draft", "Approved"))
        assertTrue(AgentTaskPolicy.canTransition("Approved", "In progress"))
        assertTrue(AgentTaskPolicy.canTransition("In progress", "Completed"))
        assertTrue(AgentTaskPolicy.canTransition("In progress", "Blocked"))
        assertTrue(AgentTaskPolicy.canTransition("In progress", "Failed"))
        assertTrue(AgentTaskPolicy.canTransition("Blocked", "In progress"))
        assertTrue(AgentTaskPolicy.canTransition("Failed", "Approved"))
        assertTrue(AgentTaskPolicy.canTransition("Draft", "Cancelled"))
        assertTrue(!AgentTaskPolicy.canTransition("Draft", "Completed"))
        assertTrue(!AgentTaskPolicy.canTransition("Approved", "Completed"))
        assertTrue(!AgentTaskPolicy.canTransition("Completed", "Approved"))
        assertTrue(!AgentTaskPolicy.canTransition("Cancelled", "Approved"))
    }

}
