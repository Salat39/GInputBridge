package com.salat.gbinder.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object GeneralPrefs {
    val DATA_SYNC_ENABLED = booleanPreferencesKey("MEDIA_DATA_SYNC_ENABLED")
    val DEBUG_MODE = booleanPreferencesKey("DEBUG_MODE")
    val FULL_BROADCAST = booleanPreferencesKey("FULL_BROADCAST")
    val TRACK_KEY_EVENTS = booleanPreferencesKey("TRACK_KEY_EVENTS")
    val CUSTOM_LONG_PRESS_ENABLED = booleanPreferencesKey("CUSTOM_LONG_PRESS_ENABLED")
    val CUSTOM_LONG_PRESS_TIME = intPreferencesKey("CUSTOM_LONG_PRESS_TIME")
    val CUSTOM_SHORT_CLICK_ENABLED = booleanPreferencesKey("CUSTOM_SHORT_CLICK_ENABLED")
    val DOUBLE_CLICK_ENABLED = booleanPreferencesKey("DOUBLE_CLICK_ENABLED")
    val DOUBLE_CLICK_TIME = intPreferencesKey("DOUBLE_CLICK_TIME")
    val MULTI_LONG_PRESS_ENABLED = booleanPreferencesKey("MULTI_LONG_PRESS_ENABLED")
    val SUPPRESSION_MODE = booleanPreferencesKey("SUPPRESSION_MODE")
    val MEDIA_CONTROL_ENABLED = booleanPreferencesKey("MEDIA_CONTROL_ENABLED")
    val HAND_MEDIA_CONTROL_ENABLED = booleanPreferencesKey("HAND_MEDIA_CONTROL_ENABLED")
    val DISABLE_ON_CLIMATE = booleanPreferencesKey("DISABLE_ON_CLIMATE")
    val DISABLE_DURING_CALLS = booleanPreferencesKey("DISABLE_DURING_CALLS")
    val LEGACY_SOURCE_MANAGEMENT = booleanPreferencesKey("LEGACY_SOURCE_MANAGEMENT")
    val RADIO_BT_CONTROL = booleanPreferencesKey("RADIO_BT_CONTROL")
    val HIDE_MEDIA_WIDGET = booleanPreferencesKey("HIDE_MEDIA_WIDGET")
    val MEDIA_DATA_TRANSLATOR = booleanPreferencesKey("MEDIA_DATA_TRANSLATOR")
    val DEEP_LOGS = booleanPreferencesKey("DEEP_LOGS")
    val KEY_BINDS = stringPreferencesKey("KEY_BINDS")
    val FAVORITES = stringPreferencesKey("FAVORITES")
    val REMEMBER_DRIVE_MODE = booleanPreferencesKey("REMEMBER_DRIVE_MODE2")
    val REMEMBERED_DRIVE_MODE = intPreferencesKey("REMEMBERED_DRIVE_MODE")
    val TARGET_RECOVERY_DRIVE_MODE = intPreferencesKey("TARGET_RECOVERY_DRIVE_MODE")
    val DRIVE_MODE_OVERLAY = booleanPreferencesKey("DRIVE_MODE_OVERLAY")
    val DRIVE_MODE_TOAST = booleanPreferencesKey("DRIVE_MODE_TOAST")
    val DRIVE_MODE_TOAST_OFF_MIGRATION = booleanPreferencesKey("DRIVE_MODE_TOAST_OFF_MIGRATION")
    val DM_OVERLAY_SCALE = floatPreferencesKey("DM_OVERLAY_SCALE")
    val DM_OVERLAY_OFFSET = floatPreferencesKey("DM_OVERLAY_OFFSET")
    val TOGGLE_DM_TASK = stringPreferencesKey("TOGGLE_DM_TASK")
    val APP_UI_SCALE = floatPreferencesKey("APP_UI_SCALE")
    val ENABLE_ADB_HELPER = booleanPreferencesKey("ENABLE_ADB_HELPER")
    val ADB_HELPER_PORT = intPreferencesKey("ADB_HELPER_PORT")
    val ADB_DIM_AUTO_STOP = booleanPreferencesKey("ADB_DIM_AUTO_STOP")
    val ALT_MUTE = booleanPreferencesKey("ALT_MUTE")
    val ALT_WHEEL_VOLUME = booleanPreferencesKey("ALT_WHEEL_VOLUME")
    val ALT_MENU = booleanPreferencesKey("ALT_MENU")
    val ALT_LONG_TIME = intPreferencesKey("ALT_LONG_TIME")
    val APP_PANEL_STEP_DELAY = intPreferencesKey("APP_PANEL_STEP_DELAY")
    val FN_PANEL_HIDE_DELAY = intPreferencesKey("FN_PANEL_HIDE_DELAY")
    val IGNORE_MEDIA_APPS = stringPreferencesKey("IGNORE_MEDIA_APPS")
    val CAR_FN_DEFAULT_WHEEL_HEAT = intPreferencesKey("CAR_FN_DEFAULT_WHEEL_HEAT")
    val CAR_FN_DEFAULT_DRIVER_HEAT = intPreferencesKey("CAR_FN_DEFAULT_DRIVER_HEAT")
    val CAR_FN_DEFAULT_PASSENGER_HEAT = intPreferencesKey("CAR_FN_DEFAULT_PASSENGER_HEAT")
    val CAR_FN_DEFAULT_REAR_LEFT_HEAT = intPreferencesKey("CAR_FN_DEFAULT_REAR_LEFT_HEAT")
    val CAR_FN_DEFAULT_REAR_RIGHT_HEAT = intPreferencesKey("CAR_FN_DEFAULT_REAR_RIGHT_HEAT")
    val CAR_FN_DEFAULT_DRIVER_VENT = intPreferencesKey("CAR_FN_DEFAULT_DRIVER_VENT")
    val CAR_FN_DEFAULT_PASSENGER_VENT = intPreferencesKey("CAR_FN_DEFAULT_PASSENGER_VENT")
    val CAR_FN_CLIMATE_TEMP_STEP = floatPreferencesKey("CAR_FN_CLIMATE_TEMP_STEP")
    val CAR_FN_CLIMATE_SEATS = booleanPreferencesKey("CAR_FN_CLIMATE_SEATS")
    val CAR_FN_CLIMATE_TEMP_VOLUME = booleanPreferencesKey("CAR_FN_CLIMATE_TEMP_VOLUME")
    val CAR_FN_CLIMATE_FAN_VOLUME = booleanPreferencesKey("CAR_FN_CLIMATE_FAN_VOLUME")
    val CAR_FN_SEAT_MEMORY_STOCK = booleanPreferencesKey("CAR_FN_SEAT_MEMORY_STOCK")
    val DETECTED_CAR_MODEL = stringPreferencesKey("DETECTED_CAR_MODEL")

    // Not in ALL_KEYS - import restores these keys only when the backup contains them
    val ENABLED_MEDIA_APPS = stringPreferencesKey("ENABLED_MEDIA_APPS")
    val DEFAULT_MEDIA_APP = stringPreferencesKey("DEFAULT_MEDIA_APP")

    val MEDIA_APPS_BACKUP_KEYS
        get() = listOf(
            ENABLED_MEDIA_APPS,
            DEFAULT_MEDIA_APP
        )

    val ALL_KEYS
        get() = listOf(
            DATA_SYNC_ENABLED,
            DEBUG_MODE,
            FULL_BROADCAST,
            TRACK_KEY_EVENTS,
            CUSTOM_LONG_PRESS_ENABLED,
            CUSTOM_LONG_PRESS_TIME,
            CUSTOM_SHORT_CLICK_ENABLED,
            DOUBLE_CLICK_ENABLED,
            DOUBLE_CLICK_TIME,
            MULTI_LONG_PRESS_ENABLED,
            SUPPRESSION_MODE,
            MEDIA_CONTROL_ENABLED,
            HAND_MEDIA_CONTROL_ENABLED,
            DISABLE_ON_CLIMATE,
            DISABLE_DURING_CALLS,
            LEGACY_SOURCE_MANAGEMENT,
            RADIO_BT_CONTROL,
            HIDE_MEDIA_WIDGET,
            MEDIA_DATA_TRANSLATOR,
            DEEP_LOGS,
            KEY_BINDS,
            FAVORITES,
            REMEMBER_DRIVE_MODE,
            REMEMBERED_DRIVE_MODE,
            TARGET_RECOVERY_DRIVE_MODE,
            DRIVE_MODE_OVERLAY,
            DRIVE_MODE_TOAST,
            DM_OVERLAY_SCALE,
            DM_OVERLAY_OFFSET,
            TOGGLE_DM_TASK,
            APP_UI_SCALE,
            ENABLE_ADB_HELPER,
            ADB_HELPER_PORT,
            ADB_DIM_AUTO_STOP,
            ALT_MUTE,
            ALT_WHEEL_VOLUME,
            ALT_MENU,
            ALT_LONG_TIME,
            APP_PANEL_STEP_DELAY,
            FN_PANEL_HIDE_DELAY,
            IGNORE_MEDIA_APPS,
            CAR_FN_DEFAULT_WHEEL_HEAT,
            CAR_FN_DEFAULT_DRIVER_HEAT,
            CAR_FN_DEFAULT_PASSENGER_HEAT,
            CAR_FN_DEFAULT_REAR_LEFT_HEAT,
            CAR_FN_DEFAULT_REAR_RIGHT_HEAT,
            CAR_FN_DEFAULT_DRIVER_VENT,
            CAR_FN_DEFAULT_PASSENGER_VENT,
            CAR_FN_CLIMATE_TEMP_STEP,
            CAR_FN_CLIMATE_SEATS,
            CAR_FN_CLIMATE_TEMP_VOLUME,
            CAR_FN_CLIMATE_FAN_VOLUME,
            CAR_FN_SEAT_MEMORY_STOCK
        )

    val DYNAMIC_PREFIX_KEYS
        get() = listOf(
            "DM_NOTIF_SAMPLE_",
            "DM_NOTIF_VOLUME_"
        )
}
