package dev.lehungryboi.scheduledreboot.root

import java.util.concurrent.TimeUnit

data class RootCommandResult(
    val success: Boolean,
    val output: String
)

object RootCommandRunner {
    fun checkRoot(): RootCommandResult = execute("id -u", 15_000L).let { result ->
        val isRoot = result.success && result.output.lineSequence().any { it.trim() == "0" }
        RootCommandResult(isRoot, result.output.ifBlank { if (isRoot) "uid=0" else "Root not granted" })
    }

    fun reboot(): RootCommandResult =
        execute("reboot", 12_000L).let { result ->
            if (result.success) RootCommandResult(true, "Root reboot command completed") else result
        }

    private fun execute(command: String, timeoutMs: Long): RootCommandResult {
        val process = try {
            ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
        } catch (error: Exception) {
            return RootCommandResult(false, "Unable to start su: ${error.message}")
        }

        return try {
            val completed = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!completed) {
                process.destroyForcibly()
                RootCommandResult(false, "su command timed out; check root-manager authorization")
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText().trim() }
                RootCommandResult(process.exitValue() == 0, output.ifBlank { "su exit code: ${process.exitValue()}" })
            }
        } catch (error: Exception) {
            process.destroyForcibly()
            RootCommandResult(false, "su execution failed: ${error.message}")
        }
    }
}
