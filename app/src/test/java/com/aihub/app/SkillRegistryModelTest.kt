package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SkillRegistryModelTest {
    @Test
    fun permissionLabelsAreExplicitAndStable() {
        val skill = SkillRecord("mcp-read", "MCP Read Tools", "Read approved data", "MCP read-only", false)
        assertEquals("MCP read-only", skill.permission)
        assertEquals(false, skill.enabled)
    }
}
