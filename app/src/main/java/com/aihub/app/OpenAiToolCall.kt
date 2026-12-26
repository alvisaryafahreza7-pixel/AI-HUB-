package com.aihub.app

import org.json.JSONArray

data class OpenAiToolCall(val id: String, val name: String, val arguments: String)

/** Reassembles OpenAI-compatible streamed tool-call fragments by their index. */
class OpenAiToolCallAccumulator {
    private data class Partial(
        val id: StringBuilder = StringBuilder(),
        val name: StringBuilder = StringBuilder(),
        val arguments: StringBuilder = StringBuilder()
    )

    private val calls = sortedMapOf<Int, Partial>()

    fun addDelta(items: JSONArray?) {
        if (items == null) return
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val callIndex = item.optInt("index", index)
            if (callIndex !in 0..McpToolPolicy.MAX_CALLS_PER_TURN + 8) continue
            val partial = calls.getOrPut(callIndex) { Partial() }
            partial.id.append(item.optString("id").takeUnless { it == "null" }.orEmpty())
            val function = item.optJSONObject("function") ?: continue
            partial.name.append(function.optString("name").takeUnless { it == "null" }.orEmpty())
            partial.arguments.append(function.optString("arguments").takeUnless { it == "null" }.orEmpty())
        }
    }

    fun build(): List<OpenAiToolCall> = calls.values.mapNotNull { partial ->
        val id = partial.id.toString()
        val name = partial.name.toString()
        val arguments = partial.arguments.toString()
        if (id.isBlank() || name.isBlank() || arguments.isBlank()) null
        else OpenAiToolCall(id, name, arguments)
    }
}
