package com.aihub.app

/** Deterministic execution core. Concrete adapters must enforce app permissions. */
enum class AgentStepKind { LOCAL_READ, MCP_READ, DEVICE_ACTION, EXTERNAL_WRITE, UNKNOWN }
enum class AgentStepStatus { PENDING, RUNNING, SUCCEEDED, FAILED, BLOCKED, CANCELLED }
enum class AgentRunStatus { COMPLETED, FAILED, BLOCKED, CANCELLED }

data class AgentPlanStep(
    val id: String,
    val title: String,
    val kind: AgentStepKind,
    val requiresApproval: Boolean = false,
    val maxAttempts: Int = 1,
    val toolName: String? = null,
    val argumentsJson: String = "{}"
)
data class AgentStepResult(
    val stepId: String,
    val status: AgentStepStatus,
    val output: String = "",
    val error: String? = null,
    val attempts: Int = 0
)
data class AgentRunResult(val status: AgentRunStatus, val steps: List<AgentStepResult>, val summary: String)
fun interface AgentStepExecutor { fun execute(step: AgentPlanStep): String }

class AgentTaskRuntime(
    private val executor: AgentStepExecutor,
    private val outputLimit: Int = 4_000,
    private val maxSteps: Int = 20
) {
    fun run(
        plan: List<AgentPlanStep>,
        approvedStepIds: Set<String> = emptySet(),
        isCancelled: () -> Boolean = { false }
    ): AgentRunResult {
        require(plan.size <= maxSteps) { "Plan exceeds the $maxSteps-step execution limit." }
        require(plan.map { it.id }.distinct().size == plan.size) { "Step IDs must be unique." }
        require(plan.all { it.id.isNotBlank() && it.title.isNotBlank() }) { "Every step needs an ID and title." }
        val results = mutableListOf<AgentStepResult>()
        for (step in plan) {
            if (isCancelled()) {
                results += AgentStepResult(step.id, AgentStepStatus.CANCELLED)
                return AgentRunResult(AgentRunStatus.CANCELLED, results, "Execution cancelled by the caller.")
            }
            if (step.kind !in setOf(AgentStepKind.LOCAL_READ, AgentStepKind.MCP_READ)) {
                results += AgentStepResult(step.id, AgentStepStatus.BLOCKED, error = "No automatic adapter exists for this action type.")
                return AgentRunResult(AgentRunStatus.BLOCKED, results, "Execution stopped: unsupported or consequential action.")
            }
            if (step.requiresApproval && step.id !in approvedStepIds) {
                results += AgentStepResult(step.id, AgentStepStatus.BLOCKED, error = "User approval is required.")
                return AgentRunResult(AgentRunStatus.BLOCKED, results, "Execution stopped: approval is required.")
            }
            val allowedAttempts = step.maxAttempts.coerceIn(1, 2)
            var attempts = 0
            var output: String? = null
            var lastError: String? = null
            while (attempts < allowedAttempts && output == null) {
                if (isCancelled()) {
                    results += AgentStepResult(step.id, AgentStepStatus.CANCELLED, attempts = attempts)
                    return AgentRunResult(AgentRunStatus.CANCELLED, results, "Execution cancelled by the caller.")
                }
                attempts++
                try { output = executor.execute(step).take(outputLimit) }
                catch (e: Exception) { lastError = (e.message ?: e.javaClass.simpleName).take(240) }
            }
            if (output != null) results += AgentStepResult(step.id, AgentStepStatus.SUCCEEDED, output, attempts = attempts)
            else {
                results += AgentStepResult(step.id, AgentStepStatus.FAILED, error = lastError ?: "Step failed.", attempts = attempts)
                return AgentRunResult(AgentRunStatus.FAILED, results, "Execution stopped after a step failed.")
            }
        }
        return AgentRunResult(AgentRunStatus.COMPLETED, results, "All " + results.size + " steps completed.")
    }
}
