package com.salat.gbinder.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.SystemClock
import androidx.annotation.MainThread
import com.autolink.adapterbinder.IHardKeyCallback
import com.autolink.adapterbinder.IHardKeyService
import com.geely.lib.oneosapi.input.KeyCode
import com.geely.lib.oneosapi.input.KeyCodeEvent
import com.salat.gbinder.entity.KeyBindAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.milliseconds

private const val INPUT_SERVICE_CANCEL = 2
internal const val PRESS_DISPATCH_DELAY_MS = 8L
private const val WHEEL_STEP_MS = 40L

internal object OverlayWheel {
    private class Target(val action: KeyBindAction, val isClosing: AtomicBoolean) {
        val steps = Channel<Int>(Channel.BUFFERED)
    }

    @Volatile
    private var targets = emptyList<Target>()

    fun onPress(resolveStep: (KeyBindAction) -> Int): Boolean {
        val target = targets.lastOrNull { !it.isClosing.get() } ?: return false
        target.steps.trySend(resolveStep(target.action))
        return true
    }

    @MainThread
    suspend fun collect(action: KeyBindAction, isClosing: AtomicBoolean, onStep: (Int) -> Unit) {
        val target = Target(action, isClosing)
        targets += target
        try {
            for (step in target.steps) {
                if (isClosing.get()) break
                onStep(step)
            }
        } finally {
            targets -= target
            target.steps.cancel()
        }
    }
}

internal fun Context.cancelWheelVolumeKey(code: Int) {
    val cancel = Intent("com.geely.inputservice.KEY_CODE")
        .setPackage("com.geely.inputservice")
        .addFlags(Intent.FLAG_RECEIVER_FOREGROUND or Intent.FLAG_RECEIVER_REGISTERED_ONLY)
        .putExtra("keycode", code)
        .putExtra("type", INPUT_SERVICE_CANCEL)
    runCatching { sendBroadcast(cancel) }.onFailure { Timber.w(it) }
}

private fun Context.hardKeyService() = callbackFlow<IBinder?> {
    val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            trySend(service)
        }

        override fun onServiceDisconnected(name: ComponentName) {
            trySend(null)
        }

        override fun onBindingDied(name: ComponentName) {
            close(IllegalStateException(name.className))
        }

        override fun onNullBinding(name: ComponentName) {
            close(IllegalStateException(name.className))
        }
    }

    val packageName = "com.autolink.hardkeyservice"
    val intent = Intent().setClassName(packageName, "$packageName.HardKeyAdapterService")
    if (!bindService(intent, connection, Context.BIND_AUTO_CREATE)) {
        close(IllegalStateException(packageName))
    }
    awaitClose {
        runCatching { unbindService(connection) }.onFailure { Timber.w(it) }
    }
}

internal suspend fun Context.observeWheelVolume(
    onActive: (Boolean) -> Unit,
    onKey: (Int, Int) -> Unit,
    cancelVolumeOnPress: (Int) -> Boolean,
) = coroutineScope {
    val listener = object : IHardKeyCallback.Stub() {
        override fun onKeyPressed(keyCode: Int) = forward(keyCode, KeyCodeEvent.ACTION_DOWN)
        override fun onKeyReleased(keyCode: Int) = forward(keyCode, KeyCodeEvent.ACTION_UP)

        private fun forward(code: Int, event: Int): Boolean {
            if (code != KeyCode.KEYCODE_R_VOLUME_UP && code != KeyCode.KEYCODE_R_VOLUME_DOWN) return false

            if (event == KeyCodeEvent.ACTION_DOWN && cancelVolumeOnPress(code)) {
                val started = SystemClock.uptimeMillis()
                launch(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
                    delay(PRESS_DISPATCH_DELAY_MS.milliseconds)
                    if (SystemClock.uptimeMillis() - started < WHEEL_STEP_MS) {
                        cancelWheelVolumeKey(code)
                    }
                }
            }
            onKey(code, event)
            return false
        }
    }

    try {
        hardKeyService().collectLatest { binder ->
            if (binder == null) return@collectLatest
            val service = IHardKeyService.Stub.asInterface(binder)
            service.registerHardKeyEvent(listener)
            try {
                onActive(true)
                awaitCancellation()
            } finally {
                onActive(false)
                runCatching { service.unregisterHardKeyEvent(listener) }.onFailure { Timber.w(it) }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.w(e)
    }
}
