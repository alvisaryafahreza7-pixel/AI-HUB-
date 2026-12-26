package com.aihub.app

import org.junit.Assert.assertTrue
import org.junit.Test

class AgentOrchestratorTest {
    @Test
    fun policyKeepsUserApprovalAndMainAgentOwnership() {
        assertTrue(AgentOrchestrator.policySummary.contains("Main Agent"))
        assertTrue(AgentOrchestrator.policySummary.contains("approval"))
    }
}
