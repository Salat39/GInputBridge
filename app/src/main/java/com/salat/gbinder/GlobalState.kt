package com.salat.gbinder

import com.salat.gbinder.entity.KeyBindPattern
import com.salat.gbinder.entity.PackagesChangedEvent
import com.salat.gbinder.entity.ToggleMediaControl
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

object GlobalState {
    val logState = MutableStateFlow<List<Pair<Long, String>>>(emptyList())

    val setAudioSourceFlow = MutableSharedFlow<Triple<String, String, Boolean>>()
    val toggleMediaControlFlow = MutableSharedFlow<ToggleMediaControl>()
    val devicePackagesChangedFlow = MutableSharedFlow<PackagesChangedEvent>()
    val requestPlaybackInfoFlow = MutableSharedFlow<Boolean>()
    val requestPhoneCallFlow = MutableSharedFlow<String>()
    val requestPhoneAnswerFlow = MutableSharedFlow<Boolean>()
    val requestPhoneRejectFlow = MutableSharedFlow<Boolean>()
    val requestPhoneDisconnectFlow = MutableSharedFlow<Boolean>()
    val requestCarFunctionFlow = MutableSharedFlow<String>()
    val requestFnPanelFlow = MutableSharedFlow<Unit>()
    val tempDisableMediaControlFlow = MutableSharedFlow<Int>()
    val wheelVolumeBlockedUntil = MutableStateFlow(0L)
    val climateWheelVolumeActive = MutableStateFlow(false)
    val screenMode = MutableSharedFlow<Unit>()
    val gsplitActive = MutableStateFlow(false)

    val keyBindingMode = MutableStateFlow(false)
    val keyBindingFlow = MutableSharedFlow<KeyBindPattern>()

    val isGMPInstalled = MutableStateFlow(false)
}
