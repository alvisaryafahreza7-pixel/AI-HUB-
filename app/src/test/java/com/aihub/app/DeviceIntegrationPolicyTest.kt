package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceIntegrationPolicyTest {
    @Test fun readOnlyDiagnosticRequiresKnownActionAndExplicitApproval() {
        assertEquals(
            "The user must explicitly approve this device action.",
            DeviceIntegrationPolicy.authorizeReadOnlyDiagnostic(
                DeviceIntegrationPolicy.SHIZUKU_IDENTITY_CHECK,
                false
            )
        )
        assertNull(
            DeviceIntegrationPolicy.authorizeReadOnlyDiagnostic(
                DeviceIntegrationPolicy.SHIZUKU_IDENTITY_CHECK,
                true
            )
        )
        assertEquals(
            "This device action is not in the approved allowlist.",
            DeviceIntegrationPolicy.authorizeReadOnlyDiagnostic("shell.exec", true)
        )
    }

    @Test fun devicePolicyMutationRequiresScopeAndStillRemainsDisabled() {
        assertEquals(
            "A separate user confirmation is required for device-policy changes.",
            DeviceIntegrationPolicy.authorizeDevicePolicyMutation("lock-task", setOf("lock-task"), false)
        )
        assertEquals(
            "The required Dhizuku delegated scope is not granted.",
            DeviceIntegrationPolicy.authorizeDevicePolicyMutation("lock-task", emptySet(), true)
        )
        assertEquals(
            "Device-policy mutations are disabled until a reviewed, action-specific confirmation flow is implemented.",
            DeviceIntegrationPolicy.authorizeDevicePolicyMutation("lock-task", setOf("lock-task"), true)
        )
    }
}
