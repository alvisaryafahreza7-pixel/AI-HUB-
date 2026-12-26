package com.aihub.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubActionsPolicyTest {
    @Test fun acceptsValidDispatchOnlyWhenTokenExists() {
        assertTrue(GitHubActionsPolicy.mayDispatch("owner/repo", "android-ci.yml", "main", true))
        assertFalse(GitHubActionsPolicy.mayDispatch("owner/repo", "android-ci.yml", "main", false))
    }

    @Test fun rejectsMalformedRepositoryWorkflowAndBranch() {
        assertFalse(GitHubActionsPolicy.mayDispatch("https://github.com/owner/repo", "android-ci.yml", "main", true))
        assertFalse(GitHubActionsPolicy.mayDispatch("owner/repo", "../other.yml", "main", true))
        assertFalse(GitHubActionsPolicy.mayDispatch("owner/repo", "android-ci.yml", "main;curl", true))
    }
}
