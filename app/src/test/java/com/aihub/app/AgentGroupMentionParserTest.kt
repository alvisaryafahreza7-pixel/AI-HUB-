package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AgentGroupMentionParserTest {
    @Test fun extractsUniqueAgentMentionsInOrder() {
        assertEquals(listOf("coding", "research"), AgentGroupMentionParser.ids("Please ask @Coding then @research and @coding again"))
    }

    @Test fun ignoresOrdinaryEmailLikeAndLongMentions() {
        assertEquals(emptyList<String>(), AgentGroupMentionParser.ids("name@example.com @this-agent-name-is-far-too-long-to-be-valid-123456789"))
    }

    @Test fun boundsMentionCount() {
        val text = (1..12).joinToString(" ") { "@agent$it" }
        assertEquals(8, AgentGroupMentionParser.ids(text).size)
    }
}
