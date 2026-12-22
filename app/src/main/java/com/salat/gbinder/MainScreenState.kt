package com.salat.gbinder

import androidx.compose.runtime.Immutable

// The default parameter values are defined here
@Immutable
internal data class MainScreenState(
    val isEnabled: Boolean = false,
    val isDebugMode: Boolean = false,
    val trackKeyEvents: Boolean = false,
    val enableCustomLongClick: Boolean = true,
    val customLongClickTiming: Int = CUSTOM_LONG_PRESS_DEFAULT_MS,
    val lockDoubleClick: Boolean = false,
    val doubleClickTime: Int = 300,
    val enabledCustomShortClick: Boolean = true,
    val multiLongPressEnabled: Boolean = false,
    val suppressionMode: Boolean = false,
    val disableOnClimate: Boolean = false,
    val sourceManagement: Boolean = false,
    val radioBtControl: Boolean = true,
    val rememberDriveMode: Boolean = false,
    val targetRecoveryDriveMode: Int = LAST_DM_ID,
    val driveModeOverlay: Boolean = false,
    val driveModeOverlayScale: Float = 0f,
    val driveModeOverlayOffset: Float = 0f,
    val configuratorWarning: Boolean = true,
    val mediaDataTranslator: Boolean = false,
    val deepLogs: Boolean = false,
    val mediaControlEnabled: Boolean = false,
    val enableAdbHelper: Boolean = false,
    val adbHelperPort: Int = 5555,
    val adbDimAutoStop: Boolean = false,
    val altMenu: Boolean = true,
    val altLongTime: Int = ADDITIONAL_KEYS_MIN_LONG_PRESS_TIME,
    val adbTerminalWarning: Boolean = true,
    val advancedSettingsExpanded: Boolean = false,
    val appPanelStepDelay: Int = APP_PANEL_STEP_DELAY_DEFAULT_MS,
    val fnPanelHideDelay: Int = FN_PANEL_HIDE_DELAY_DEFAULT_MS,
    val uiScale: Float = DEFAULT_UI_SCALE
) {
    fun updateFrom(row: List<Any?>): MainScreenState {
        return copy(
            isEnabled = row[0] as Boolean,
            isDebugMode = row[1] as Boolean,
            trackKeyEvents = row[2] as Boolean,
            enableCustomLongClick = row[3] as Boolean,
            customLongClickTiming = row[4] as Int,
            lockDoubleClick = row[5] as Boolean,
            doubleClickTime = row[6] as Int,
            enabledCustomShortClick = row[7] as Boolean,
            multiLongPressEnabled = row[8] as Boolean,
            suppressionMode = row[9] as Boolean,
            disableOnClimate = row[10] as Boolean,
            sourceManagement = row[11] as Boolean,
            radioBtControl = row[12] as Boolean,
            rememberDriveMode = row[13] as Boolean,
            targetRecoveryDriveMode = row[14] as Int,
            driveModeOverlay = row[15] as Boolean,
            driveModeOverlayScale = row[16] as Float,
            driveModeOverlayOffset = row[17] as Float,
            configuratorWarning = row[18] as Boolean,
            mediaDataTranslator = row[19] as Boolean,
            deepLogs = row[20] as Boolean,
            mediaControlEnabled = row[21] as Boolean,
            enableAdbHelper = row[22] as Boolean,
            adbHelperPort = row[23] as Int,
            adbDimAutoStop = row[24] as Boolean,
            altMenu = row[25] as Boolean,
            altLongTime = row[26] as Int,
            adbTerminalWarning = row[27] as Boolean,
            advancedSettingsExpanded = row[28] as Boolean,
            appPanelStepDelay = row[29] as Int,
            fnPanelHideDelay = row[30] as Int,
            uiScale = row[31] as Float
        )
    }

    fun toSettingsRow() = listOf(
        isEnabled,
        isDebugMode,
        trackKeyEvents,
        enableCustomLongClick,
        customLongClickTiming,
        lockDoubleClick,
        doubleClickTime,
        enabledCustomShortClick,
        multiLongPressEnabled,
        suppressionMode,
        disableOnClimate,
        sourceManagement,
        radioBtControl,
        rememberDriveMode,
        targetRecoveryDriveMode,
        driveModeOverlay,
        driveModeOverlayScale,
        driveModeOverlayOffset,
        configuratorWarning,
        mediaDataTranslator,
        deepLogs,
        mediaControlEnabled,
        enableAdbHelper,
        adbHelperPort,
        adbDimAutoStop,
        altMenu,
        altLongTime,
        adbTerminalWarning,
        advancedSettingsExpanded,
        appPanelStepDelay,
        fnPanelHideDelay,
        uiScale
    )

    companion object {
        val Default = MainScreenState()
    }
}
