package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class CloudIntegrationCoreTest {
    @Test fun registryContainsRequiredIntegrationFamilies() {
        assertNotNull(CloudProviderRegistry.find("composio"))
        assertNotNull(CloudProviderRegistry.find("cloudflare"))
        assertNotNull(CloudProviderRegistry.find("google_cloud_run"))
        assertNotNull(CloudProviderRegistry.find("aws"))
        assertNotNull(CloudProviderRegistry.find("github_actions"))
        assertNotNull(CloudProviderRegistry.find("google_drive"))
        assertNotNull(CloudProviderRegistry.find("supabase"))
        assertNotNull(CloudProviderRegistry.find("firebase"))
        assertNotNull(CloudProviderRegistry.find("remote_mcp"))
    }

    @Test fun paidTaskCannotRunWithoutExplicitApproval() {
        val task = CloudTask("1", "cloudflare", "deploy", CloudTaskState.QUEUED, 1L, true, false)
        assertFalse(task.mayExecute())
        assertFalse(CloudExecutionPolicy.canStart(task, true))
    }

    @Test fun approvedTaskStillRequiresCredential() {
        val task = CloudTask("1", "cloudflare", "deploy", CloudTaskState.QUEUED, 1L, true, true)
        assertTrue(task.mayExecute())
        assertFalse(CloudExecutionPolicy.canStart(task, false))
        assertTrue(CloudExecutionPolicy.canStart(task, true))
    }

    @Test fun terminalTaskCannotExecuteAgain() {
        val task = CloudTask("1", "composio", "read", CloudTaskState.SUCCEEDED, 1L, false, false)
        assertFalse(task.mayExecute())
    }
}
