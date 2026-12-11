package com.salat.gbinder.components

import com.salat.gbinder.adb.data.entity.AdbCommandResult
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class DimActivityWatcher(
    apkPath: String,
    private val execute: suspend (String, Long) -> AdbCommandResult,
    private val nowMs: () -> Long,
    private val pause: suspend (Long) -> Unit,
    private val windowMs: Long = 60_000L,
    private val intervalMs: Long = 5_000L,
    private val commandTimeoutMs: Long = 5_000L,
) {
    companion object {
        private const val PROCESS = "com.autolink.diminteraction:key"
        private const val PROBE = "pidof $PROCESS"
        private val whitespace = Regex("\\s+")

        private fun shellQuote(value: String) = "'" + value.replace("'", "'\"'\"'") + "'"
    }

    private val clearCommand = "CLASSPATH=${shellQuote(apkPath)} /system/bin/app_process " +
        "/system/bin com.salat.gbinder.adb.DimActivityHelper"

    init {
        require(windowMs > 0 && intervalMs > 0 && commandTimeoutMs > 0)
    }

    suspend fun watch() {
        val started = nowMs()
        fun remaining() = (windowMs - (nowMs() - started)).coerceAtLeast(0)
        suspend fun command(text: String): AdbCommandResult {
            currentCoroutineContext().ensureActive()
            val budget = remaining()
            if (budget == 0L) return AdbCommandResult(AdbCommandResult.EXIT_TIMEOUT, "window expired")
            return execute(text, minOf(commandTimeoutMs, budget))
        }
        while (remaining() > 0) {
            val probe = command(PROBE)
            currentCoroutineContext().ensureActive()
            val text = probe.output.trim()
            val tokens = text.split(whitespace)
            val pids = tokens.mapNotNull { it.toIntOrNull()?.takeIf { n -> n > 0 } }
            if (probe.exitCode == 0 && text.isNotEmpty() && pids.size == tokens.size) {
                if (remaining() == 0L) break
                command(clearCommand)
                currentCoroutineContext().ensureActive()
            }
            val wait = minOf(intervalMs, remaining())
            if (wait > 0) pause(wait)
        }
    }
}
