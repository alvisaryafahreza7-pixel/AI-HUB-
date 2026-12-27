package com.aihub.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class A2AClientTest {
    @Test fun permitsHttpsAndLocalhostOnly() {
        assertEquals("https://agent.example/a2a", A2AClient.normalizeHttpsUrl("https://agent.example/a2a"))
        assertEquals("http://127.0.0.1:9000/card", A2AClient.normalizeHttpsUrl("http://127.0.0.1:9000/card"))
        assertNull(A2AClient.normalizeHttpsUrl("http://agent.example/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("file:///tmp/card"))
        assertNull(A2AClient.normalizeHttpsUrl("https://user:pass@agent.example/card"))
        assertNull(A2AClient.normalizeHttpsUrl("https://agent.example/card?token=x"))
        assertNull(A2AClient.normalizeHttpsUrl("https://10.0.0.8/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://192.168.1.20/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://172.16.0.5/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://169.254.1.2/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://127.1/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://printer.local/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://agent.internal/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://localhost/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://[::1]/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://[fc00::1]/a2a"))
        assertNull(A2AClient.normalizeHttpsUrl("https://[fe80::1]/a2a"))
    }

    @Test fun parsesOnlySupportedJsonRpcProtocolAndBoundsSkills() {
        val card = JSONObject("""{
            "name":"Research Agent",
            "description":"Finds public documentation.",
            "supportedInterfaces":[
                {"url":"https://agent.example/v0","protocolBinding":"JSONRPC","protocolVersion":"0.3"},
                {"url":"https://agent.example/v1","protocolBinding":"JSONRPC","protocolVersion":"1.0"}
            ],
            "capabilities":{"streaming":true},
            "skills":[{"id":"research","name":"Research","description":"Search docs"}]
        }""")
        val parsed = A2AClient.parseAgentCard(card)
        assertEquals("Research Agent", parsed.name)
        assertEquals("https://agent.example/v1", parsed.endpoint)
        assertTrue(parsed.supportsStreaming)
        assertEquals("Research", parsed.skills.single().name)
    }

    @Test fun rejectsCardsWithoutCompatibleInterface() {
        val card = JSONObject("""{"name":"Legacy","supportedInterfaces":[{"url":"https://agent.example/v0","protocolBinding":"JSONRPC","protocolVersion":"0.3"}]}""")
        assertThrows(IllegalArgumentException::class.java) { A2AClient.parseAgentCard(card) }
    }

    @Test fun buildsA2ASendMessageAndParsesTaskArtifact() {
        val request = A2AClient.buildSendRequest("Summarize this brief", "message-1")
        assertEquals("SendMessage", request.getString("method"))
        val message = request.getJSONObject("params").getJSONObject("message")
        assertEquals("ROLE_USER", message.getString("role"))
        assertEquals("message-1", message.getString("messageId"))
        assertEquals("Summarize this brief", message.getJSONArray("parts").getJSONObject(0).getString("text"))

        val response = JSONObject("""{
            "jsonrpc":"2.0","id":1,"result":{"task":{
                "id":"task-1",
                "status":{"state":"TASK_STATE_COMPLETED","message":{"parts":[{"text":"Done"}]}},
                "artifacts":[{"parts":[{"text":"Final report"}]}]
            }}
        }""")
        val parsed = A2AClient.parseSendResponse(response)
        assertEquals("task-1", parsed.taskId)
        assertEquals("TASK_STATE_COMPLETED", parsed.state)
        assertTrue(parsed.text.contains("Done"))
        assertTrue(parsed.text.contains("Final report"))
    }

    @Test fun rejectsOversizedTaskAndRemoteErrors() {
        assertThrows(IllegalArgumentException::class.java) {
            A2AClient.buildSendRequest("x".repeat(A2AClient.MAX_TASK_CHARS + 1))
        }
        val response = JSONObject("""{"jsonrpc":"2.0","id":1,"error":{"message":"Denied"}}""")
        assertThrows(IllegalArgumentException::class.java) { A2AClient.parseSendResponse(response) }
    }
}
