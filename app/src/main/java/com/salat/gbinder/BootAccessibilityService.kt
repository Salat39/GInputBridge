package com.salat.gbinder

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Build
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.salat.gbinder.features.launcher.YANDEX_NAVI_PACKAGE
import com.salat.gbinder.repository.AccessibilityRepository
import com.salat.gbinder.repository.LogRepository
import com.salat.gbinder.statekeeper.domain.entity.AccessibilityServiceSignal
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

private val navigatorMicrophoneIds = listOf(
    "$YANDEX_NAVI_PACKAGE:id/guidance_open_voice_search",
    "$YANDEX_NAVI_PACKAGE:id/navi_service_open_voice_search"
)

@AndroidEntryPoint
class BootAccessibilityService : AccessibilityService() {
    private val handler = CoroutineExceptionHandler { _, e -> Timber.e(e) }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + handler)

    private val stateChangeFlow = MutableSharedFlow<Pair<Int, String>>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    @Inject
    lateinit var accessibility: AccessibilityRepository

    @Inject
    lateinit var logs: LogRepository

    override fun onCreate() {
        super.onCreate()
        logs.deepLog("[AS] Created")

        serviceScope.launch(Dispatchers.Main) {
            stateChangeFlow
                //.debounce(150)
                .collect { (id, pkg) -> collectWindows(id, pkg) }
        }
        serviceScope.launch(Dispatchers.IO) {
            accessibility.actionSignalsFlow.collect {
                when (it) {
                    AccessibilityServiceSignal.GoHome -> goHome()

                    AccessibilityServiceSignal.GoBack -> goBack()

                    AccessibilityServiceSignal.ActivateNavigatorAlice -> activateNavigatorAlice()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        configureAccessibilityService()
        accessibility.setCanAccessibility(true)
        logs.deepLog("[AS] Connected")
    }

    // Debug builds only - the "/" key on any screen fires the test key bind
    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!BuildConfig.DEBUG || event.keyCode != KeyEvent.KEYCODE_SLASH) return false
        if (event.action == KeyEvent.ACTION_DOWN) (application as App).debugTriggerTestBind()
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val windowId = event.windowId
            val packageName = event.packageName?.toString() ?: return
            stateChangeFlow.tryEmit(windowId to packageName)
        }
    }

    private fun collectWindows(windowId: Int, pkg: String) {
        val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
        if (!pm.isInteractive) return

        // Access on main is allowed, but be careful to recycle window infos
        val list = windows // snapshot
        var matchedTypeApp = false

        // We must always recycle all window infos we touch
        try {
            for (w in list) {
                if (w.id == windowId) {
                    matchedTypeApp = (w.type == AccessibilityWindowInfo.TYPE_APPLICATION)
                }
            }
        } catch (e: Exception) {
            Timber.e(e)
            return
        } finally {
            try {
                for (w in list) {
                    try {
                        w.recycle()
                    } catch (_: Throwable) {
                    }
                }
            } catch (_: Throwable) {
            }
        }

        if (!matchedTypeApp) return
        try {
            accessibility.setVisibleApp(pkg, packageName == pkg)
        } catch (t: Throwable) {
            Timber.w(t)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        accessibility.setCanAccessibility(false)
        serviceScope.cancel()
    }

    // Performs system-wide "Home" action to return user to the launcher
    private suspend fun goHome() = withContext(Dispatchers.Main) {
        runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
    }

    // Performs system-wide "Back" action
    private suspend fun goBack() = withContext(Dispatchers.Main) {
        runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
    }

    private fun activateNavigatorAlice() {
        runCatching {
            val snapshot = windows
            try {
                for (window in snapshot) {
                    if (window.type != AccessibilityWindowInfo.TYPE_APPLICATION) continue
                    val root = window.root ?: continue
                    try {
                        if (root.packageName == YANDEX_NAVI_PACKAGE && clickNavigatorMicrophone(root)) return
                    } finally {
                        root.recycleIfNeeded()
                    }
                }
            } finally {
                snapshot.forEach { it.recycle() }
            }
        }.onFailure { Timber.w(it) }
    }

    private fun clickNavigatorMicrophone(root: AccessibilityNodeInfo): Boolean {
        for (id in navigatorMicrophoneIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            try {
                val button = nodes.firstOrNull {
                    it.packageName == YANDEX_NAVI_PACKAGE && it.isVisibleToUser && it.isEnabled && it.isClickable
                } ?: continue
                return button.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            } finally {
                nodes.forEach { it.recycleIfNeeded() }
            }
        }
        return false
    }

    @Suppress("DEPRECATION")
    private fun AccessibilityNodeInfo.recycleIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) recycle()
    }

    private fun configureAccessibilityService() {
        try {
            val info = AccessibilityServiceInfo().apply {
                eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                if (BuildConfig.DEBUG) flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
                feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
                notificationTimeout = 100
            }
            serviceInfo = info
        } catch (e: Exception) {
            Timber.e(e)
        }
    }
}
