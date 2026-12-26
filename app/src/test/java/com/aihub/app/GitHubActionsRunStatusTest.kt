package com.aihub.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubActionsRunStatusTest {
    @Test fun parsesInProgressRun() {
        val run = GitHubWorkflowRun.fromJson(JSONObject()
            .put("id", 123)
            .put("name", "Android CI")
            .put("status", "in_progress")
            .put("conclusion", JSONObject.NULL)
            .put("head_branch", "main")
            .put("html_url", "https://github.com/example/repo/actions/runs/123")
            .put("created_at", "2026-12-26T07:00:00Z"))

        assertEquals(123L, run.id)
        assertEquals("in_progress", run.displayState())
        assertNull(run.conclusion)
    }

    @Test fun completedRunDisplaysConclusion() {
        val run = GitHubWorkflowRun.fromJson(JSONObject()
            .put("id", 124)
            .put("status", "completed")
            .put("conclusion", "success")
            .put("html_url", "https://github.com/example/repo/actions/runs/124"))

        assertEquals("success", run.displayState())
    }

    @Test fun rejectsUnexpectedRunUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubWorkflowRun.fromJson(JSONObject()
                .put("id", 125)
                .put("status", "completed")
                .put("html_url", "https://evil.example/run"))
        }
    }

    @Test fun rejectsUnknownStatus() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubWorkflowRun.fromJson(JSONObject()
                .put("id", 126)
                .put("status", "invented")
                .put("html_url", "https://github.com/example/repo/actions/runs/126"))
        }
    }
}
