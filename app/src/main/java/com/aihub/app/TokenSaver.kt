package com.aihub.app

/** Conservative local token-saving transforms. Original text remains in the archive. */
object TokenSaver {
    fun optimizeInput(input: String): String {
        val normalizedNewlines = input.replace("\r\n", "\n").replace('\r', '\n')
        val output = mutableListOf<String>()
        var inCodeFence = false
        var fenceMarker = ""

        for (line in normalizedNewlines.split('\n')) {
            val trimmed = line.trimStart()
            val marker = when {
                trimmed.startsWith("```") -> "```"
                trimmed.startsWith("~~~") -> "~~~"
                else -> ""
            }

            if (marker.isNotEmpty()) {
                output.add(line)
                if (!inCodeFence) {
                    inCodeFence = true
                    fenceMarker = marker
                } else if (marker == fenceMarker) {
                    inCodeFence = false
                    fenceMarker = ""
                }
                continue
            }

            if (inCodeFence) {
                output.add(line)
                continue
            }

            if (line.isBlank()) {
                if (output.takeLast(2).count { it.isBlank() } < 2) output.add("")
                continue
            }

            // Keep Markdown indentation; normalize repeated spacing only in prose.
            val indentation = line.takeWhile { it == ' ' || it == '\t' }
            val content = line.drop(indentation.length)
                .replace(Regex("[\\t ]+"), " ")
                .trimEnd()
            val cleaned = indentation + content

            // Only collapse exact adjacent prose duplicates, never indented/code lines.
            if (indentation.isEmpty() && output.lastOrNull() == cleaned) continue
            output.add(cleaned)
        }
        val firstContent = output.indexOfFirst { it.isNotBlank() }
        val lastContent = output.indexOfLast { it.isNotBlank() }
        if (firstContent < 0 || lastContent < firstContent) return ""
        return output.subList(firstContent, lastContent + 1).joinToString("\\n")
    }

    val outputDirective: String =
        "Respond efficiently: avoid repeating established information; match answer length to task complexity; " +
        "preserve essential reasoning, constraints, steps, code, and safety details. Do not omit required information. " +
        "When tools are available, select relevant tools, avoid duplicate calls, and preserve facts from tool results."
}
