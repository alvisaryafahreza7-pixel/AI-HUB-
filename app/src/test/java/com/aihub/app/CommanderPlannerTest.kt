package com.aihub.app

import org.junit.Assert.assertTrue
import org.junit.Test

class CommanderPlannerTest {
    @Test
    fun draftIncludesApprovalAndVerificationSafeguards() {
        val plan = CommanderPlanner.draft("Prepare a project report")
        assertTrue(plan.contains("approval"))
        assertTrue(plan.contains("Verify"))
    }
}
