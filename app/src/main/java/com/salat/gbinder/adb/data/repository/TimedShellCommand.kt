package com.salat.gbinder.adb.data.repository

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeout

internal object TimedShellCommand {
    suspend fun <T> run(timeoutMs: Long, abort: () -> Unit, command: () -> T): T =
        withTimeout(timeoutMs) {
            coroutineScope {
                val guard = AbortGuard(abort)
                val cancellation = launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        awaitCancellation()
                    } finally {
                        guard.abortIfRunning()
                    }
                }
                try {
                    runInterruptible(Dispatchers.IO, command).also { guard.finish() }
                } finally {
                    cancellation.cancel()
                }
            }
        }

    private class AbortGuard(private val abort: () -> Unit) {
        private var running = true

        @Synchronized
        fun abortIfRunning() {
            if (running) {
                running = false
                runCatching(abort)
            }
        }

        @Synchronized
        fun finish() {
            running = false
        }
    }
}
