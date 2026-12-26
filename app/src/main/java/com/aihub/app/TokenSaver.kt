package com.aihub.app

/** Conservative local token-saving transforms. Original text remains in the archive. */
object TokenSaver {
    fun optimizeInput(input: String): String {
        val normalized = input
            .replace("\r\n", "\n")
            .replace(Regex("[\t ]+"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
        val output = mutableListOf<String>()
        for (line in normalized.lines()) {
            if (line.isNotBlank() && output.lastOrNull() == line) continue
            output.add(line)
        }
        return output.joinToString("\n").trim()
    }

    val outputDirective: String =
        "Respond efficiently: avoid repeating established information; match answer length to task complexity; " +
        "preserve essential reasoning, constraints, steps, code, and safety details. Do not omit required information. " +
        "When tools are available, select relevant tools, avoid duplicate calls, and preserve facts from tool results."
}
