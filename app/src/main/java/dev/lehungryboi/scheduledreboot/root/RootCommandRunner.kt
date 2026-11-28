package dev.lehungryboi.scheduledreboot.root

import dev.lehungryboi.scheduledreboot.schedule.RebootExecutionResult
import java.util.concurrent.TimeUnit

object RootCommandRunner {
    fun checkRoot(): RebootExecutionResult = execute("id -u", 15_000L).let { result ->
        val isRoot = result.success && result.output.lineSequence().any { it.trim() == "0" }
        RebootExecutionResult(isRoot, result.output.ifBlank { if (isRoot) "uid=0" else "Root not granted" })
    }

    fun reboot(): RebootExecutionResult =
        execute("reboot", 12_000L).let { result ->
            if (result.success) RebootExecutionResult(true, "Root reboot command completed") else result
        }

    private fun execute(command: String, timeoutMs: Long): RebootExecutionResult {
        val process = try {
            ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
        } catch (error: Exception) {
            return RebootExecutionResult(false, "Unable to start su: ${error.message}")
        }

        return try {
            val completed = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!completed) {
                process.destroyForcibly()
                RebootExecutionResult(false, "su command timed out; check root-manager authorization")
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText().trim() }
                RebootExecutionResult(process.exitValue() == 0, output.ifBlank { "su exit code: ${process.exitValue()}" })
            }
        } catch (error: Exception) {
            process.destroyForcibly()
            RebootExecutionResult(false, "su execution failed: ${error.message}")
        }
    }
}
