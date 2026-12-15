package com.salat.gbinder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.salat.gbinder.coroutines.IoCoroutineScope
import com.salat.gbinder.entity.CarFunction
import com.salat.gbinder.entity.ToggleMediaControl
import com.salat.gbinder.statekeeper.domain.entity.ActionPropertyTask
import com.salat.gbinder.statekeeper.domain.repository.StateKeeperRepository
import com.salat.gbinder.util.getSafeFlag
import com.salat.gbinder.util.getSafeFloat
import com.salat.gbinder.util.getSafeInt
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class BackgroundTaskReceiver() : BroadcastReceiver() {

    @Inject
    @IoCoroutineScope
    lateinit var scope: CoroutineScope

    @Inject
    lateinit var stataKeeper: StateKeeperRepository

    companion object {
        private const val BASE_PATH = "com.salat.gbinder"
        private const val DEFAULT_VISIBLE_PKG_TIMEOUT_SEC = 45
        private const val DEFAULT_WHEEL_VOLUME_DURATION_SEC = 60
        private var visiblePkgTimeoutJob: Job? = null
        private val ALWAYS_ALLOWED_ACTIONS = setOf(
            "$BASE_PATH.ACTIVE",
            "$BASE_PATH.SET_VISIBLE_PACKAGE",
            "$BASE_PATH.LISTEN_PROPERTY_CHANGES",
            "$BASE_PATH.LISTEN_SENSOR_CHANGES",
            "com.salat.gsplit.INIT_SPLIT"
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        Timber.d("[BackgroundTaskReceiver] ${intent.action} received")
        if (!stataKeeper.appEnabled.value && intent.action !in ALWAYS_ALLOWED_ACTIONS) return

        when (intent.action) {
            "$BASE_PATH.ACTIVE" -> stataKeeper.toggleDataSync()

            "$BASE_PATH.SET_AUDIO_SOURCE" -> {
                val target = intent.getStringExtra("target")?.uppercase().orEmpty()
                val source = intent.getStringExtra("source")?.uppercase().orEmpty()
                val autoplay = intent.getSafeInt("autoplay")
                scope.launch {
                    GlobalState.setAudioSourceFlow.emit(Triple(target, source, autoplay == 1))
                }
            }

            "$BASE_PATH.ENABLE_MEDIA_CONTROL" -> {
                scope.launch {
                    GlobalState.toggleMediaControlFlow.emit(ToggleMediaControl.ENABLE)
                }
            }

            "$BASE_PATH.SMART_ENABLE_MEDIA_CONTROL" -> {
                scope.launch {
                    GlobalState.toggleMediaControlFlow.emit(ToggleMediaControl.SMART)
                }
            }

            "$BASE_PATH.DISABLE_MEDIA_CONTROL" -> {
                scope.launch {
                    GlobalState.toggleMediaControlFlow.emit(ToggleMediaControl.DISABLE)
                }
            }

            "$BASE_PATH.TEMPORARY_DISABLE_MEDIA_CONTROL" -> {
                scope.launch {
                    val duration = intent.getSafeInt("duration")
                    if (duration != 0) {
                        GlobalState.tempDisableMediaControlFlow.emit(duration)
                    }
                }
            }

            "$BASE_PATH.SET_WHEEL_VOLUME_CONTROL" -> {
                val enabled = if (intent.hasExtra("enabled")) intent.getSafeInt("enabled") else -1
                GlobalState.wheelVolumeBlockedUntil.value = when (enabled) {
                    0 -> {
                        val duration = if (intent.hasExtra("duration")) {
                            intent.getSafeInt("duration")
                        } else {
                            DEFAULT_WHEEL_VOLUME_DURATION_SEC
                        }
                        if (duration <= 0) return
                        SystemClock.elapsedRealtime() + duration * 1000L
                    }
                    1 -> 0L
                    else -> return
                }
            }

            "$BASE_PATH.REQUEST_PLAYBACK_INFO" -> {
                scope.launch {
                    GlobalState.requestPlaybackInfoFlow.emit(true)
                }
            }

            "$BASE_PATH.PHONE_CALL" -> {
                val appScope = scope
                val likeNumber = try {
                    intent.getDoubleExtra("number", 0.0)
                } catch (_: Exception) {
                    0.0
                }

                val number = if (likeNumber == 0.0) {
                    intent.getStringExtra("number").orEmpty()
                } else likeNumber.toString()

                appScope.launch {
                    GlobalState.requestPhoneCallFlow.emit(number)
                }
            }

            "$BASE_PATH.ANSWER_CALL" -> {
                scope.launch {
                    GlobalState.requestPhoneAnswerFlow.emit(true)
                }
            }

            "$BASE_PATH.REJECT_CALL" -> {
                scope.launch {
                    GlobalState.requestPhoneRejectFlow.emit(true)
                }
            }

            "$BASE_PATH.DISCONNECT_CALL" -> {
                scope.launch {
                    GlobalState.requestPhoneDisconnectFlow.emit(true)
                }
            }

            "$BASE_PATH.SET_VISIBLE_PACKAGE" -> {
                val pkg = intent.getStringExtra("pkg").orEmpty()
                val release = intent.getSafeFlag("release")
                val timeoutSec = if (intent.hasExtra("timeout")) {
                    intent.getSafeInt("timeout")
                } else DEFAULT_VISIBLE_PKG_TIMEOUT_SEC

                visiblePkgTimeoutJob?.cancel()
                visiblePkgTimeoutJob = null

                when {
                    release -> {
                        stataKeeper.clearExternalVisibleApp()
                        Timber.d("[VISIBLE_PKG] external release")
                    }

                    pkg.isNotEmpty() -> {
                        stataKeeper.setExternalVisibleApp(pkg, intent.getSafeFlag("history"))
                        Timber.d("[VISIBLE_PKG] external set $pkg timeout=$timeoutSec")

                        if (timeoutSec > 0) {
                            visiblePkgTimeoutJob = scope.launch {
                                delay(timeoutSec * 1000L)
                                stataKeeper.clearExternalVisibleApp()
                                Timber.d("[VISIBLE_PKG] external release by timeout")
                            }
                        }
                    }
                }
            }

            "$BASE_PATH.TOGGLE_CAMERA" -> stataKeeper.setToggleCamera(true)

            "$BASE_PATH.SET_INT_PROPERTY" -> scope.launch {
                val propertyId = intent.getSafeInt("id")
                val areaId = if (intent.hasExtra("area")) intent.getSafeInt("area") else -228
                val value = intent.getSafeInt("value")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.IntValue(
                        propertyId = propertyId,
                        areaId = areaId,
                        value = value
                    )
                )
            }

            "$BASE_PATH.SET_FLOAT_PROPERTY" -> scope.launch {
                val propertyId = intent.getSafeInt("id")
                val areaId = if (intent.hasExtra("area")) intent.getSafeInt("area") else -228
                val value = intent.getSafeFloat("value")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.FloatValue(
                        propertyId = propertyId,
                        areaId = areaId,
                        value = value
                    )
                )
            }

            "$BASE_PATH.GET_INT_PROPERTY" -> scope.launch {
                val propertyId = intent.getSafeInt("id")
                val areaId = if (intent.hasExtra("area")) intent.getSafeInt("area") else -228

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetFunIntValue(
                        propertyId = propertyId,
                        areaId = areaId
                    )
                )
            }

            "$BASE_PATH.GET_FLOAT_PROPERTY" -> scope.launch {
                val propertyId = intent.getSafeInt("id")
                val areaId = if (intent.hasExtra("area")) intent.getSafeInt("area") else -228

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetFunFloatValue(
                        propertyId = propertyId,
                        areaId = areaId
                    )
                )
            }

            "$BASE_PATH.LISTEN_PROPERTY_CHANGES" -> scope.launch {
                val propertyId = intent.getSafeInt("id")
                val areaId = if (intent.hasExtra("area")) intent.getSafeInt("area") else -228

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.FunListenValue(
                        propertyId = propertyId,
                        areaId = areaId
                    )
                )
            }

            "$BASE_PATH.GET_INT_SENSOR" -> scope.launch {
                val sensorId = intent.getSafeInt("id")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetSensorIntValue(sensorId)
                )
            }

            "$BASE_PATH.GET_FLOAT_SENSOR" -> scope.launch {
                val sensorId = intent.getSafeInt("id")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetSensorFloatValue(sensorId)
                )
            }

            "$BASE_PATH.LISTEN_SENSOR_CHANGES" -> scope.launch {
                val sensorId = intent.getSafeInt("id")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.SensorListenValue(sensorId)
                )
            }

            "$BASE_PATH.GET_INT_INFO" -> scope.launch {
                val infoId = intent.getSafeInt("id")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetInfoIntValue(infoId)
                )
            }

            "$BASE_PATH.GET_FLOAT_INFO" -> scope.launch {
                val infoId = intent.getSafeInt("id")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetInfoFloatValue(infoId)
                )
            }

            "$BASE_PATH.GET_STRING_INFO" -> scope.launch {
                val infoId = intent.getSafeInt("id")

                stataKeeper.setPropertyTask(
                    ActionPropertyTask.GetInfoStringValue(infoId)
                )
            }

            "$BASE_PATH.TOGGLE_LAUNCHER" -> stataKeeper.toggleLauncher()

            "$BASE_PATH.CAR_FUNCTION" -> {
                val function = intent.getStringExtra("function").orEmpty()
                if (function.isNotEmpty()) {
                    scope.launch {
                        GlobalState.requestCarFunctionFlow.emit(function)
                    }
                }
            }

            "$BASE_PATH.FN_PANEL" -> scope.launch {
                GlobalState.requestFnPanelFlow.emit(Unit)
            }

            "$BASE_PATH.SEAT_MEMORY" -> scope.launch {
                GlobalState.requestCarFunctionFlow.emit(CarFunction.SEAT_MEMORY.name)
            }

            "$BASE_PATH.ADB_COMMAND" -> {
                val command = intent.getStringExtra("command").orEmpty()
                if (command.isNotEmpty()) {
                    stataKeeper.sendAdbCommand(command)
                }
            }

            "$BASE_PATH.SCREEN_MODE" -> scope.launch {
                GlobalState.screenMode.emit(Unit)
            }

            "com.salat.gsplit.INIT_SPLIT" -> {
                GlobalState.gsplitActive.value = true
            }

            else -> Unit
        }
    }
}
