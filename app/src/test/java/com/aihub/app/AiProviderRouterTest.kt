package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class AiProviderRouterTest {
    @Test fun acceptsHttpsAndLocalHttpOnly() {
        assertEquals("https://gateway.example/v1", AiProviderRouter.normalizeBaseUrl(" https://gateway.example/v1/ "))
        assertEquals("http://127.0.0.1:8080/v1", AiProviderRouter.normalizeBaseUrl("http://127.0.0.1:8080/v1"))
        assertNull(AiProviderRouter.normalizeBaseUrl("http://gateway.example/v1"))
        assertNull(AiProviderRouter.normalizeBaseUrl("file:///tmp/provider"))
    }

    @Test fun rejectsCredentialBearingOrAmbiguousUrls() {
        assertNull(AiProviderRouter.normalizeBaseUrl("https://user:pass@gateway.example/v1"))
        assertNull(AiProviderRouter.normalizeBaseUrl("https://gateway.example/v1?token=secret"))
        assertNull(AiProviderRouter.normalizeBaseUrl("https://gateway.example/v1#fragment"))
        assertNull(AiProviderRouter.normalizeBaseUrl("https://gateway.example/v1/chat/completions"))
        assertNull(AiProviderRouter.normalizeBaseUrl("x".repeat(AiProviderRouter.MAX_BASE_URL_CHARS + 1)))
    }

    @Test fun primaryIsPreferredAndFallbackIsBoundedAndDeduplicated() {
        val primary = AiProviderEndpoint("Primary", "https://one.example/v1", "key-one", "model-a")
        val fallback = AiProviderEndpoint("Fallback", "https://two.example/v1/", "key-two", "model-b")
        assertEquals(listOf("Primary", "Fallback"), AiProviderRouter.candidates(primary, fallback).map { it.name })
        assertEquals(1, AiProviderRouter.candidates(primary, primary.copy(name = "Duplicate")).size)
        assertEquals(listOf("Primary"), AiProviderRouter.candidates(primary, fallback.copy(apiKey = "")).map { it.name })
    }
}
