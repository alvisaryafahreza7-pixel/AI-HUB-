package com.aihub.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubActionsArtifactTest {
    @Test fun parsesArtifactMetadata() {
        val artifact = GitHubWorkflowArtifact.fromJson(JSONObject()
            .put("id", 42)
            .put("name", "AI-Hub-debug")
            .put("size_in_bytes", 1024)
            .put("expired", false)
            .put("archive_download_url", "https://api.github.com/repos/example/repo/actions/artifacts/42/zip")
            .put("created_at", "2026-12-26T07:00:00Z"))
        assertEquals(42L, artifact.id)
        assertEquals("AI-Hub-debug", artifact.name)
        assertEquals(1024L, artifact.sizeInBytes)
        assertFalse(artifact.expired)
    }

    @Test fun rejectsNonGithubDownloadUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubWorkflowArtifact.fromJson(JSONObject()
                .put("id", 43).put("name", "bad").put("size_in_bytes", 10)
                .put("archive_download_url", "https://example.com/steal"))
        }
    }

    @Test fun rejectsNegativeSize() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubWorkflowArtifact.fromJson(JSONObject()
                .put("id", 44).put("name", "bad").put("size_in_bytes", -1)
                .put("archive_download_url", "https://api.github.com/artifacts/44"))
        }
    }

    @Test fun preservesExpiredFlag() {
        val artifact = GitHubWorkflowArtifact.fromJson(JSONObject()
            .put("id", 45).put("name", "old").put("size_in_bytes", 1)
            .put("expired", true)
            .put("archive_download_url", "https://api.github.com/artifacts/45"))
        assertTrue(artifact.expired)
    }
}
