package com.aihub.app

/**
 * Shared policy boundary for device integrations used by the Main Agent.
 * Only fixed, read-only diagnostics are currently executable. Mutating DPM
 * actions stay blocked until a dedicated, user-facing confirmation flow exists.
 */
object DeviceIntegrationPolicy {
    const val SHIZUKU_IDENTITY_CHECK = "shizuku.identity"
    const val TERMUX_IDENTITY_CHECK = "termux.identity"
    const val DHIZUKU_OWNER_STATUS = "dhizuku.owner_status"

    private val readOnlyActions = setOf(
        SHIZUKU_IDENTITY_CHECK,
        TERMUX_IDENTITY_CHECK,
        DHIZUKU_OWNER_STATUS
    )

    fun authorizeReadOnlyDiagnostic(actionId: String, explicitlyApproved: Boolean): String? {
        if (actionId !in readOnlyActions) return "This device action is not in the approved allowlist."
        if (!explicitlyApproved) return "The user must explicitly approve this device action."
        return null
    }

    fun authorizeDevicePolicyMutation(
        requiredScope: String,
        delegatedScopes: Set<String>,
        explicitlyApproved: Boolean
    ): String? {
        if (!explicitlyApproved) return "A separate user confirmation is required for device-policy changes."
        if (requiredScope.isBlank() || requiredScope !in delegatedScopes) {
            return "The required Dhizuku delegated scope is not granted."
        }
        return "Device-policy mutations are disabled until a reviewed, action-specific confirmation flow is implemented."
    }
}
