package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class AgentTaskPolicyTest {
    @Test fun approvalDoesNotMarkTaskComplete() {
        assertTrue(AgentTaskPolicy.canTransition("Draft", "Approved"))
        assertFalse(AgentTaskPolicy.canTransition("Approved", "Completed"))
        assertFalse(AgentTaskPolicy.canTransition("Draft", "Completed"))
    }

    @Test fun onlyRuntimeCanCompleteAnInProgressTask() {
        assertTrue(AgentTaskPolicy.canTransition("Approved", "In progress"))
        assertTrue(AgentTaskPolicy.canTransition("In progress", "Completed"))
        assertFalse(AgentTaskPolicy.canTransition("Approved", "Completed"))
    }

    @Test fun failedTasksCanBeReapprovedAndAnyActiveTaskCanBeCancelled() {
        assertTrue(AgentTaskPolicy.canTransition("Failed", "Approved"))
        assertTrue(AgentTaskPolicy.canTransition("Draft", "Cancelled"))
        assertTrue(AgentTaskPolicy.canTransition("Approved", "Cancelled"))
        assertTrue(AgentTaskPolicy.canTransition("In progress", "Cancelled"))
    }
}