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
        assertTrue(AgentOrchestrator.defaultProfiles.size == 7)
        assertTrue(AgentOrchestrator.defaultProfiles.first().id == "main")
        assertTrue(AgentOrchestrator.defaultProfiles.filter { it.id != "main" }.all {
            it.status == "Not connected" || it.status == "Unverified"
        })
    }

    @Test
    fun taskBoardAllowsOnlySafeManualStatusTransitions() {
        assertTrue(AgentTaskPolicy.canTransition("Draft", "Approved"))
        assertTrue(AgentTaskPolicy.canTransition("Approved", "Completed"))
        assertTrue(AgentTaskPolicy.canTransition("Draft", "Cancelled"))
        assertTrue(!AgentTaskPolicy.canTransition("Draft", "Completed"))
        assertTrue(!AgentTaskPolicy.canTransition("Completed", "Approved"))
    }

}
