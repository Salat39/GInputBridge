package com.salat.gbinder.components

internal class KaraokeFocusController(
    private val send: (Boolean) -> Unit,
    private val schedule: (Long, () -> Unit) -> CancelTask,
    private val log: (String) -> Unit,
    private val maxAttempts: Int = 3,
    private val retryDelay: Long = 2_000L,
) {
    fun interface CancelTask {
        fun cancel()
    }

    private var enabled = false
    private var ready = false
    private var eligible = false
    private var source = "unknown"
    private var generation = 0L
    private var requestId = 0L
    private var requested = false
    private var releasePending = false
    private var lastSent: Boolean? = null
    private var activeTarget: Boolean? = null
    private var delayed: CancelTask? = null

    @Synchronized
    fun setEnabled(value: Boolean) {
        if (enabled != value) {
            enabled = value
            cancelRetry()
            requested = false
            lastSent = null
            releasePending = !value
            trace("preference_changed")
        }
        reconcile("preference")
    }

    @Synchronized
    fun onServiceReady(sourceEligible: Boolean, sourceName: String) {
        val changed = !ready || eligible != sourceEligible || source != sourceName
        ready = true
        eligible = sourceEligible
        source = sourceName
        if (changed) trace("service_ready eligible=$eligible")
        reconcile("service_ready")
    }

    @Synchronized
    fun onServiceLost() {
        generation++
        cancelRetry()
        ready = false
        eligible = false
        requested = false
        lastSent = null
        source = "unknown"
        trace("service_lost")
    }

    @Synchronized
    fun onSourceChanged(sourceEligible: Boolean, sourceName: String) {
        val changed = eligible != sourceEligible || source != sourceName
        eligible = sourceEligible
        source = sourceName
        if (changed) trace("source_changed eligible=$eligible")
        reconcile("source_changed")
    }

    @Synchronized
    fun onSourceRequested(sourceEligible: Boolean, sourceName: String) {
        if (ready && enabled && sourceEligible) {
            requested = true
            reconcile("source_requested:$sourceName")
        }
    }

    private fun reconcile(reason: String) {
        if (!ready) return
        if (!enabled) {
            if (releasePending) start(false, reason)
            return
        }
        if (eligible) requested = true
        if (requested && lastSent != true) start(true, reason)
    }

    private fun start(target: Boolean, reason: String) {
        if (activeTarget == target) return
        cancelRetry()
        activeTarget = target
        attempt(target, requestId, 1, reason)
    }

    @Synchronized
    private fun attempt(target: Boolean, id: Long, number: Int, reason: String) {
        if (id != requestId || activeTarget != target || !ready || enabled != target) return
        try {
            send(target)
        } catch (error: Exception) {
            trace(
                "failed reason=$reason target=$target attempt=$number/$maxAttempts " +
                    "error=${error.javaClass.simpleName}:${error.message}"
            )
            if (number < maxAttempts) {
                delayed = schedule(retryDelay) { attempt(target, id, number + 1, reason) }
            } else {
                activeTarget = null
                delayed = null
                trace("exhausted reason=$reason target=$target")
            }
            return
        }
        lastSent = target
        if (!target) releasePending = false
        activeTarget = null
        delayed = null
        trace("sent reason=$reason target=$target attempt=$number/$maxAttempts (no ACK)")
    }

    private fun cancelRetry() {
        requestId++
        delayed?.cancel()
        delayed = null
        activeTarget = null
    }

    private fun trace(message: String) {
        log("[KaraokeFocus] generation=$generation source=$source enabled=$enabled $message")
    }
}
