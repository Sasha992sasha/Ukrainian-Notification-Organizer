package dev.ukorganizer.root

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class RootManager(
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    private val processFactory: (List<String>) -> Process = { command -> ProcessBuilder(command).start() }
) : AutoCloseable {
    data class Result(val stdout: String, val stderr: String, val exitCode: Int, val timedOut: Boolean = false)
    enum class Status { NOT_CHECKED, CHECKING, GRANTED, DENIED, UNAVAILABLE, ERROR }

    private val executor = Executors.newCachedThreadPool { r -> Thread(r, "UkOrganizer-Root") }

    fun execute(arguments: List<String>): Result {
        require(arguments.isNotEmpty()) { "Command must not be empty" }
        val command = listOf("su", "-c", arguments.joinToString(" ", transform = ::shellQuote))
        val process = try { processFactory(command) } catch (e: Exception) {
            return Result("", e.message.orEmpty(), -1)
        }
        val out = executor.submit<String> { process.inputStream.bufferedReader().use(BufferedReader::readText) }
        val err = executor.submit<String> { process.errorStream.bufferedReader().use(BufferedReader::readText) }
        return try {
            if (!process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                process.destroy(); if (!process.waitFor(200, TimeUnit.MILLISECONDS)) process.destroyForcibly()
                Result(readQuickly(out), readQuickly(err), -1, timedOut = true)
            } else Result(out.get(), err.get(), process.exitValue())
        } catch (e: Exception) {
            process.destroyForcibly(); Result(readQuickly(out), readQuickly(err).ifBlank { e.message.orEmpty() }, -1)
        }
    }

    private fun readQuickly(future: java.util.concurrent.Future<String>): String = try {
        future.get(200, TimeUnit.MILLISECONDS)
    } catch (_: TimeoutException) { "" } catch (_: Exception) { "" }

    fun checkRoot(): Result = execute(listOf("id"))
    fun isUidZero(result: Result): Boolean = result.exitCode == 0 && !result.timedOut && Regex("(^|\\s)uid=0(?:\\(|\\s|$)").containsMatchIn(result.stdout)

    override fun close() { executor.shutdownNow() }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000L
        private fun shellQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"
    }
}
