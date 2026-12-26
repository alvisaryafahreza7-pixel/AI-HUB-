package com.aihub.app

import org.junit.Assert.assertTrue
import org.junit.Test

class CommanderPlannerTest {
    @Test
    fun plansCanOnlyMoveFromDraftToApprovalOrCancellation() {
        assertTrue(CommanderPlanPolicy.canTransition("Draft", CommanderPlanPolicy.APPROVED))
        assertTrue(CommanderPlanPolicy.canTransition("Draft", "Cancelled"))
        assertTrue(!CommanderPlanPolicy.canTransition("Draft", "Completed"))
        assertTrue(!CommanderPlanPolicy.canTransition(CommanderPlanPolicy.APPROVED, "Completed"))
    }

    @Test
    fun draftIncludesApprovalAndVerificationSafeguards() {
        val plan = CommanderPlanner.draft("Prepare a project report")
        assertTrue(plan.contains("Goal: Prepare a project report"))
        assertTrue(plan.contains("approval"))
        assertTrue(plan.contains("Verify"))
    }
}
