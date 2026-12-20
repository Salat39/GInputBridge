package com.salat.gbinder.features.launcher

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.View
import android.view.View.MeasureSpec
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.MainThread
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.doOnAttach
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.salat.gbinder.ModelHelper
import com.salat.gbinder.components.ComposeWindowLifecycleOwner
import com.salat.gbinder.entity.CarFunction
import com.salat.gbinder.entity.DisplayLauncherApp
import com.salat.gbinder.entity.DisplayLauncherConfig
import com.salat.gbinder.entity.DisplayLauncherItem
import com.salat.gbinder.features.carFunctions.CarFunctionState
import com.salat.gbinder.statekeeper.domain.repository.StateKeeperRepository
import com.salat.gbinder.ui.theme.AppTheme
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

private const val SAMPLE_SIZE = 4
private const val ATTACH_TIMEOUT_MS = 1000L

@Singleton
class LauncherUiPrewarmer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val data: LauncherDataRepository,
    private val stateKeeper: StateKeeperRepository
) {
    @MainThread
    suspend fun prewarm(carFunctionStates: StateFlow<Map<CarFunction, CarFunctionState>>) {
        data.myAppsItems.first { it != null }
        suspendCancellableCoroutine<Unit> { continuation ->
            Looper.myQueue().addIdleHandler {
                continuation.resume(Unit)
                false
            }
        }

        try {
            if (launcherAlreadyUsed() || !Settings.canDrawOverlays(context)) return
            val config = data.settingsConfig.value ?: return
            val started = SystemClock.uptimeMillis()
            withTemporaryHost { host ->
                if (launcherAlreadyUsed()) return@withTemporaryHost
                val items = data.myAppsItems.value.orEmpty().take(SAMPLE_SIZE)
                val apps = data.allApps.value.take(SAMPLE_SIZE)
                host.measureLauncher { LauncherSample(config, items, apps, carFunctionStates) }
                Timber.d("[LAUNCHER] UI warmup took %d ms", SystemClock.uptimeMillis() - started)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "[LAUNCHER] UI warmup failed")
        }
    }

    private fun launcherAlreadyUsed() =
        LauncherOverlayService.isStarting || LauncherOverlayService.isAlive ||
            stateKeeper.launcherActivityEnabled.value || stateKeeper.launcherActivityCloseTime.value != 0L

    private suspend fun withTemporaryHost(onAttached: (FrameLayout) -> Unit) {
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val windowContext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val display = context.getSystemService(DisplayManager::class.java)
                .getDisplay(Display.DEFAULT_DISPLAY) ?: return
            context.createDisplayContext(display).createWindowContext(type, null)
        } else context
        val manager = windowContext.getSystemService(WindowManager::class.java)
        val host = FrameLayout(windowContext).apply {
            visibility = View.INVISIBLE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        val params = WindowManager.LayoutParams(
            1, 1, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply { alpha = 0f }

        manager.addView(host, params)
        try {
            withTimeoutOrNull(ATTACH_TIMEOUT_MS) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    host.doOnAttach { continuation.resume(Unit) }
                }
            } ?: return
            onAttached(host)
        } finally {
            manager.removeView(host)
        }
    }
}

private fun FrameLayout.measureLauncher(content: @Composable () -> Unit) {
    val owner = ComposeWindowLifecycleOwner().apply {
        performRestore(null)
        setCurrentState(Lifecycle.State.CREATED)
    }
    setViewTreeLifecycleOwner(owner)
    setViewTreeSavedStateRegistryOwner(owner)
    try {
        val view = ComposeView(context).apply { setContent(content) }
        addView(view)
        val metrics = resources.displayMetrics
        view.measure(
            MeasureSpec.makeMeasureSpec(metrics.widthPixels, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(metrics.heightPixels, MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
    } finally {
        owner.setCurrentState(Lifecycle.State.DESTROYED)
    }
}

@Composable
private fun LauncherSample(
    config: DisplayLauncherConfig,
    items: List<DisplayLauncherItem>,
    apps: List<DisplayLauncherApp>,
    carFunctionStates: StateFlow<Map<CarFunction, CarFunctionState>>
) {
    val pager = rememberLauncherPagerState(config.defaultTab)
    val density = Density(LocalDensity.current.density * config.uiScale)
    AppTheme(darkTheme = true) {
        CompositionLocalProvider(LocalDensity provides density, LocalOverscrollFactory provides null) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().height(LAUNCHER_TOOLBAR_HEIGHT.dp)) {
                    RenderLauncherMainToolbar(
                        isLock = true,
                        isShort = config.useShortToolbar,
                        pagerState = pager,
                        onAddClick = {},
                        onToggleLock = {},
                        onSettingsClick = {},
                        onCloseClick = {}
                    )
                }
                RenderLauncherPager(
                    state = pager,
                    myAppsEmpty = items.isEmpty(),
                    myApps = {
                        RenderLauncherMyApps(
                            items = items,
                            config = config,
                            carFunctionStates = carFunctionStates,
                            carModel = ModelHelper.detectCarModel(),
                            lockMode = true,
                            gridState = rememberLazyGridState(),
                            onClick = {},
                            onLongClick = { _, _ -> },
                            onHideApp = {},
                            onMoveItem = { _, _ -> },
                            onReorderDrop = {}
                        )
                    },
                    allApps = {
                        RenderLauncherAllApps(
                            items = apps,
                            config = config,
                            gridState = rememberLazyGridState(),
                            onClick = {},
                            onLongClick = { _, _ -> }
                        )
                    }
                )
            }
        }
    }
}
