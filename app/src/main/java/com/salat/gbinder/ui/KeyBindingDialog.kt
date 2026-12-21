package com.salat.gbinder.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import coil.compose.AsyncImage
import com.salat.gbinder.DebugKeyBindHarness
import com.salat.gbinder.APP_ICON_QUALITY
import com.salat.gbinder.APP_ICON_ROUND
import com.salat.gbinder.BuildConfig
import com.salat.gbinder.APP_PANEL_STEP_DELAY_DEFAULT_MS
import com.salat.gbinder.FN_PANEL_HIDE_DELAY_DEFAULT_MS
import com.salat.gbinder.GlobalState
import com.salat.gbinder.R
import com.salat.gbinder.car.data.CarPropertyValue
import com.salat.gbinder.components.ObserveAsEvents
import com.salat.gbinder.components.CreateShortcutProvider
import com.salat.gbinder.components.extractPackageName
import com.salat.gbinder.components.queryCreateShortcutProviders
import com.salat.gbinder.components.inMainToast
import com.salat.gbinder.components.onlyDigitsAndLeadingPlus
import com.salat.gbinder.components.requireDisplayOverlay
import androidx.datastore.preferences.core.Preferences
import com.salat.gbinder.datastore.DataStoreRepository
import com.salat.gbinder.datastore.GeneralPrefs
import com.salat.gbinder.datastore.KeyBindStorageRepository
import com.salat.gbinder.entity.AppPanelConfig
import com.salat.gbinder.entity.CarFunction
import com.salat.gbinder.entity.CarModel
import com.salat.gbinder.entity.DISPLAY_AUDIO_SOURCES
import com.salat.gbinder.entity.DISPLAY_DRIVE_MODES
import com.salat.gbinder.entity.DISPLAY_LAMP_MODES
import com.salat.gbinder.entity.DeviceAppInfo
import com.salat.gbinder.entity.DisplayDriveMode
import com.salat.gbinder.entity.DraggableAudioSourceItem
import com.salat.gbinder.entity.DraggableCarFunctionItem
import com.salat.gbinder.entity.DraggableDMItem
import com.salat.gbinder.entity.DraggableLampItem
import com.salat.gbinder.entity.EditKeyBindParams
import com.salat.gbinder.entity.EditKeyBindSection
import com.salat.gbinder.entity.KeyBindAction
import com.salat.gbinder.entity.KeyBindConfig
import com.salat.gbinder.entity.KeyBindPattern
import com.salat.gbinder.entity.parseAppCarouselValueSegment
import com.salat.gbinder.entity.PanelBindSettings
import com.salat.gbinder.features.carFunctions.CarFunctionPanelOverlayService
import com.salat.gbinder.features.carFunctions.FnPanelSettings
import com.salat.gbinder.features.launcher.NAVI_PKGS
import com.salat.gbinder.features.launcher.YANDEX_NAVI_PACKAGE
import com.salat.gbinder.startOverlay
import com.salat.gbinder.stopOverlay
import com.salat.gbinder.mappers.resolveKeyBindHint
import com.salat.gbinder.mappers.resolveKeyCodeLabel
import com.salat.gbinder.mappers.resolveShortClickLabel
import com.salat.gbinder.mappers.toAllDisplay
import com.salat.gbinder.mappers.usesVolumeWheel
import com.salat.gbinder.ui.reordable.ReorderableItem
import com.salat.gbinder.ui.reordable.rememberReorderableLazyListState
import com.salat.gbinder.ui.theme.AppTheme
import com.salat.gbinder.util.SystemAppsLightRepository
import com.salat.gbinder.util.rememberIsLandscape
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

private enum class KeyBindingDialogStep {
    EDIT_CHOOSE,
    SET_KEY_BIND,
    SET_ACTION,
    SET_CAR_FUNCTION,
    SET_CAR_FUNCTION_PANEL,
    SET_PANEL_SETTINGS,
    SET_FN_PANEL_APPEARANCE,
    SET_APP_PANEL_TIMING,
    SET_APP,
    SET_LINK,
    SET_CALL_PHONE_NUMBER,
    DRIVE_MODE_WARNING,
    SET_DRIVE_MODE_CHOOSE_METHOD,
    SET_TOGGLE_DRIVE_MODE,
    SET_CAROUSEL_DRIVE_MODE,
    SET_CAROUSEL_AUDIO_SOURCE,
    SET_CAROUSEL_CAR_LAMP,
    SET_APP_PANEL_MODE,
    SET_APP_CAROUSEL_PICK,
    SET_APP_CAROUSEL_ORDER,
    SET_APP_CAROUSEL_AUTOPLAY,
    SET_NAVI_MEDIA_PICK,
    SET_CARPLAY_SCREEN,
    SET_SHORTCUT_PROVIDER,
}

private enum class KeyBindingDialogActions {
    CAR_FUNCTIONS,
    APP_LAUNCH,
    APP_CAROUSEL,
    NAVI_MEDIA_SWITCH,
    FULLSCREEN_TO_SPLIT,
    LINK_LAUNCH,
    APP_LAUNCHER,
    APP_PANEL,
    DRIVE_MODE_CHOOSE,
    AUDIO_SOURCE_CHOOSE,
    PHONE_CALL,
    CAMERAS_360,
    CARPLAY_LAUNCH,
    CAR_LAMP,
    TASK_MANAGER,
    RECENTS,
    ANDROID_BACK,
    ANDROID_HOME,
    YANDEX_NAVI_ALICE,
    NIGHT_MODE,
    NAVIGATE_TO_PAST_APP
}

private enum class DriveModeAction {
    SWITCHING,
    CAROUSEL
}

private enum class EditOption {
    KEYS,
    ACTION,
    PARAMS
}

private data class PickedKeyBind(
    val title: String,
    val bind: KeyBindPattern,
    val keyTitles: Map<Int, String>
)

private data class PickedLink(
    val intentUri: String,
    val icon: Any?,
    val title: String,
    val subtitle: String
)

@SuppressLint("DiscouragedApi")
@Suppress("DEPRECATION")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyBindingDialog(
    uiScaleState: Float? = null,
    wheelScrollEnabled: Boolean,
    systemApps: SystemAppsLightRepository,
    keyBindStorage: KeyBindStorageRepository,
    dataStore: DataStoreRepository,
    carModel: CarModel? = null,
    editBind: EditKeyBindParams? = null,
    onDismiss: () -> Unit = {}
) {
    var step: KeyBindingDialogStep by remember {
        mutableStateOf(
            when {
                editBind == null -> KeyBindingDialogStep.SET_KEY_BIND
                // Keys area tap on the list - open the key capture step directly
                editBind.initialSection == EditKeyBindSection.KEYS -> KeyBindingDialogStep.SET_KEY_BIND
                else -> KeyBindingDialogStep.EDIT_CHOOSE
            }
        )
    }

    BaseDialog(
        uiScaleState = uiScaleState,
        maxWidth = if (step == KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE ||
            step == KeyBindingDialogStep.SET_APP_PANEL_TIMING
        ) 840 else 640,
        onDismiss = onDismiss,
    ) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bind: PickedKeyBind? by remember {
        mutableStateOf(editBind?.pattern?.toPickedKeyBind(context))
    }
    // Step opened directly from EDIT_CHOOSE params option - back returns to the chooser
    var paramsEntryStep by remember { mutableStateOf<KeyBindingDialogStep?>(null) }
    // Carousel id of the edited APP_CAROUSEL bind, preserved on save
    var editAppCarouselId by remember { mutableStateOf<Int?>(null) }
    var naviMediaPickAction by remember { mutableStateOf(KeyBindAction.NAVI_MEDIA_SWITCH) }
    val actions = remember(carModel) {
        buildList {
            add(KeyBindingDialogActions.CAR_FUNCTIONS)
            add(KeyBindingDialogActions.APP_LAUNCH)
            add(KeyBindingDialogActions.LINK_LAUNCH)
            add(KeyBindingDialogActions.APP_LAUNCHER)
            add(KeyBindingDialogActions.APP_PANEL)
            add(KeyBindingDialogActions.APP_CAROUSEL)
            add(KeyBindingDialogActions.NAVI_MEDIA_SWITCH)
            add(KeyBindingDialogActions.FULLSCREEN_TO_SPLIT)
            if (systemApps.isPackageInstalled("com.geely.recents")) {
                add(KeyBindingDialogActions.RECENTS)
            }
            add(KeyBindingDialogActions.CAMERAS_360)
            add(KeyBindingDialogActions.DRIVE_MODE_CHOOSE)
            add(KeyBindingDialogActions.AUDIO_SOURCE_CHOOSE)
            if (BuildConfig.DEBUG || CarFunction.LIGHT.isAvailableFor(carModel)) {
                add(KeyBindingDialogActions.CAR_LAMP)
            }
            add(KeyBindingDialogActions.PHONE_CALL)
            add(KeyBindingDialogActions.CARPLAY_LAUNCH)
            // KeyBindingDialogActions.TASK_MANAGER,
            add(KeyBindingDialogActions.NAVIGATE_TO_PAST_APP)
            add(KeyBindingDialogActions.ANDROID_BACK)
            add(KeyBindingDialogActions.ANDROID_HOME)
            add(KeyBindingDialogActions.NIGHT_MODE)
            if (systemApps.isPackageInstalled(YANDEX_NAVI_PACKAGE)) {
                add(KeyBindingDialogActions.YANDEX_NAVI_ALICE)
            }
        }
    }
    val carFunctions = remember(carModel) { CarFunction.availableFor(carModel) }
    var defaultLevelFunction by remember { mutableStateOf<CarFunction?>(null) }
    var showClimateSettingsDialog by remember { mutableStateOf(false) }
    var showSeatMemoryModeDialog by remember { mutableStateOf(false) }

    fun setCarFunction(
        function: CarFunction,
        before: (suspend () -> Unit)? = null,
        onSet: () -> Unit,
    ) {
        scope.launch(Dispatchers.IO) {
            before?.invoke()
            val name = bind?.bind?.let { keyBindStorage.getBindName(it) }.orEmpty()
            keyBindStorage.saveBinds(
                name,
                KeyBindConfig(action = KeyBindAction.CAR_FUNCTION, value = function.name),
            )
            withContext(Dispatchers.Main) {
                onSet()
                onDismiss()
            }
        }
    }
    val dmActions = remember {
        listOf(
            DriveModeAction.SWITCHING,
            DriveModeAction.CAROUSEL
        )
    }
    var apps: List<DeviceAppInfo>? by remember { mutableStateOf(null) }
    var link: PickedLink? by remember { mutableStateOf(null) }
    var shortcutProviders: List<CreateShortcutProvider>? by remember { mutableStateOf(null) }
    var dmToggleSelected by remember { mutableStateOf<DisplayDriveMode?>(null) }
    var carouselDriveModes by remember { mutableStateOf<List<DraggableDMItem>>(emptyList()) }
    var carouselLightModes by remember { mutableStateOf<List<DraggableLampItem>>(emptyList()) }
    var panelFunctions by remember { mutableStateOf<List<DraggableCarFunctionItem>>(emptyList()) }
    val panelListState = rememberLazyListState()
    val panelCandidates = remember(carModel) { CarFunction.availableForLauncher(carModel) }
    var carouselAudioSources by remember { mutableStateOf<List<DraggableAudioSourceItem>>(emptyList()) }
    var numberValue: TextFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var carouselPickSelected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var carouselOrderedPackages by remember { mutableStateOf<List<String>>(emptyList()) }
    var carouselAutoplayByPackage by remember { mutableStateOf(mapOf<String, Boolean>()) }
    var appPanelMode by remember { mutableStateOf(false) }
    var appPanelStepMode by remember { mutableStateOf(false) }
    var panelMaxFirst by remember { mutableStateOf(true) }
    var panelOffsetPx by remember { mutableIntStateOf(0) }
    var panelCalibrating by remember { mutableStateOf(false) }
    var carplayScreenSelected by remember { mutableIntStateOf(0) }

    val pickShortcut = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val extras = result.data?.extras

            val scIntent = extras
                ?.getParcelable<Intent>(Intent.EXTRA_SHORTCUT_INTENT)

            val scName = extras
                ?.getString(Intent.EXTRA_SHORTCUT_NAME)
                ?: "Unnamed"

            val iconBitmap = extras
                ?.getParcelable<Bitmap>(Intent.EXTRA_SHORTCUT_ICON)
            val iconRes = extras
                ?.getParcelable<Intent.ShortcutIconResource>(Intent.EXTRA_SHORTCUT_ICON_RESOURCE)
            val iconModel: Any? = when {
                iconBitmap != null -> iconBitmap

                iconRes != null -> {
                    val pkg = iconRes.packageName
                    val name = iconRes.resourceName
                    val resId = context.packageManager
                        .getResourcesForApplication(pkg)
                        .getIdentifier(name, null, null)
                    "android.resource://$pkg/$resId"
                }

                else -> null
            }

            scIntent?.let { intent ->
                runCatching {
                    intent.putExtra("gib_name", scName)
                    val subtitle = scIntent.extractPackageName(context) ?: "Shortcut"
                    intent.putExtra("gib_package", subtitle)
                    val uri = intent.toUri(Intent.URI_INTENT_SCHEME)

                    link = PickedLink(
                        intentUri = uri,
                        icon = iconModel,
                        title = scName,
                        subtitle = subtitle
                    )

                    step = KeyBindingDialogStep.SET_LINK
                }.onFailure { Timber.e(it) }
            }
        }
    }

    // Prefill state for the stored action and open its params step
    fun openParamsEdit(edit: EditKeyBindParams) {
        when (edit.config.action) {
            KeyBindAction.LAUNCH_APP -> {
                paramsEntryStep = KeyBindingDialogStep.SET_APP
                step = KeyBindingDialogStep.SET_APP
            }

            KeyBindAction.NAVI_MEDIA_SWITCH -> {
                naviMediaPickAction = KeyBindAction.NAVI_MEDIA_SWITCH
                paramsEntryStep = KeyBindingDialogStep.SET_NAVI_MEDIA_PICK
                step = KeyBindingDialogStep.SET_NAVI_MEDIA_PICK
            }

            KeyBindAction.LAUNCH_LINK -> {
                paramsEntryStep = KeyBindingDialogStep.SET_SHORTCUT_PROVIDER
                shortcutProviders = null
                step = KeyBindingDialogStep.SET_SHORTCUT_PROVIDER
            }

            KeyBindAction.TOGGLE_DM -> {
                dmToggleSelected = DISPLAY_DRIVE_MODES.find {
                    it.id == edit.config.value.toIntOrNull()
                }
                paramsEntryStep = KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE
                step = KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE
            }

            KeyBindAction.CAROUSEL_DM -> {
                val ids = edit.config.value.split("|")
                    .mapNotNull { it.toIntOrNull() }
                val selected = ids.mapNotNull { id ->
                    DISPLAY_DRIVE_MODES.find { it.id == id }
                }
                carouselDriveModes = selected.map {
                    DraggableDMItem.DriveMode(
                        index = 0,
                        item = it,
                        showPos = true
                    )
                } + DraggableDMItem.Divider + DISPLAY_DRIVE_MODES
                    .filter { it.id !in ids }
                    .map {
                        DraggableDMItem.DriveMode(
                            index = 0,
                            item = it,
                            showPos = false
                        )
                    }
                paramsEntryStep = KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE
                step = KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE
            }

            KeyBindAction.CAROUSEL_AUDIO_SOURCE -> {
                val keys = edit.config.value.split("|")
                    .filter { it.isNotEmpty() }
                val selected = keys.mapNotNull { key ->
                    DISPLAY_AUDIO_SOURCES.find { it.key == key }
                }
                carouselAudioSources = selected.map {
                    DraggableAudioSourceItem.Source(
                        index = 0,
                        item = it,
                        showPos = true
                    )
                } + DraggableAudioSourceItem.Divider + DISPLAY_AUDIO_SOURCES
                    .filter { it.key !in keys }
                    .map {
                        DraggableAudioSourceItem.Source(
                            index = 0,
                            item = it,
                            showPos = false
                        )
                    }
                paramsEntryStep = KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE
                step = KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE
            }

            KeyBindAction.CAROUSEL_LAMP -> {
                if (context.requireDisplayOverlay()) {
                    val ids = edit.config.value.split("|")
                        .mapNotNull { it.toIntOrNull() }
                    val selected = ids.mapNotNull { id ->
                        DISPLAY_LAMP_MODES.find { it.id == id }
                    }
                    carouselLightModes = selected.map {
                        DraggableLampItem.LampMode(
                            index = 0,
                            item = it,
                            showPos = true
                        )
                    } + DraggableLampItem.Divider + DISPLAY_LAMP_MODES
                        .filter { it.id !in ids }
                        .map {
                            DraggableLampItem.LampMode(
                                index = 0,
                                item = it,
                                showPos = false
                            )
                        }
                    paramsEntryStep = KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP
                    step = KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP
                }
            }

            KeyBindAction.PHONE_CALL -> {
                numberValue = TextFieldValue(
                    edit.config.value,
                    TextRange(edit.config.value.length)
                )
                paramsEntryStep = KeyBindingDialogStep.SET_CALL_PHONE_NUMBER
                step = KeyBindingDialogStep.SET_CALL_PHONE_NUMBER
            }

            KeyBindAction.CARPLAY_LAUNCH -> {
                carplayScreenSelected = edit.config.value
                    .toIntOrNull()
                    ?.takeIf { it in 0..2 }
                    ?: 0
                paramsEntryStep = KeyBindingDialogStep.SET_CARPLAY_SCREEN
                step = KeyBindingDialogStep.SET_CARPLAY_SCREEN
            }

            KeyBindAction.APP_CAROUSEL -> {
                appPanelMode = false
                val segments = edit.config.value.split("|")
                editAppCarouselId = segments.firstOrNull()?.toIntOrNull()
                val entries = segments.drop(1).mapNotNull { seg ->
                    parseAppCarouselValueSegment(seg)
                        .takeIf { it.first.isNotEmpty() }
                }
                carouselOrderedPackages = entries.map { it.first }
                carouselPickSelected = entries.map { it.first }.toSet()
                carouselAutoplayByPackage = entries.toMap()
                paramsEntryStep = KeyBindingDialogStep.SET_APP_CAROUSEL_PICK
                step = KeyBindingDialogStep.SET_APP_CAROUSEL_PICK
            }

            KeyBindAction.APP_PANEL -> {
                if (context.requireDisplayOverlay()) {
                    val cfg = AppPanelConfig.parse(edit.config.value)
                    val settings = PanelBindSettings.parse(edit.config.value)
                    carouselOrderedPackages = cfg.packages
                    carouselPickSelected = cfg.packages.toSet()
                    carouselAutoplayByPackage = emptyMap()
                    appPanelMode = true
                    appPanelStepMode = cfg.stepMode
                    panelMaxFirst = settings.maxFirst
                    panelOffsetPx = settings.offsetPx
                    paramsEntryStep = KeyBindingDialogStep.SET_APP_PANEL_MODE
                    step = KeyBindingDialogStep.SET_APP_PANEL_MODE
                }
            }

            KeyBindAction.CAR_FUNCTION -> {
                if (edit.config.value == CarFunction.NIGHT_MODE.name) {
                    step = KeyBindingDialogStep.SET_ACTION
                } else {
                    paramsEntryStep = KeyBindingDialogStep.SET_CAR_FUNCTION
                    step = KeyBindingDialogStep.SET_CAR_FUNCTION
                }
            }

            KeyBindAction.CAR_FUNCTION_PANEL -> {
                if (context.requireDisplayOverlay()) {
                    val selected = CarFunction.parsePanel(edit.config.value, carModel)
                    val settings = PanelBindSettings.parse(edit.config.value)
                    appPanelMode = false
                    panelMaxFirst = settings.maxFirst
                    panelOffsetPx = settings.offsetPx
                    panelFunctions = selected.map { DraggableCarFunctionItem.Function(it) } +
                        DraggableCarFunctionItem.Divider +
                        panelCandidates.filter { it !in selected }
                            .map { DraggableCarFunctionItem.Function(it) }
                    paramsEntryStep = KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL
                    step = KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL
                }
            }

            // No detail step for this action - fall back to action selection
            KeyBindAction.APP_LAUNCHER,
            KeyBindAction.CAMERAS_360,
            KeyBindAction.TASK_MANAGER,
            KeyBindAction.RECENTS,
            KeyBindAction.ANDROID_BACK,
            KeyBindAction.ANDROID_HOME,
            KeyBindAction.YANDEX_NAVI_ALICE,
            KeyBindAction.NIGHT_MODE,
            KeyBindAction.NAVIGATE_TO_PAST_APP,
            KeyBindAction.FULLSCREEN_TO_SPLIT -> {
                step = KeyBindingDialogStep.SET_ACTION
            }
        }
    }

    suspend fun handleNaviMediaSwitch(appList: List<DeviceAppInfo>): Boolean {
        val candidates = appList.filter { it.packageName in NAVI_PKGS }

        return when (candidates.size) {
            0 -> {
                context.inMainToast(context.getString(R.string.kbd_navi_media_no_app))
                true
            }

            1 -> {
                withContext(Dispatchers.IO) {
                    val name = bind?.bind?.let { keyBindStorage.getBindName(it) }
                        ?: ""

                    keyBindStorage.saveBinds(
                        name,
                        KeyBindConfig(
                            action = naviMediaPickAction,
                            value = candidates.single().packageName
                        )
                    )
                }
                onDismiss()
                true
            }

            else -> false
        }
    }

    LaunchedEffect(step) {
        if (step != KeyBindingDialogStep.SET_SHORTCUT_PROVIDER) return@LaunchedEffect
        if (shortcutProviders != null) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            shortcutProviders = context.queryCreateShortcutProviders()
        }
    }

    LaunchedEffect(true) {
        withContext(Dispatchers.IO) {
            val installedApps = systemApps.getAllApps(APP_ICON_ROUND, false, APP_ICON_QUALITY)
            val loaded = installedApps.toAllDisplay().distinctBy { it.packageName }
            // Edit mode - preselect the app stored in the edited bind
            apps = if (editBind != null && editBind.config.action in listOf(
                    KeyBindAction.LAUNCH_APP,
                    KeyBindAction.NAVI_MEDIA_SWITCH,
                )
            ) {
                loaded.map { it.copy(isSelected = it.packageName == editBind.config.value) }
            } else loaded
        }
        // Debug test bind set, skipped in edit mode to keep the prefilled pattern
        if (BuildConfig.DEBUG && editBind == null) {
            bind = PickedKeyBind(
                title = "test",
                bind = DebugKeyBindHarness.shortClickTestPattern,
                keyTitles = mapOf(DebugKeyBindHarness.STUB_KEY_CODE to "Any key")
            )
        }
    }

    // Action area tap on the list - jump straight to the params step of the stored action
    LaunchedEffect(Unit) {
        if (editBind != null && editBind.initialSection == EditKeyBindSection.PARAMS) {
            // Navi media switch has conditional params - open action change instead of params
            if (editBind.config.action == KeyBindAction.NAVI_MEDIA_SWITCH) {
                step = KeyBindingDialogStep.SET_ACTION
            } else {
                openParamsEdit(editBind)
            }
        }
    }

    LaunchedEffect(step, apps, bind) {
        if (step != KeyBindingDialogStep.SET_NAVI_MEDIA_PICK) return@LaunchedEffect
        val list = apps ?: return@LaunchedEffect
        if (list.isEmpty()) return@LaunchedEffect
        handleNaviMediaSwitch(list)
    }

    // System back and the Back button both step to the previous screen of the flow
    val goBack = {
        // Params edit - return to the edit chooser instead of the add-flow chain
        if (editBind != null && step == paramsEntryStep) {
            paramsEntryStep = null
            step = KeyBindingDialogStep.EDIT_CHOOSE
        } else {
            when (step) {
                KeyBindingDialogStep.EDIT_CHOOSE -> onDismiss()
                KeyBindingDialogStep.SET_KEY_BIND -> if (editBind != null) {
                    bind = editBind.pattern.toPickedKeyBind(context)
                    step = KeyBindingDialogStep.EDIT_CHOOSE
                } else onDismiss()

                KeyBindingDialogStep.SET_ACTION -> step = if (editBind != null) {
                    KeyBindingDialogStep.EDIT_CHOOSE
                } else KeyBindingDialogStep.SET_KEY_BIND

                KeyBindingDialogStep.SET_CAR_FUNCTION -> step =
                    KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> step =
                    KeyBindingDialogStep.SET_CAR_FUNCTION

                KeyBindingDialogStep.SET_PANEL_SETTINGS -> step =
                    if (appPanelMode) KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER
                    else KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL

                KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE -> step =
                    KeyBindingDialogStep.SET_PANEL_SETTINGS

                KeyBindingDialogStep.SET_APP_PANEL_TIMING -> step =
                    KeyBindingDialogStep.SET_PANEL_SETTINGS

                KeyBindingDialogStep.SET_APP -> step = KeyBindingDialogStep.SET_ACTION
                KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> step =
                    KeyBindingDialogStep.SET_ACTION
                KeyBindingDialogStep.SET_CARPLAY_SCREEN -> step =
                    KeyBindingDialogStep.SET_ACTION
                KeyBindingDialogStep.SET_APP_PANEL_MODE -> step =
                    KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> step =
                    if (appPanelMode) KeyBindingDialogStep.SET_APP_PANEL_MODE
                    else KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> step =
                    KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER

                KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> step =
                    KeyBindingDialogStep.SET_APP_CAROUSEL_PICK

                KeyBindingDialogStep.SET_LINK -> step = KeyBindingDialogStep.SET_SHORTCUT_PROVIDER
                KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> step = KeyBindingDialogStep.SET_ACTION
                KeyBindingDialogStep.DRIVE_MODE_WARNING -> step =
                    KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> step =
                    KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> step =
                    KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD

                KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> step =
                    KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD

                KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> step =
                    KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> step =
                    KeyBindingDialogStep.SET_ACTION

                KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> step =
                    KeyBindingDialogStep.SET_ACTION
            }
        }
    }

    if (panelCalibrating) {
        val payload = if (appPanelMode) {
            AppPanelConfig(appPanelStepMode, carouselOrderedPackages).encode()
        } else {
            panelFunctions
                .takeWhile { it !is DraggableCarFunctionItem.Divider }
                .filterIsInstance<DraggableCarFunctionItem.Function>()
                .joinToString("|") { it.item.name }
        }
        RenderPanelCalibration(
            value = PanelBindSettings(panelMaxFirst, panelOffsetPx, payload).encode(),
            appPanel = appPanelMode,
            onResult = { offsetPx ->
                offsetPx?.let { panelOffsetPx = it }
                panelCalibrating = false
            }
        )
        return@BaseDialog
    }

    BackHandler(onBack = goBack)

    Column(modifier = Modifier.padding(top = 22.dp)) {
        Text(
            text = when (step) {
                KeyBindingDialogStep.EDIT_CHOOSE -> stringResource(R.string.kbd_edit_title)
                KeyBindingDialogStep.SET_KEY_BIND -> stringResource(R.string.kbd_title_keys)
                KeyBindingDialogStep.SET_ACTION -> stringResource(R.string.kbd_title_action)
                KeyBindingDialogStep.SET_CAR_FUNCTION -> stringResource(R.string.kbd_title_car_function)
                KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> stringResource(R.string.kbd_car_function_panel_title)
                KeyBindingDialogStep.SET_PANEL_SETTINGS -> stringResource(R.string.kbd_title_panel_settings)
                KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE -> stringResource(R.string.kbd_title_fn_panel_appearance)
                KeyBindingDialogStep.SET_APP_PANEL_TIMING -> stringResource(R.string.kbd_title_app_panel_timing)
                KeyBindingDialogStep.SET_APP -> stringResource(R.string.kbd_title_app)
                KeyBindingDialogStep.SET_LINK -> stringResource(R.string.selected_shortcut)
                KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> stringResource(R.string.shortcut)
                KeyBindingDialogStep.DRIVE_MODE_WARNING -> stringResource(R.string.attention)
                KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> stringResource(R.string.driving_mode_switch_type)
                KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> stringResource(R.string.switching)
                KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> stringResource(R.string.carousel)
                KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> stringResource(R.string.carousel)
                KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> stringResource(R.string.call)
                KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> stringResource(R.string.headlight_mode)
                KeyBindingDialogStep.SET_APP_PANEL_MODE -> stringResource(R.string.kbd_title_app_panel_mode)
                KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> stringResource(
                    if (appPanelMode) R.string.kbd_app_panel_title else R.string.kbd_title_app_carousel_pick
                )
                KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> stringResource(
                    if (appPanelMode) R.string.kbd_title_app_panel_order else R.string.kbd_title_app_carousel_order
                )
                KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> stringResource(R.string.kbd_title_app_carousel_autoplay)
                KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> stringResource(R.string.kbd_title_navi_media_pick)
                KeyBindingDialogStep.SET_CARPLAY_SCREEN -> stringResource(R.string.kbd_title_carplay_screen)
            },
            modifier = Modifier.padding(horizontal = 24.dp),
            color = AppTheme.colors.contentPrimary,
            style = AppTheme.typography.dialogTitle,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2
        )

        if (step !in listOf(
                KeyBindingDialogStep.DRIVE_MODE_WARNING,
                KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD
            )
        ) {
            Spacer(Modifier.height(5.dp))

            Text(
                text = when (step) {
                    KeyBindingDialogStep.EDIT_CHOOSE -> stringResource(R.string.kbd_edit_subtitle)
                    KeyBindingDialogStep.SET_KEY_BIND -> stringResource(R.string.kbd_desc_bind_keys)
                    KeyBindingDialogStep.SET_ACTION -> stringResource(R.string.kbd_desc_select_action)
                    KeyBindingDialogStep.SET_CAR_FUNCTION -> stringResource(R.string.kbd_desc_select_car_function)
                    KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> stringResource(R.string.kbd_desc_car_function_panel)
                    KeyBindingDialogStep.SET_PANEL_SETTINGS -> stringResource(R.string.kbd_desc_panel_settings)
                    KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE -> stringResource(R.string.kbd_desc_fn_panel_appearance)
                    KeyBindingDialogStep.SET_APP_PANEL_TIMING -> stringResource(R.string.kbd_desc_app_panel_timing)
                    KeyBindingDialogStep.SET_APP -> stringResource(R.string.kbd_desc_select_app)
                    KeyBindingDialogStep.SET_LINK -> stringResource(R.string.selected_shortcut_desc)
                    KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> stringResource(R.string.shortcut_desc)
                    KeyBindingDialogStep.DRIVE_MODE_WARNING -> ""
                    KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> ""
                    KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> stringResource(R.string.switching_desc)
                    KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> stringResource(R.string.drag_modes_to_switch)
                    KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> stringResource(R.string.audio_source_carousel_subtitle)
                    KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> stringResource(R.string.enter_phone_number)
                    KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> stringResource(R.string.drag_modes_to_switch)
                    KeyBindingDialogStep.SET_APP_PANEL_MODE -> stringResource(R.string.kbd_desc_app_panel_mode)
                    KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> stringResource(
                        if (appPanelMode) R.string.kbd_desc_app_panel_pick else R.string.kbd_desc_app_carousel_pick
                    )
                    KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> stringResource(
                        if (appPanelMode) R.string.kbd_desc_app_panel_order else R.string.kbd_desc_app_carousel_order
                    )
                    KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> stringResource(R.string.kbd_desc_app_carousel_autoplay)
                    KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> stringResource(R.string.kbd_desc_navi_media_pick)
                    KeyBindingDialogStep.SET_CARPLAY_SCREEN -> stringResource(R.string.kbd_desc_carplay_screen)
                },
                modifier = Modifier.padding(horizontal = 23.dp),
                color = AppTheme.colors.contentPrimary.copy(.4f),
                style = AppTheme.typography.dialogSubtitle
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Spacer(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(.1f))
        )

        when (step) {
            KeyBindingDialogStep.EDIT_CHOOSE -> editBind?.let { edit ->
                Column(
                    modifier = Modifier
                        .weight(1f, false)
                        .verticalScroll(rememberScrollState())
                ) {
                    val editOptions = remember {
                        listOf(EditOption.KEYS, EditOption.ACTION)
                    }

                    editOptions.forEach { option ->

                        if (option == editOptions.first()) {
                            Spacer(Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppTheme.colors.surfaceMenu)
                                .clickable {
                                    when (option) {
                                        EditOption.KEYS -> {
                                            paramsEntryStep = null
                                            step = KeyBindingDialogStep.SET_KEY_BIND
                                        }

                                        EditOption.ACTION -> {
                                            paramsEntryStep = null
                                            step = KeyBindingDialogStep.SET_ACTION
                                        }

                                        EditOption.PARAMS -> openParamsEdit(edit)
                                    }
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 23.dp),
                                    text = stringResource(
                                        when (option) {
                                            EditOption.KEYS -> R.string.kbd_edit_keys_title
                                            EditOption.ACTION -> R.string.kbd_edit_action_title
                                            EditOption.PARAMS -> R.string.kbd_edit_params_title
                                        }
                                    ),
                                    style = AppTheme.typography.screenTitle,
                                    color = AppTheme.colors.contentPrimary
                                )

                                Spacer(Modifier.height(5.dp))

                                Text(
                                    text = stringResource(
                                        when (option) {
                                            EditOption.KEYS -> R.string.kbd_edit_keys_desc
                                            EditOption.ACTION -> R.string.kbd_edit_action_desc
                                            EditOption.PARAMS -> R.string.kbd_edit_params_desc
                                        }
                                    ),
                                    modifier = Modifier.padding(horizontal = 23.dp),
                                    color = AppTheme.colors.contentPrimary.copy(.4f),
                                    style = AppTheme.typography.dialogSubtitle
                                )
                            }
                            Spacer(Modifier.width(20.dp))
                        }

                        if (option == editOptions.last()) {
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_KEY_BIND -> {

                LifecycleStartEffect(Unit) {
                    GlobalState.keyBindingMode.value = true
                    onStopOrDispose {
                        GlobalState.keyBindingMode.value = false
                    }
                }

                // Intercept key
                ObserveAsEvents(GlobalState.keyBindingFlow) { keyBind ->
                    if (!wheelScrollEnabled && keyBind.usesVolumeWheel()) return@ObserveAsEvents
                    bind = keyBind.toPickedKeyBind(context)
                }

                val isLandscape = rememberIsLandscape()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, false)
                        .verticalScroll(rememberScrollState())
                        .then(
                            if (isLandscape) Modifier else {
                                Modifier.heightIn(min = 180.dp)
                            }
                        )
                        .padding(vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    bind?.let { b ->
                        Text(
                            text = b.title,
                            modifier = Modifier.padding(horizontal = 23.dp),
                            color = AppTheme.colors.contentPrimary.copy(.9f),
                            style = AppTheme.typography.dialogTitle
                        )

                        Spacer(Modifier.height(24.dp))

                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                b.keyTitles.forEach { (code, title) ->
                                    BaseButton(
                                        title = title,
                                        backgroundColor = AppTheme.colors.surfaceMenu,
                                        enable = false
                                    ) { }

                                    if (b.keyTitles.keys.last() != code) {
                                        Text(
                                            text = "+",
                                            modifier = Modifier.padding(horizontal = 23.dp),
                                            color = AppTheme.colors.contentPrimary,
                                            style = AppTheme.typography.cardFormatTitle
                                        )
                                    }

                                }
                            }
                        }

                        val hint = when {
                            !wheelScrollEnabled && b.bind.usesVolumeWheel() -> null
                            BuildConfig.DEBUG && b.bind == DebugKeyBindHarness.shortClickTestPattern ->
                                stringResource(R.string.kbd_hint_mute)
                            else -> context.resolveKeyBindHint(b.bind)
                        }
                        if (hint != null) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = hint,
                                modifier = Modifier.padding(horizontal = 23.dp),
                                color = AppTheme.colors.contentPrimary.copy(.4f),
                                style = AppTheme.typography.dialogSubtitle,
                                textAlign = TextAlign.Center
                            )
                        }
                    } ?: run {
                        Text(
                            text = stringResource(R.string.press_buttons),
                            modifier = Modifier.padding(horizontal = 23.dp),
                            color = AppTheme.colors.contentPrimary.copy(.4f),
                            style = AppTheme.typography.dialogSubtitle
                        )
                    }
                }
            }

            KeyBindingDialogStep.SET_ACTION -> Column(
                modifier = Modifier
                    .weight(1f, false)
                    .verticalScroll(rememberScrollState())
            ) {

                actions.forEach { action ->

                    if (action == actions.first()) {
                        Spacer(Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppTheme.colors.surfaceMenu)
                            .clickable {
                                when (action) {
                                    KeyBindingDialogActions.CAR_FUNCTIONS -> {
                                        appPanelMode = false
                                        panelMaxFirst = true
                                        panelOffsetPx = 0
                                        step = KeyBindingDialogStep.SET_CAR_FUNCTION
                                    }

                                    KeyBindingDialogActions.APP_LAUNCH -> {
                                        step = KeyBindingDialogStep.SET_APP
                                    }

                                    KeyBindingDialogActions.APP_CAROUSEL -> {
                                        carouselPickSelected = emptySet()
                                        carouselOrderedPackages = emptyList()
                                        carouselAutoplayByPackage = emptyMap()
                                        appPanelMode = false
                                        step = KeyBindingDialogStep.SET_APP_CAROUSEL_PICK
                                    }

                                    KeyBindingDialogActions.APP_PANEL -> {
                                        if (context.requireDisplayOverlay()) {
                                            val existingPanel = editBind
                                                ?.takeIf { it.config.action == KeyBindAction.APP_PANEL }
                                            if (existingPanel != null) {
                                                openParamsEdit(existingPanel)
                                                paramsEntryStep = null
                                            } else {
                                                carouselPickSelected = emptySet()
                                                carouselOrderedPackages = emptyList()
                                                carouselAutoplayByPackage = emptyMap()
                                                appPanelMode = true
                                                appPanelStepMode = false
                                                panelMaxFirst = true
                                                panelOffsetPx = 0
                                                step = KeyBindingDialogStep.SET_APP_PANEL_MODE
                                            }
                                        }
                                    }

                                    KeyBindingDialogActions.NAVI_MEDIA_SWITCH -> {
                                        naviMediaPickAction = KeyBindAction.NAVI_MEDIA_SWITCH
                                        val appList = apps
                                        if (appList == null) {
                                            step = KeyBindingDialogStep.SET_NAVI_MEDIA_PICK
                                        } else {
                                            scope.launch {
                                                if (!handleNaviMediaSwitch(appList)) {
                                                    apps = appList.map { it.copy(isSelected = false) }
                                                    step = KeyBindingDialogStep.SET_NAVI_MEDIA_PICK
                                                }
                                            }
                                        }
                                    }

                                    KeyBindingDialogActions.FULLSCREEN_TO_SPLIT -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.FULLSCREEN_TO_SPLIT,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.LINK_LAUNCH -> {
                                        shortcutProviders = null
                                        step = KeyBindingDialogStep.SET_SHORTCUT_PROVIDER
                                    }

                                    KeyBindingDialogActions.APP_LAUNCHER -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.APP_LAUNCHER,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.DRIVE_MODE_CHOOSE -> {
                                        step = KeyBindingDialogStep.DRIVE_MODE_WARNING
                                    }

                                    KeyBindingDialogActions.AUDIO_SOURCE_CHOOSE -> {
                                        step = KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE
                                    }

                                    KeyBindingDialogActions.PHONE_CALL -> {
                                        step = KeyBindingDialogStep.SET_CALL_PHONE_NUMBER
                                    }

                                    KeyBindingDialogActions.CAMERAS_360 -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.CAMERAS_360,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.CARPLAY_LAUNCH -> {
                                        carplayScreenSelected = 0
                                        step = KeyBindingDialogStep.SET_CARPLAY_SCREEN
                                    }

                                    KeyBindingDialogActions.TASK_MANAGER -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.TASK_MANAGER,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.RECENTS -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.RECENTS,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.ANDROID_BACK -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.ANDROID_BACK,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.ANDROID_HOME -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.ANDROID_HOME,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.YANDEX_NAVI_ALICE -> scope.launch(Dispatchers.IO) {
                                        val pattern = bind?.bind ?: return@launch
                                        keyBindStorage.saveBinds(
                                            keyBindStorage.getBindName(pattern),
                                            KeyBindConfig(action = KeyBindAction.YANDEX_NAVI_ALICE, value = "")
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.NIGHT_MODE -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.CAR_FUNCTION,
                                                value = CarFunction.NIGHT_MODE.name
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.NAVIGATE_TO_PAST_APP -> scope.launch(Dispatchers.IO) {
                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.NAVIGATE_TO_PAST_APP,
                                                value = ""
                                            )
                                        )
                                        onDismiss()
                                    }

                                    KeyBindingDialogActions.CAR_LAMP -> {
                                        if (context.requireDisplayOverlay()) {
                                            step = KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP
                                        }
                                    }
                                }
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 23.dp),
                                text = when (action) {
                                    KeyBindingDialogActions.CAR_FUNCTIONS -> stringResource(R.string.kbd_car_functions_title)
                                    KeyBindingDialogActions.APP_LAUNCH -> stringResource(R.string.kbd_action_launch_title)

                                    KeyBindingDialogActions.APP_CAROUSEL -> stringResource(R.string.kbd_app_carousel_action_title)
                                    KeyBindingDialogActions.APP_PANEL -> stringResource(R.string.kbd_app_panel_title)

                                    KeyBindingDialogActions.NAVI_MEDIA_SWITCH -> stringResource(R.string.kbd_navi_media_switch_title)

                                    KeyBindingDialogActions.FULLSCREEN_TO_SPLIT -> stringResource(R.string.kbd_fullscreen_to_split_title)

                                    KeyBindingDialogActions.LINK_LAUNCH -> stringResource(R.string.launch_shortcut)

                                    KeyBindingDialogActions.APP_LAUNCHER -> stringResource(R.string.launcher_name)

                                    KeyBindingDialogActions.DRIVE_MODE_CHOOSE -> stringResource(R.string.driving_mode_change)

                                    KeyBindingDialogActions.AUDIO_SOURCE_CHOOSE -> stringResource(R.string.audio_source_change)

                                    KeyBindingDialogActions.PHONE_CALL -> stringResource(R.string.call)

                                    KeyBindingDialogActions.CAMERAS_360 -> stringResource(R.string.circle_cameras)

                                    KeyBindingDialogActions.CARPLAY_LAUNCH -> stringResource(R.string.kbd_carplay_launch_title)

                                    KeyBindingDialogActions.TASK_MANAGER -> "[ADB] ${stringResource(R.string.recents)}"

                                    KeyBindingDialogActions.RECENTS -> stringResource(R.string.running_apps)

                                    KeyBindingDialogActions.ANDROID_BACK -> stringResource(R.string.back)

                                    KeyBindingDialogActions.ANDROID_HOME -> stringResource(R.string.home)

                                    KeyBindingDialogActions.YANDEX_NAVI_ALICE -> stringResource(R.string.kbd_navi_alice_title)

                                    KeyBindingDialogActions.NIGHT_MODE -> stringResource(R.string.night_mode)

                                    KeyBindingDialogActions.NAVIGATE_TO_PAST_APP -> stringResource(R.string.return_to_previous_app)

                                    KeyBindingDialogActions.CAR_LAMP -> stringResource(R.string.headlight_mode)
                                },
                                style = AppTheme.typography.screenTitle,
                                color = AppTheme.colors.contentPrimary
                            )

                            Spacer(Modifier.height(5.dp))

                            Text(
                                text = when (action) {
                                    KeyBindingDialogActions.CAR_FUNCTIONS -> stringResource(R.string.kbd_car_functions_desc)
                                    KeyBindingDialogActions.APP_LAUNCH -> stringResource(R.string.kbd_action_launch_desc)

                                    KeyBindingDialogActions.APP_CAROUSEL -> stringResource(R.string.kbd_app_carousel_action_desc)
                                    KeyBindingDialogActions.APP_PANEL -> stringResource(R.string.kbd_app_panel_desc)

                                    KeyBindingDialogActions.NAVI_MEDIA_SWITCH -> stringResource(R.string.kbd_navi_media_switch_desc)

                                    KeyBindingDialogActions.FULLSCREEN_TO_SPLIT -> stringResource(R.string.kbd_fullscreen_to_split_desc)

                                    KeyBindingDialogActions.LINK_LAUNCH -> stringResource(R.string.launch_shortcut_desc)

                                    KeyBindingDialogActions.APP_LAUNCHER -> stringResource(R.string.app_launcher_toggle_desc)

                                    KeyBindingDialogActions.DRIVE_MODE_CHOOSE -> stringResource(R.string.driving_mode_switch)

                                    KeyBindingDialogActions.AUDIO_SOURCE_CHOOSE -> stringResource(R.string.audio_source_switching)

                                    KeyBindingDialogActions.PHONE_CALL -> stringResource(R.string.call_number_desc)

                                    KeyBindingDialogActions.CAMERAS_360 -> stringResource(R.string.circle_cameras_desc)

                                    KeyBindingDialogActions.CARPLAY_LAUNCH -> stringResource(R.string.kbd_carplay_launch_desc)

                                    KeyBindingDialogActions.TASK_MANAGER -> stringResource(R.string.recents_action_description)

                                    KeyBindingDialogActions.RECENTS -> stringResource(R.string.running_apps_desc)

                                    KeyBindingDialogActions.ANDROID_BACK -> stringResource(R.string.back_action_simulation)

                                    KeyBindingDialogActions.ANDROID_HOME -> stringResource(R.string.home_action_simulation)

                                    KeyBindingDialogActions.YANDEX_NAVI_ALICE -> stringResource(R.string.kbd_navi_alice_desc)

                                    KeyBindingDialogActions.NIGHT_MODE -> stringResource(R.string.night_mode_desc)

                                    KeyBindingDialogActions.NAVIGATE_TO_PAST_APP -> stringResource(R.string.return_to_previous_app_desc)

                                    KeyBindingDialogActions.CAR_LAMP -> stringResource(R.string.headlight_mode_desc)
                                },
                                modifier = Modifier.padding(horizontal = 23.dp),
                                color = AppTheme.colors.contentPrimary.copy(.4f),
                                style = AppTheme.typography.dialogSubtitle
                            )
                        }
                        Spacer(Modifier.width(20.dp))
                    }

                    if (action == actions.last()) {
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            KeyBindingDialogStep.SET_CAR_FUNCTION -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                fun saveCarFunction(function: CarFunction) {
                    scope.launch(Dispatchers.IO) {
                        val name = bind?.bind
                            ?.let { keyBindStorage.getBindName(it) }
                            ?: ""

                        keyBindStorage.saveBinds(
                            name, KeyBindConfig(
                                action = KeyBindAction.CAR_FUNCTION,
                                value = function.name
                            )
                        )
                        onDismiss()
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppTheme.colors.surfaceMenu)
                        .clickable {
                            if (context.requireDisplayOverlay()) {
                                val existingPanel = editBind
                                    ?.takeIf { it.config.action == KeyBindAction.CAR_FUNCTION_PANEL }
                                if (existingPanel != null) {
                                    openParamsEdit(existingPanel)
                                    paramsEntryStep = null
                                } else {
                                    step = KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 23.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.kbd_car_function_panel_title),
                            color = AppTheme.colors.contentPrimary,
                            style = AppTheme.typography.screenTitle,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = stringResource(R.string.kbd_car_function_panel_desc),
                            color = AppTheme.colors.contentPrimary.copy(.4f),
                            style = AppTheme.typography.dialogSubtitle
                        )
                    }
                    Spacer(Modifier.width(20.dp))
                }
                Spacer(
                    Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(.05f))
                )

                carFunctions.forEach { function ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppTheme.colors.surfaceMenu)
                            .height(IntrinsicSize.Min)
                            .clickable { saveCarFunction(function) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 23.dp, vertical = 16.dp)
                        ) {
                            Text(
                                text = stringResource(function.titleRes),
                                color = AppTheme.colors.contentPrimary,
                                style = AppTheme.typography.screenTitle,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2
                            )

                            function.descRes?.let {
                                Spacer(Modifier.height(5.dp))

                                Text(
                                    text = stringResource(it),
                                    color = AppTheme.colors.contentPrimary.copy(.4f),
                                    style = AppTheme.typography.dialogSubtitle
                                )
                            }
                        }

                        if (
                            function.hasConfigurableDefaultLevel() ||
                            function.hasClimateSettings() ||
                            function.hasSeatMemorySettings(carModel)
                        ) {
                            Spacer(
                                Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .padding(vertical = 20.dp)
                                    .background(AppTheme.colors.contentPrimary.copy(.04f))
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(80.dp)
                                    .clickable {
                                        when {
                                            function.hasClimateSettings() ->
                                                showClimateSettingsDialog = true
                                            function.hasSeatMemorySettings(carModel) ->
                                                showSeatMemoryModeDialog = true
                                            else -> defaultLevelFunction = function
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_settings),
                                    contentDescription = null,
                                    tint = AppTheme.colors.contentAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        } else {
                            Spacer(Modifier.width(20.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            KeyBindingDialogStep.SET_APP -> if (apps == null || apps?.isEmpty() == true) {
                RenderScan()
            } else {

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    item(key = -1) {
                        Spacer(
                            Modifier
                                .height(.8.dp)
                        )
                    }
                    itemsIndexed(
                        items = apps as List<DeviceAppInfo>,
                        key = { index, _ -> index }
                    ) { _, item ->

                        fun selectSelect() {
                            apps = (apps as List<DeviceAppInfo>).map {
                                if (item.packageName == it.packageName) {
                                    it.copy(isSelected = true)
                                } else it.copy(isSelected = false)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            selectSelect()
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp)
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width(16.dp))

                            item.icon.let { icon ->
                                DrawableImage(
                                    icon = icon,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                            }

                            Column {
                                Text(
                                    text = item.appName,
                                    style = AppTheme.typography.dialogListTitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary
                                )
                                Text(
                                    text = item.packageName,
                                    style = AppTheme.typography.dialogSubtitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary.copy(.5f)
                                )
                            }

                            Spacer(Modifier.weight(1f))

                            RadioButton(
                                selected = (item.isSelected),
                                onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            selectSelect()
                                        }
                                    }
                                },
                                colors = RadioButtonColors(
                                    selectedColor = AppTheme.colors.contentAccent.copy(.8f),
                                    unselectedColor = AppTheme.colors.contentPrimary.copy(
                                        .3f
                                    ),
                                    disabledSelectedColor = AppTheme.colors.contentPrimary.copy(
                                        .3f
                                    ),
                                    disabledUnselectedColor = AppTheme.colors.contentPrimary.copy(
                                        .3f
                                    )
                                )
                            )

                            Spacer(Modifier.width(12.dp))
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> {
                val naviApps = remember(apps) {
                    apps?.filter { it.packageName in NAVI_PKGS }
                        ?.sortedBy { it.appName.lowercase() }
                        ?: emptyList()
                }
                if (apps == null || apps?.isEmpty() == true) {
                    RenderScan()
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        item(key = -1) {
                            Spacer(
                                Modifier
                                    .height(.8.dp)
                            )
                        }
                        itemsIndexed(
                            items = naviApps,
                            key = { _, item -> item.packageName }
                        ) { _, item ->

                            fun selectSelect() {
                                apps = (apps as List<DeviceAppInfo>).map {
                                    if (item.packageName == it.packageName) {
                                        it.copy(isSelected = true)
                                    } else it.copy(isSelected = false)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            withContext(Dispatchers.Default) {
                                                selectSelect()
                                            }
                                        }
                                    }
                                    .padding(vertical = 8.dp)
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(16.dp))

                                item.icon.let { icon ->
                                    DrawableImage(
                                        icon = icon,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column {
                                    Text(
                                        text = item.appName,
                                        style = AppTheme.typography.dialogListTitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary
                                    )
                                    Text(
                                        text = item.packageName,
                                        style = AppTheme.typography.dialogSubtitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary.copy(.5f)
                                    )
                                }

                                Spacer(Modifier.weight(1f))

                                RadioButton(
                                    selected = (item.isSelected),
                                    onClick = {
                                        scope.launch {
                                            withContext(Dispatchers.Default) {
                                                selectSelect()
                                            }
                                        }
                                    },
                                    colors = RadioButtonColors(
                                        selectedColor = AppTheme.colors.contentAccent.copy(.8f),
                                        unselectedColor = AppTheme.colors.contentPrimary.copy(
                                            .3f
                                        ),
                                        disabledSelectedColor = AppTheme.colors.contentPrimary.copy(
                                            .3f
                                        ),
                                        disabledUnselectedColor = AppTheme.colors.contentPrimary.copy(
                                            .3f
                                        )
                                    )
                                )

                                Spacer(Modifier.width(12.dp))
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_CARPLAY_SCREEN -> {
                val carplayScreenOptions = remember {
                    listOf(
                        Triple(
                            0,
                            R.string.kbd_carplay_screen_main,
                            R.string.kbd_carplay_screen_main_desc
                        ),
                        Triple(
                            1,
                            R.string.kbd_carplay_screen_music,
                            R.string.kbd_carplay_screen_music_desc
                        ),
                        Triple(
                            2,
                            R.string.kbd_carplay_screen_now_playing,
                            R.string.kbd_carplay_screen_now_playing_desc
                        ),
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    item(key = -1) {
                        Spacer(
                            Modifier
                                .height(.8.dp)
                        )
                    }
                    itemsIndexed(
                        items = carplayScreenOptions,
                        key = { _, t -> t.first }
                    ) { _, option ->
                        val id = option.first
                        val titleRes = option.second
                        val subtitleRes = option.third

                        fun selectScreen() {
                            carplayScreenSelected = id
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            selectScreen()
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp)
                                .padding(start = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width(16.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(titleRes),
                                    style = AppTheme.typography.dialogListTitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary
                                )
                                Text(
                                    text = stringResource(subtitleRes),
                                    style = AppTheme.typography.dialogSubtitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 2,
                                    color = AppTheme.colors.contentPrimary.copy(.5f)
                                )
                            }

                            Spacer(Modifier.weight(1f))

                            RadioButton(
                                selected = (id == carplayScreenSelected),
                                onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            selectScreen()
                                        }
                                    }
                                },
                                colors = RadioButtonColors(
                                    selectedColor = AppTheme.colors.contentAccent.copy(.8f),
                                    unselectedColor = AppTheme.colors.contentPrimary.copy(
                                        .3f
                                    ),
                                    disabledSelectedColor = AppTheme.colors.contentPrimary.copy(
                                        .3f
                                    ),
                                    disabledUnselectedColor = AppTheme.colors.contentPrimary.copy(
                                        .3f
                                    )
                                )
                            )

                            Spacer(Modifier.width(12.dp))
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_PANEL_SETTINGS -> Column(
                modifier = Modifier
                    .weight(1f, false)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(10.dp))
                if (!appPanelMode) {
                    RenderSwitcher(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        title = stringResource(R.string.car_function_max_first),
                        subtitle = stringResource(R.string.car_function_max_first_desc),
                        value = panelMaxFirst,
                        groupDivider = false,
                        onChange = { panelMaxFirst = it }
                    )
                }
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { panelCalibrating = true }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 23.dp),
                        text = stringResource(R.string.kbd_panel_adjust_position),
                        style = AppTheme.typography.screenTitle,
                        color = AppTheme.colors.contentPrimary
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        modifier = Modifier.padding(horizontal = 23.dp),
                        text = if (panelOffsetPx == 0) {
                            stringResource(R.string.kbd_panel_adjust_position_desc)
                        } else {
                            stringResource(R.string.kbd_panel_position_offset, panelOffsetPx)
                        },
                        color = AppTheme.colors.contentPrimary.copy(.4f),
                        style = AppTheme.typography.dialogSubtitle
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE,
            KeyBindingDialogStep.SET_APP_PANEL_TIMING -> Column(
                modifier = Modifier
                    .weight(1f, false)
                    .verticalScroll(rememberScrollState())
            ) {
                FnPanelFinalStep(
                    dataStore = dataStore,
                    showAppStepDelay = step == KeyBindingDialogStep.SET_APP_PANEL_TIMING,
                    showFnSettings = step == KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE,
                    itemSpacing = if (step == KeyBindingDialogStep.SET_APP_PANEL_TIMING) {
                        38.dp
                    } else {
                        16.dp
                    },
                )
            }

            KeyBindingDialogStep.SET_APP_PANEL_MODE -> Column(
                modifier = Modifier
                    .weight(1f, false)
                    .verticalScroll(rememberScrollState())
            ) {
                val modeOptions = remember {
                    listOf(
                        Triple(true, R.string.kbd_app_panel_mode_step, R.string.kbd_app_panel_mode_step_desc),
                        Triple(false, R.string.kbd_app_panel_mode_free, R.string.kbd_app_panel_mode_free_desc)
                    )
                }

                modeOptions.forEach { (mode, titleRes, descRes) ->
                    if (mode == modeOptions.first().first) {
                        Spacer(Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppTheme.colors.surfaceMenu)
                            .clickable {
                                appPanelStepMode = mode
                                step = KeyBindingDialogStep.SET_APP_CAROUSEL_PICK
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 23.dp),
                                text = stringResource(titleRes),
                                style = AppTheme.typography.screenTitle,
                                color = AppTheme.colors.contentPrimary
                            )

                            Spacer(Modifier.height(5.dp))

                            Text(
                                text = stringResource(descRes),
                                modifier = Modifier.padding(horizontal = 23.dp),
                                color = AppTheme.colors.contentPrimary.copy(.4f),
                                style = AppTheme.typography.dialogSubtitle
                            )
                        }
                        Spacer(Modifier.width(20.dp))
                    }

                    if (mode == modeOptions.last().first) {
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> if (apps == null || apps?.isEmpty() == true) {
                RenderScan()
            } else {

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    item(key = -1) {
                        Spacer(
                            Modifier
                                .height(.8.dp)
                        )
                    }
                    itemsIndexed(
                        items = apps as List<DeviceAppInfo>,
                        key = { index, _ -> index }
                    ) { _, item ->

                        fun setSelected(checked: Boolean) {
                            carouselPickSelected =
                                if (checked) carouselPickSelected + item.packageName
                                else carouselPickSelected - item.packageName
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { setSelected(item.packageName !in carouselPickSelected) }
                                .padding(vertical = 8.dp)
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width(16.dp))

                            item.icon.let { icon ->
                                DrawableImage(
                                    icon = icon,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                            }

                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.appName,
                                    style = AppTheme.typography.dialogListTitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary
                                )
                                Text(
                                    text = item.packageName,
                                    style = AppTheme.typography.dialogSubtitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary.copy(.5f)
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            ProfileSwitch(
                                checked = item.packageName in carouselPickSelected,
                                onCheckedChange = { checked -> setSelected(checked) }
                            )

                            Spacer(Modifier.width(12.dp))
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> {
                val lazyListState = rememberLazyListState()
                val reorderableLazyListState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        val fromIdx = from.index
                        val toIdx = to.index
                        val cur = carouselOrderedPackages
                        if (fromIdx !in cur.indices || toIdx !in cur.indices || fromIdx == toIdx) return@rememberReorderableLazyListState
                        carouselOrderedPackages = cur.toMutableList().apply {
                            val moved = removeAt(fromIdx)
                            val insertAt = if (toIdx > fromIdx) toIdx else toIdx
                            add(insertAt, moved)
                        }
                    }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    state = lazyListState
                ) {
                    itemsIndexed(
                        items = carouselOrderedPackages,
                        key = { _, pkg -> pkg }
                    ) { index, pkg ->
                        val item = apps?.find { it.packageName == pkg }
                        ReorderableItem(
                            state = reorderableLazyListState,
                            key = pkg
                        ) { _ ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AppTheme.colors.surfaceBackground)
                                    .padding(vertical = 12.dp)
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(24.dp))

                                item?.icon?.let { icon ->
                                    DrawableImage(
                                        icon = icon,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${index + 1}. ${item?.appName ?: pkg}",
                                        style = AppTheme.typography.cardTitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary
                                    )

                                    Spacer(Modifier.height(4.dp))

                                    Text(
                                        text = pkg,
                                        style = AppTheme.typography.idTitle,
                                        color = AppTheme.colors.contentPrimary.copy(.5f)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .draggableHandle()
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(Modifier.width(36.dp))

                                    Icon(
                                        painter = painterResource(R.drawable.ic_drag_handle),
                                        contentDescription = null,
                                        tint = AppTheme.colors.contentPrimary.copy(.5f),
                                        modifier = Modifier
                                            .size(36.dp)
                                    )

                                    Spacer(Modifier.width(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    item(key = -1) {
                        Spacer(Modifier.height(.8.dp))
                    }
                    itemsIndexed(
                        items = carouselOrderedPackages,
                        key = { _, pkg -> pkg }
                    ) { _, pkg ->
                        val item = apps?.find { it.packageName == pkg }

                        fun setAutoplay(checked: Boolean) {
                            carouselAutoplayByPackage =
                                carouselAutoplayByPackage + (pkg to checked)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { setAutoplay(carouselAutoplayByPackage[pkg] != true) }
                                .padding(vertical = 8.dp)
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width(16.dp))

                            item?.icon?.let { icon ->
                                DrawableImage(
                                    icon = icon,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                            }

                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item?.appName ?: pkg,
                                    style = AppTheme.typography.dialogListTitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary
                                )
                                Text(
                                    text = pkg,
                                    style = AppTheme.typography.dialogSubtitle,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                    color = AppTheme.colors.contentPrimary.copy(.5f)
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            ProfileSwitch(
                                checked = carouselAutoplayByPackage[pkg] == true,
                                onCheckedChange = { checked -> setAutoplay(checked) }
                            )

                            Spacer(Modifier.width(12.dp))
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> {
                val providers = shortcutProviders
                if (providers == null) {
                    RenderScan()
                } else if (providers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_such_shortcut),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        color = AppTheme.colors.contentPrimary.copy(.6f),
                        style = AppTheme.typography.dialogSubtitle
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        item(key = -1) {
                            Spacer(Modifier.height(.8.dp))
                        }
                        itemsIndexed(
                            items = providers,
                            key = { _, item -> "${item.packageName}/${item.activityName}" }
                        ) { _, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching { pickShortcut.launch(item.createIntent()) }
                                    }
                                    .padding(vertical = 8.dp)
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(16.dp))

                                item.icon?.let { icon ->
                                    DrawableImage(
                                        icon = icon,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = AppTheme.typography.dialogListTitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary
                                    )
                                    Text(
                                        text = item.packageName,
                                        style = AppTheme.typography.dialogSubtitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary.copy(.5f)
                                    )
                                }

                                Spacer(Modifier.width(12.dp))
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_LINK -> link?.let { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(24.dp))

                    item.icon?.let { icon ->
                        AsyncImage(
                            model = icon,
                            contentDescription = null,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(Modifier.width(16.dp))
                    }

                    Column {
                        Text(
                            text = item.title,
                            style = AppTheme.typography.dialogListTitle,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            color = AppTheme.colors.contentPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.subtitle,
                            style = AppTheme.typography.dialogSubtitle,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            color = AppTheme.colors.contentPrimary.copy(.5f)
                        )
                    }
                    Spacer(Modifier.width(24.dp))
                }
            }

            KeyBindingDialogStep.DRIVE_MODE_WARNING -> Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                text = stringResource(R.string.custom_driving_modes_warning),
                style = AppTheme.typography.dialogListTitle,
                color = AppTheme.colors.contentPrimary
            )

            KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> Column(Modifier.fillMaxWidth()) {
                dmActions.forEach { dmAction ->
                if (dmAction == dmActions.first()) {
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppTheme.colors.surfaceMenu)
                        .clickable {
                            when (dmAction) {
                                DriveModeAction.SWITCHING -> step =
                                    KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE

                                DriveModeAction.CAROUSEL -> step =
                                    KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE
                            }
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 23.dp),
                            text = when (dmAction) {
                                DriveModeAction.SWITCHING -> stringResource(R.string.switching)

                                DriveModeAction.CAROUSEL -> stringResource(R.string.carousel)
                            },
                            style = AppTheme.typography.screenTitle,
                            color = AppTheme.colors.contentPrimary
                        )

                        Spacer(Modifier.height(5.dp))

                        Text(
                            text = when (dmAction) {
                                DriveModeAction.SWITCHING -> stringResource(R.string.switching_desc)

                                DriveModeAction.CAROUSEL -> stringResource(R.string.carousel_desc)
                            },
                            modifier = Modifier.padding(horizontal = 23.dp),
                            color = AppTheme.colors.contentPrimary.copy(.4f),
                            style = AppTheme.typography.dialogSubtitle
                        )
                    }
                    Spacer(Modifier.width(20.dp))
                }

                if (dmAction == dmActions.last()) {
                    Spacer(Modifier.height(10.dp))
                }
            }
            }

            KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> {
                val driveModes by remember { mutableStateOf(DISPLAY_DRIVE_MODES) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    item(key = -1) {
                        Spacer(
                            Modifier
                                .height(.8.dp)
                        )
                    }
                    itemsIndexed(
                        items = driveModes,
                        key = { _, item -> item.id }
                    ) { _, item ->

                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dmToggleSelected = item }
                                    .padding(vertical = 12.dp)
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(24.dp))

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.displayName,
                                        style = AppTheme.typography.cardTitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary
                                    )

                                    Spacer(Modifier.height(4.dp))

                                    Text(
                                        text = stringResource(item.description),
                                        style = AppTheme.typography.idTitle,
                                        color = AppTheme.colors.contentPrimary.copy(.5f)
                                    )
                                }

                                Spacer(Modifier.width(16.dp))

                                RadioButton(
                                    selected = (item == dmToggleSelected),
                                    onClick = { dmToggleSelected = item },
                                    colors = RadioButtonColors(
                                        selectedColor = AppTheme.colors.contentAccent.copy(.8f),
                                        unselectedColor = AppTheme.colors.contentPrimary.copy(
                                            .3f
                                        ),
                                        disabledSelectedColor = AppTheme.colors.contentPrimary.copy(
                                            .3f
                                        ),
                                        disabledUnselectedColor = AppTheme.colors.contentPrimary.copy(
                                            .3f
                                        )
                                    )
                                )

                                Spacer(Modifier.width(12.dp))
                            }

                            if (item.id == CarPropertyValue.DRIVE_MODE_SELECTION_ECO) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .background(AppTheme.colors.surfaceMenu)
                                ) {
                                    Text(
                                        modifier = Modifier
                                            .padding(top = 16.dp, bottom = 12.dp)
                                            .padding(horizontal = 24.dp),
                                        text = stringResource(R.string.additional),
                                        style = AppTheme.typography.sourceType.copy(fontSize = 11.sp),
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> {

                LaunchedEffect(Unit) {
                    // Skip default init when the list is prefilled by params edit
                    if (carouselDriveModes.isEmpty()) {
                        val dmList = DISPLAY_DRIVE_MODES.map {
                            DraggableDMItem.DriveMode(
                                index = 0,
                                item = it,
                                showPos = false
                            )
                        }
                        carouselDriveModes = listOf(DraggableDMItem.Divider) + dmList
                    }
                }

                val lazyListState = rememberLazyListState()
                val reorderableLazyListState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        val fromIdx = from.index
                        val toIdx = to.index

                        if (fromIdx !in carouselDriveModes.indices || toIdx !in carouselDriveModes.indices || fromIdx == toIdx) return@rememberReorderableLazyListState

                        carouselDriveModes = carouselDriveModes.toMutableList().apply {
                            val moved = removeAt(fromIdx)
                            val insertAt = if (toIdx > fromIdx) toIdx else toIdx
                            add(insertAt, moved)
                        }.toList()
                    }

                var dividerIndex by remember { mutableIntStateOf(0) }
                LaunchedEffect(dividerIndex) {
                    carouselDriveModes = carouselDriveModes.mapIndexed { i, item ->
                        if (item is DraggableDMItem.DriveMode) {
                            if (i < dividerIndex) {
                                item.copy(showPos = true)
                            } else {
                                item.copy(showPos = false)
                            }
                        } else item
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    state = lazyListState
                ) {
                    itemsIndexed(
                        items = carouselDriveModes,
                        key = { _, item ->
                            when (item) {
                                DraggableDMItem.Divider -> -1
                                is DraggableDMItem.DriveMode -> item.item.id
                            }
                        }
                    ) { index, item ->

                        when (item) {
                            DraggableDMItem.Divider -> {
                                ReorderableItem(
                                    state = reorderableLazyListState,
                                    key = -1
                                ) { _ ->
                                    LaunchedEffect(index) {
                                        dividerIndex = index
                                    }

                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .background(AppTheme.colors.surfaceMenu), // alt AppTheme.colors.surfaceSettingsLayer1
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {

                                        Spacer(Modifier.width(24.dp))

                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .offset(y = 1.dp)
                                        )

                                        Spacer(Modifier.width(6.dp))

                                        Text(
                                            modifier = Modifier
                                                .padding(end = 24.dp)
                                                .padding(vertical = 16.dp),
                                            text = stringResource(if (index == 0) R.string.drag_up else R.string.active_modes),
                                            style = AppTheme.typography.sourceType.copy(fontSize = 11.sp),
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )
                                    }
                                }
                            }

                            is DraggableDMItem.DriveMode -> ReorderableItem(
                                state = reorderableLazyListState,
                                key = item.item.id
                            ) { _ ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppTheme.colors.surfaceBackground)
                                        .padding(vertical = 12.dp)
                                        .padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(Modifier.width(24.dp))

                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (item.showPos) {
                                                "${(index + 1)}. ${item.item.displayName}"
                                            } else item.item.displayName,
                                            style = AppTheme.typography.cardTitle,
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )

                                        Spacer(Modifier.height(4.dp))

                                        Text(
                                            text = stringResource(item.item.description),
                                            style = AppTheme.typography.idTitle,
                                            color = AppTheme.colors.contentPrimary.copy(.5f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .draggableHandle()
                                            .padding(vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(Modifier.width(36.dp))

                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle),
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary.copy(.5f),
                                            modifier = Modifier
                                                .size(36.dp)
                                        )

                                        Spacer(Modifier.width(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> {
                val fieldTypography = AppTheme.typography.stubTitle
                val keyboardController = LocalSoftwareKeyboardController.current
                val border = RoundedCornerShape(12.dp)

                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 26.dp)
                ) {

                    BasicTextField(
                        value = numberValue,
                        onValueChange = { numberValue = it },
                        cursorBrush = SolidColor(AppTheme.colors.contentAccent),
                        textStyle = fieldTypography.copy(color = AppTheme.colors.contentPrimary),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 16.dp, horizontal = 20.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (numberValue.text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.enter_number),
                                        style = fieldTypography.copy(
                                            color = AppTheme.colors.contentPrimary.copy(.4f)
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        },
                        keyboardOptions = KeyboardOptions.Default.copy(
                            imeAction = ImeAction.Done,
                            capitalization = KeyboardCapitalization.None,
                            keyboardType = KeyboardType.Phone,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(onSearch = {
                            defaultKeyboardAction(ImeAction.Done)
                            keyboardController?.hide()
                        }),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(border)
                            .border(
                                shape = border,
                                width = 2.dp,
                                color = AppTheme.colors.surfaceMenu
                            )
                            .background(AppTheme.colors.surfaceSettingsLayer1.copy(.3f)),
                    )
                }
            }

            KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> {
                LaunchedEffect(Unit) {
                    // Skip default init when the list is prefilled by params edit
                    if (carouselAudioSources.isEmpty()) {
                        val srcList = DISPLAY_AUDIO_SOURCES.map {
                            DraggableAudioSourceItem.Source(
                                index = 0,
                                item = it,
                                showPos = false
                            )
                        }
                        carouselAudioSources = listOf(DraggableAudioSourceItem.Divider) + srcList
                    }
                }

                val lazyListState = rememberLazyListState()
                val reorderableLazyListState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        val fromIdx = from.index
                        val toIdx = to.index

                        if (fromIdx !in carouselAudioSources.indices || toIdx !in carouselAudioSources.indices || fromIdx == toIdx) {
                            return@rememberReorderableLazyListState
                        }

                        carouselAudioSources = carouselAudioSources.toMutableList().apply {
                            val moved = removeAt(fromIdx)
                            val insertAt = if (toIdx > fromIdx) toIdx else toIdx
                            add(insertAt, moved)
                        }.toList()
                    }

                var audioDividerIndex by remember { mutableIntStateOf(0) }
                LaunchedEffect(audioDividerIndex) {
                    carouselAudioSources = carouselAudioSources.mapIndexed { i, item ->
                        if (item is DraggableAudioSourceItem.Source) {
                            if (i < audioDividerIndex) {
                                item.copy(showPos = true)
                            } else {
                                item.copy(showPos = false)
                            }
                        } else item
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    state = lazyListState
                ) {
                    itemsIndexed(
                        items = carouselAudioSources,
                        key = { _, item ->
                            when (item) {
                                DraggableAudioSourceItem.Divider -> -1
                                is DraggableAudioSourceItem.Source -> item.item.key.hashCode()
                            }
                        }
                    ) { index, item ->

                        when (item) {
                            DraggableAudioSourceItem.Divider -> {
                                ReorderableItem(
                                    state = reorderableLazyListState,
                                    key = -1
                                ) { _ ->
                                    LaunchedEffect(index) {
                                        audioDividerIndex = index
                                    }

                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .background(AppTheme.colors.surfaceMenu),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {

                                        Spacer(Modifier.width(24.dp))

                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .offset(y = 1.dp)
                                        )

                                        Spacer(Modifier.width(6.dp))

                                        Text(
                                            modifier = Modifier
                                                .padding(end = 24.dp)
                                                .padding(vertical = 16.dp),
                                            text = stringResource(
                                                if (index == 0) {
                                                    R.string.drag_up
                                                } else {
                                                    R.string.active_audio_sources
                                                }
                                            ),
                                            style = AppTheme.typography.sourceType.copy(fontSize = 11.sp),
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )
                                    }
                                }
                            }

                            is DraggableAudioSourceItem.Source -> ReorderableItem(
                                state = reorderableLazyListState,
                                key = item.item.key.hashCode()
                            ) { _ ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppTheme.colors.surfaceBackground)
                                        .padding(vertical = 12.dp)
                                        .padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(Modifier.width(24.dp))

                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (item.showPos) {
                                                "${(index + 1)}. ${stringResource(item.item.displayTitle)}"
                                            } else {
                                                stringResource(item.item.displayTitle)
                                            },
                                            style = AppTheme.typography.cardTitle,
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )

                                        Spacer(Modifier.height(4.dp))

                                        Text(
                                            text = stringResource(item.item.description),
                                            style = AppTheme.typography.idTitle,
                                            color = AppTheme.colors.contentPrimary.copy(.5f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .draggableHandle()
                                            .padding(vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(Modifier.width(36.dp))

                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle),
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary.copy(.5f),
                                            modifier = Modifier
                                                .size(36.dp)
                                        )

                                        Spacer(Modifier.width(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> {
                LaunchedEffect(Unit) {
                    if (panelFunctions.isEmpty()) {
                        panelFunctions = listOf(DraggableCarFunctionItem.Divider) +
                            panelCandidates.map { DraggableCarFunctionItem.Function(it) }
                    }
                }

                val reorderableLazyListState =
                    rememberReorderableLazyListState(panelListState) { from, to ->
                        val fromIdx = from.index
                        val toIdx = to.index
                        if (fromIdx !in panelFunctions.indices ||
                            toIdx !in panelFunctions.indices || fromIdx == toIdx
                        ) return@rememberReorderableLazyListState

                        panelFunctions = panelFunctions.toMutableList().apply {
                            val moved = removeAt(fromIdx)
                            add(toIdx, moved)
                        }.toList()
                    }
                val dividerIndex = panelFunctions.indexOfFirst {
                    it is DraggableCarFunctionItem.Divider
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    state = panelListState
                ) {
                    itemsIndexed(
                        items = panelFunctions,
                        key = { _, item ->
                            when (item) {
                                DraggableCarFunctionItem.Divider -> -1
                                is DraggableCarFunctionItem.Function -> item.item.ordinal
                            }
                        }
                    ) { index, item ->
                        when (item) {
                            DraggableCarFunctionItem.Divider -> ReorderableItem(
                                state = reorderableLazyListState,
                                key = -1
                            ) { _ ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .background(AppTheme.colors.surfaceMenu),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(Modifier.width(24.dp))
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = AppTheme.colors.contentPrimary,
                                        modifier = Modifier.size(26.dp).offset(y = 1.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        modifier = Modifier
                                            .padding(end = 24.dp)
                                            .padding(vertical = 16.dp),
                                        text = stringResource(
                                            if (index == 0) R.string.drag_up
                                            else R.string.car_function_panel_functions
                                        ),
                                        style = AppTheme.typography.sourceType.copy(fontSize = 11.sp),
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        color = AppTheme.colors.contentPrimary
                                    )
                                }
                            }

                            is DraggableCarFunctionItem.Function -> ReorderableItem(
                                state = reorderableLazyListState,
                                key = item.item.ordinal
                            ) { _ ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppTheme.colors.surfaceBackground)
                                        .padding(vertical = 12.dp)
                                        .padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(Modifier.width(24.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = (if (index < dividerIndex) "${index + 1}. " else "") +
                                                stringResource(item.item.titleRes),
                                            style = AppTheme.typography.cardTitle,
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )
                                        item.item.descRes?.let { description ->
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(description),
                                                style = AppTheme.typography.idTitle,
                                                color = AppTheme.colors.contentPrimary.copy(.5f)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .draggableHandle()
                                            .padding(vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(Modifier.width(36.dp))
                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle),
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary.copy(.5f),
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(Modifier.width(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> {
                LaunchedEffect(Unit) {
                    // Skip default init when the list is prefilled by params edit
                    if (carouselLightModes.isEmpty()) {
                        val dmList = DISPLAY_LAMP_MODES.map {
                            DraggableLampItem.LampMode(
                                index = 0,
                                item = it,
                                showPos = false
                            )
                        }
                        carouselLightModes = listOf(DraggableLampItem.Divider) + dmList
                    }
                }

                val lazyListState = rememberLazyListState()
                val reorderableLazyListState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        val fromIdx = from.index
                        val toIdx = to.index

                        if (fromIdx !in carouselLightModes.indices || toIdx !in carouselLightModes.indices || fromIdx == toIdx) return@rememberReorderableLazyListState

                        carouselLightModes = carouselLightModes.toMutableList().apply {
                            val moved = removeAt(fromIdx)
                            val insertAt = if (toIdx > fromIdx) toIdx else toIdx
                            add(insertAt, moved)
                        }.toList()
                    }

                var dividerIndex by remember { mutableIntStateOf(0) }
                LaunchedEffect(dividerIndex) {
                    carouselLightModes = carouselLightModes.mapIndexed { i, item ->
                        if (item is DraggableLampItem.LampMode) {
                            if (i < dividerIndex) {
                                item.copy(showPos = true)
                            } else {
                                item.copy(showPos = false)
                            }
                        } else item
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    state = lazyListState
                ) {
                    itemsIndexed(
                        items = carouselLightModes,
                        key = { _, item ->
                            when (item) {
                                DraggableLampItem.Divider -> -1
                                is DraggableLampItem.LampMode -> item.item.id
                            }
                        }
                    ) { index, item ->

                        when (item) {
                            DraggableLampItem.Divider -> {
                                ReorderableItem(
                                    state = reorderableLazyListState,
                                    key = -1
                                ) { _ ->
                                    LaunchedEffect(index) {
                                        dividerIndex = index
                                    }

                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .background(AppTheme.colors.surfaceMenu),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {

                                        Spacer(Modifier.width(24.dp))

                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .offset(y = 1.dp)
                                        )

                                        Spacer(Modifier.width(6.dp))

                                        Text(
                                            modifier = Modifier
                                                .padding(end = 24.dp)
                                                .padding(vertical = 16.dp),
                                            text = stringResource(if (index == 0) R.string.drag_up else R.string.active_modes),
                                            style = AppTheme.typography.sourceType.copy(fontSize = 11.sp),
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )
                                    }
                                }
                            }

                            is DraggableLampItem.LampMode -> ReorderableItem(
                                state = reorderableLazyListState,
                                key = item.item.id
                            ) { _ ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppTheme.colors.surfaceBackground)
                                        .padding(vertical = 12.dp)
                                        .padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(Modifier.width(24.dp))

                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (item.showPos) {
                                                "${(index + 1)}. ${stringResource(item.item.displayTitle)}"
                                            } else stringResource(item.item.displayTitle),
                                            style = AppTheme.typography.cardTitle,
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 1,
                                            color = AppTheme.colors.contentPrimary
                                        )

                                        Spacer(Modifier.height(4.dp))

                                        Text(
                                            text = stringResource(item.item.description),
                                            style = AppTheme.typography.idTitle,
                                            color = AppTheme.colors.contentPrimary.copy(.5f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .draggableHandle()
                                            .padding(vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(Modifier.width(36.dp))

                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle),
                                            contentDescription = null,
                                            tint = AppTheme.colors.contentPrimary.copy(.5f),
                                            modifier = Modifier
                                                .size(36.dp)
                                        )

                                        Spacer(Modifier.width(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(.1f))
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            if (step == KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD) {
                DriveModeToastPrefRow(
                    modifier = Modifier.align(Alignment.CenterStart),
                    dataStore = dataStore
                )
            }

            val showPanelReset = when (step) {
                KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL ->
                    panelFunctions.indexOfFirst { it is DraggableCarFunctionItem.Divider } > 0
                KeyBindingDialogStep.SET_APP_CAROUSEL_PICK ->
                    appPanelMode && carouselPickSelected.isNotEmpty()
                else -> false
            }
            if (showPanelReset) {
                Text(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable {
                            when (step) {
                                KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> {
                                    panelFunctions =
                                        listOf(DraggableCarFunctionItem.Divider) +
                                            panelCandidates.map {
                                                DraggableCarFunctionItem.Function(it)
                                            }
                                    scope.launch { panelListState.scrollToItem(0) }
                                }
                                KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> {
                                    carouselPickSelected = emptySet()
                                    carouselOrderedPackages = emptyList()
                                }
                                else -> Unit
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    text = stringResource(R.string.kbd_reset_car_function_panel).uppercase(),
                    style = AppTheme.typography.dialogButton,
                    color = AppTheme.colors.contentPrimary.copy(.4f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
            Text(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = goBack)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                text = stringResource(
                    when (step) {
                        KeyBindingDialogStep.EDIT_CHOOSE -> android.R.string.cancel
                        KeyBindingDialogStep.SET_KEY_BIND -> if (editBind != null) {
                            R.string.back
                        } else android.R.string.cancel

                        KeyBindingDialogStep.SET_ACTION -> R.string.back
                        KeyBindingDialogStep.SET_CAR_FUNCTION -> R.string.back
                        KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> R.string.back
                        KeyBindingDialogStep.SET_PANEL_SETTINGS -> R.string.back
                        KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE,
                        KeyBindingDialogStep.SET_APP_PANEL_TIMING -> R.string.back
                        KeyBindingDialogStep.SET_APP -> R.string.back
                        KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> R.string.back
                        KeyBindingDialogStep.SET_CARPLAY_SCREEN -> R.string.back
                        KeyBindingDialogStep.SET_APP_PANEL_MODE -> R.string.back
                        KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> R.string.back
                        KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> R.string.back
                        KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> R.string.back
                        KeyBindingDialogStep.SET_LINK -> R.string.back
                        KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> R.string.back
                        KeyBindingDialogStep.DRIVE_MODE_WARNING -> R.string.back
                        KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> R.string.back
                        KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> R.string.back
                        KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> R.string.back
                        KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> R.string.back
                        KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> R.string.back
                        KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> R.string.back
                    }
                ).uppercase(),
                style = AppTheme.typography.dialogButton,
                color = AppTheme.colors.contentAccent
            )
            val enableOk by remember {
                derivedStateOf {
                    when (step) {
                        KeyBindingDialogStep.EDIT_CHOOSE -> false
                        KeyBindingDialogStep.SET_KEY_BIND -> bind != null
                        KeyBindingDialogStep.SET_ACTION -> true
                        KeyBindingDialogStep.SET_CAR_FUNCTION -> false
                        KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL ->
                            panelFunctions.indexOfFirst { it is DraggableCarFunctionItem.Divider } > 0
                        KeyBindingDialogStep.SET_PANEL_SETTINGS -> true
                        KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE,
                        KeyBindingDialogStep.SET_APP_PANEL_TIMING -> true
                        KeyBindingDialogStep.SET_APP -> apps?.any { it.isSelected } == true
                        KeyBindingDialogStep.SET_NAVI_MEDIA_PICK ->
                            apps?.any { it.packageName in NAVI_PKGS && it.isSelected } == true
                        KeyBindingDialogStep.SET_CARPLAY_SCREEN ->
                            carplayScreenSelected in 0..2
                        KeyBindingDialogStep.SET_APP_PANEL_MODE -> false
                        KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> carouselPickSelected.size >= if (appPanelMode) 1 else 2
                        KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> carouselOrderedPackages.size >= if (appPanelMode) 1 else 2
                        KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> carouselOrderedPackages.size >= 2
                        KeyBindingDialogStep.SET_LINK -> link != null
                        KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> false
                        KeyBindingDialogStep.DRIVE_MODE_WARNING -> true
                        KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> false
                        KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> dmToggleSelected != null
                        KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> carouselDriveModes.indexOfFirst { it is DraggableDMItem.Divider } > 1
                        KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> carouselAudioSources.indexOfFirst { it is DraggableAudioSourceItem.Divider } > 0
                        KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> numberValue.text.length > 2
                        KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> carouselLightModes.indexOfFirst { it is DraggableLampItem.Divider } > 0
                    }
                }
            }
            if (step !in listOf(
                    KeyBindingDialogStep.EDIT_CHOOSE,
                    KeyBindingDialogStep.SET_ACTION,
                    KeyBindingDialogStep.SET_CAR_FUNCTION,
                    KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD,
                    KeyBindingDialogStep.SET_APP_PANEL_MODE,
                    KeyBindingDialogStep.SET_SHORTCUT_PROVIDER
                )
            ) {
                Text(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = enableOk) {
                            when (step) {
                                KeyBindingDialogStep.EDIT_CHOOSE -> Unit

                                KeyBindingDialogStep.SET_KEY_BIND -> {
                                    if (editBind != null) {
                                        // Edit keys mode - move the stored config to the new pattern
                                        scope.launch(Dispatchers.IO) {
                                            val newName = bind?.bind
                                                ?.let { keyBindStorage.getBindName(it) }
                                                ?: return@launch

                                            if (newName != editBind.bindName) {
                                                // Rename in place so the bind keeps its list position
                                                keyBindStorage.renameBind(
                                                    editBind.bindName,
                                                    newName,
                                                    editBind.config
                                                )
                                            }
                                            onDismiss()
                                        }
                                    } else {
                                        step = KeyBindingDialogStep.SET_ACTION
                                    }
                                }

                                KeyBindingDialogStep.SET_ACTION -> {
                                    step = KeyBindingDialogStep.SET_APP
                                }

                                KeyBindingDialogStep.SET_CAR_FUNCTION -> Unit

                                KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> {
                                    step = KeyBindingDialogStep.SET_PANEL_SETTINGS
                                }

                                KeyBindingDialogStep.SET_PANEL_SETTINGS -> {
                                    step = if (appPanelMode) {
                                        KeyBindingDialogStep.SET_APP_PANEL_TIMING
                                    } else {
                                        KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE
                                    }
                                }

                                KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name = bind?.bind
                                                ?.let { keyBindStorage.getBindName(it) } ?: ""
                                            val payload = panelFunctions
                                                .takeWhile { it !is DraggableCarFunctionItem.Divider }
                                                .filterIsInstance<DraggableCarFunctionItem.Function>()
                                                .joinToString("|") { it.item.name }
                                            if (payload.isNotEmpty()) {
                                                keyBindStorage.saveBinds(
                                                    name,
                                                    KeyBindConfig(
                                                        KeyBindAction.CAR_FUNCTION_PANEL,
                                                        PanelBindSettings(
                                                            panelMaxFirst,
                                                            panelOffsetPx,
                                                            payload
                                                        ).encode()
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_APP_PANEL_TIMING -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name = bind?.bind
                                                ?.let { keyBindStorage.getBindName(it) } ?: ""
                                            val payload = AppPanelConfig(
                                                appPanelStepMode,
                                                carouselOrderedPackages
                                            ).encode()
                                            if (payload.isNotEmpty()) {
                                                keyBindStorage.saveBinds(
                                                    name,
                                                    KeyBindConfig(
                                                        KeyBindAction.APP_PANEL,
                                                        PanelBindSettings(
                                                            panelMaxFirst,
                                                            panelOffsetPx,
                                                            payload
                                                        ).encode()
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_APP -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            keyBindStorage.saveBinds(
                                                name, KeyBindConfig(
                                                    action = KeyBindAction.LAUNCH_APP,
                                                    value = apps?.find { it.isSelected }?.packageName
                                                        ?: ""
                                                )
                                            )
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""
                                            val pkg = apps?.find {
                                                it.packageName in NAVI_PKGS && it.isSelected
                                            }?.packageName ?: ""

                                            keyBindStorage.saveBinds(
                                                name,
                                                KeyBindConfig(
                                                    action = naviMediaPickAction,
                                                    value = pkg
                                                )
                                            )
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_CARPLAY_SCREEN -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            keyBindStorage.saveBinds(
                                                name,
                                                KeyBindConfig(
                                                    action = KeyBindAction.CARPLAY_LAUNCH,
                                                    value = "$carplayScreenSelected"
                                                )
                                            )
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_APP_PANEL_MODE -> Unit

                                KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> {
                                    // Keep the existing order on edit, append newly picked packages
                                    carouselOrderedPackages = carouselOrderedPackages
                                        .filter { it in carouselPickSelected } +
                                            (apps ?: emptyList())
                                                .map { it.packageName }
                                                .filter {
                                                    it in carouselPickSelected &&
                                                            it !in carouselOrderedPackages
                                                }
                                    step = KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER
                                }

                                KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> {
                                    if (appPanelMode) {
                                        step = KeyBindingDialogStep.SET_PANEL_SETTINGS
                                    } else {
                                        carouselAutoplayByPackage =
                                            carouselOrderedPackages.associateWith {
                                                carouselAutoplayByPackage[it] ?: false
                                            }
                                        step = KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY
                                    }
                                }

                                KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY ->
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            val bindsJson = keyBindStorage.getCode()
                                            val binds = keyBindStorage.parseBinds(bindsJson)
                                            val maxId = binds.values
                                                .filter { it.action == KeyBindAction.APP_CAROUSEL }
                                                .mapNotNull {
                                                    it.value.split('|').firstOrNull()?.toIntOrNull()
                                                }
                                                .maxOrNull() ?: 0
                                            // Params edit keeps the original carousel id
                                            val newId = editAppCarouselId ?: (maxId + 1)
                                            val pkgs = carouselOrderedPackages
                                            if (pkgs.size >= 2) {
                                                val value = buildString {
                                                    append(newId)
                                                    for (p in pkgs) {
                                                        append('|')
                                                        append(p)
                                                        append('+')
                                                        append(
                                                            if (carouselAutoplayByPackage[p] == true) "1" else "0"
                                                        )
                                                    }
                                                }
                                                keyBindStorage.saveBinds(
                                                    name,
                                                    KeyBindConfig(
                                                        action = KeyBindAction.APP_CAROUSEL,
                                                        value = value
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }

                                KeyBindingDialogStep.SET_LINK -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            keyBindStorage.saveBinds(
                                                name, KeyBindConfig(
                                                    action = KeyBindAction.LAUNCH_LINK,
                                                    value = link?.intentUri ?: ""
                                                )
                                            )
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> Unit

                                KeyBindingDialogStep.DRIVE_MODE_WARNING -> {
                                    step = KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD
                                }

                                KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> Unit

                                KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            dmToggleSelected?.let { tdm ->
                                                keyBindStorage.saveBinds(
                                                    name, KeyBindConfig(
                                                        action = KeyBindAction.TOGGLE_DM,
                                                        value = "${tdm.id}"
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            val carousel = carouselDriveModes
                                                .takeWhile { it !is DraggableDMItem.Divider }
                                                .filterIsInstance<DraggableDMItem.DriveMode>()
                                                .map { it.item.id }

                                            if (carousel.isNotEmpty()) {
                                                keyBindStorage.saveBinds(
                                                    name, KeyBindConfig(
                                                        action = KeyBindAction.CAROUSEL_DM,
                                                        value = carousel.joinToString("|")
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            val carousel = carouselAudioSources
                                                .takeWhile { it !is DraggableAudioSourceItem.Divider }
                                                .filterIsInstance<DraggableAudioSourceItem.Source>()
                                                .map { it.item.key }

                                            if (carousel.isNotEmpty()) {
                                                keyBindStorage.saveBinds(
                                                    name, KeyBindConfig(
                                                        action = KeyBindAction.CAROUSEL_AUDIO_SOURCE,
                                                        value = carousel.joinToString("|")
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }

                                KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> {
                                    scope.launch(Dispatchers.IO) {
                                        val number = numberValue.text.onlyDigitsAndLeadingPlus()

                                        // guard: check format
                                        if (number.trim().isEmpty()) {
                                            context.inMainToast(context.getString(R.string.enter_number))
                                            return@launch
                                        }

                                        val name = bind?.bind
                                            ?.let { keyBindStorage.getBindName(it) }
                                            ?: ""

                                        keyBindStorage.saveBinds(
                                            name, KeyBindConfig(
                                                action = KeyBindAction.PHONE_CALL,
                                                value = number
                                            )
                                        )
                                        onDismiss()
                                    }
                                }

                                KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            val name =
                                                bind?.bind?.let { keyBindStorage.getBindName(it) }
                                                    ?: ""

                                            val carousel = carouselLightModes
                                                .takeWhile { it !is DraggableLampItem.Divider }
                                                .filterIsInstance<DraggableLampItem.LampMode>()
                                                .map { it.item.id }

                                            if (carousel.isNotEmpty()) {
                                                keyBindStorage.saveBinds(
                                                    name, KeyBindConfig(
                                                        action = KeyBindAction.CAROUSEL_LAMP,
                                                        value = carousel.joinToString("|")
                                                    )
                                                )
                                            }
                                            onDismiss()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    text = stringResource(
                        when (step) {
                            // EDIT_CHOOSE never shows the forward button, kept for exhaustiveness
                            KeyBindingDialogStep.EDIT_CHOOSE -> R.string.next
                            KeyBindingDialogStep.SET_KEY_BIND -> if (editBind != null) {
                                R.string.change
                            } else R.string.next

                            KeyBindingDialogStep.SET_ACTION -> R.string.next
                            KeyBindingDialogStep.SET_CAR_FUNCTION -> R.string.next
                            KeyBindingDialogStep.SET_CAR_FUNCTION_PANEL -> R.string.next
                            KeyBindingDialogStep.SET_PANEL_SETTINGS -> R.string.next
                            KeyBindingDialogStep.SET_FN_PANEL_APPEARANCE,
                            KeyBindingDialogStep.SET_APP_PANEL_TIMING -> android.R.string.ok
                            KeyBindingDialogStep.SET_APP -> android.R.string.ok
                            KeyBindingDialogStep.SET_NAVI_MEDIA_PICK -> android.R.string.ok
                            KeyBindingDialogStep.SET_CARPLAY_SCREEN -> android.R.string.ok
                            KeyBindingDialogStep.SET_APP_PANEL_MODE -> R.string.next
                            KeyBindingDialogStep.SET_APP_CAROUSEL_PICK -> R.string.next
                            KeyBindingDialogStep.SET_APP_CAROUSEL_ORDER -> R.string.next
                            KeyBindingDialogStep.SET_APP_CAROUSEL_AUTOPLAY -> android.R.string.ok
                            KeyBindingDialogStep.SET_LINK -> android.R.string.ok
                            KeyBindingDialogStep.SET_SHORTCUT_PROVIDER -> R.string.next
                            KeyBindingDialogStep.DRIVE_MODE_WARNING -> android.R.string.ok
                            KeyBindingDialogStep.SET_DRIVE_MODE_CHOOSE_METHOD -> R.string.next
                            KeyBindingDialogStep.SET_TOGGLE_DRIVE_MODE -> android.R.string.ok
                            KeyBindingDialogStep.SET_CAROUSEL_DRIVE_MODE -> android.R.string.ok
                            KeyBindingDialogStep.SET_CAROUSEL_AUDIO_SOURCE -> android.R.string.ok
                            KeyBindingDialogStep.SET_CALL_PHONE_NUMBER -> android.R.string.ok
                            KeyBindingDialogStep.SET_CAROUSEL_CAR_LAMP -> android.R.string.ok
                        }
                    ).uppercase(),
                    style = AppTheme.typography.dialogButton,
                    color = if (enableOk) {
                        AppTheme.colors.contentAccent
                    } else AppTheme.colors.contentPrimary.copy(.3f)
                )
            }
            }
        }
    }

    defaultLevelFunction?.let { function ->
        CarFunctionDefaultLevelDialog(
            uiScaleState = uiScaleState,
            function = function,
            dataStore = dataStore,
            onLevelSelected = { level ->
                setCarFunction(
                    function = function,
                    before = {
                        function.defaultLevelPrefKey()?.let { dataStore.saveValue(it, level) }
                    },
                    onSet = { defaultLevelFunction = null },
                )
            },
            onDismiss = { defaultLevelFunction = null },
        )
    }

    if (showClimateSettingsDialog) {
        ClimateSettingsDialog(
            uiScaleState = uiScaleState,
            dataStore = dataStore,
            onConfirm = { settings ->
                setCarFunction(
                    function = CarFunction.CLIMATE_MENU,
                    before = {
                        dataStore.saveValue(GeneralPrefs.CAR_FN_CLIMATE_TEMP_STEP, settings.tempStep)
                        dataStore.saveValue(GeneralPrefs.CAR_FN_CLIMATE_TEMP_VOLUME, settings.tempVolume)
                        dataStore.saveValue(GeneralPrefs.CAR_FN_CLIMATE_FAN_VOLUME, settings.fanVolume)
                        dataStore.saveValue(GeneralPrefs.CAR_FN_CLIMATE_SEATS, settings.seats)
                    },
                    onSet = { showClimateSettingsDialog = false },
                )
            },
            onDismiss = { showClimateSettingsDialog = false },
        )
    }

    if (showSeatMemoryModeDialog) {
        SeatMemoryModeDialog(
            uiScaleState = uiScaleState,
            dataStore = dataStore,
            defaultStock = CarFunction.defaultSeatMemoryStock(carModel),
            onModeSelected = { stock ->
                setCarFunction(
                    function = CarFunction.SEAT_MEMORY,
                    before = {
                        dataStore.saveValue(GeneralPrefs.CAR_FN_SEAT_MEMORY_STOCK, stock)
                    },
                    onSet = { showSeatMemoryModeDialog = false },
                )
            },
            onDismiss = { showSeatMemoryModeDialog = false },
        )
    }
    }
}

@Composable
private fun ColumnScope.FnPanelFinalStep(
    dataStore: DataStoreRepository,
    showAppStepDelay: Boolean,
    showFnSettings: Boolean,
    itemSpacing: Dp = 16.dp,
) {
    Spacer(Modifier.height(22.dp))
    if (showAppStepDelay) {
        FnAppPanelSlider(
            dataStore = dataStore,
            labelRes = R.string.app_panel_step_delay,
            prefKey = GeneralPrefs.APP_PANEL_STEP_DELAY,
            defaultMs = APP_PANEL_STEP_DELAY_DEFAULT_MS,
            valueRange = 500..5000,
        )
        Spacer(Modifier.height(itemSpacing))
    }
    FnAppPanelSlider(
        dataStore = dataStore,
        labelRes = R.string.fn_panel_hide_delay,
        prefKey = GeneralPrefs.FN_PANEL_HIDE_DELAY,
        defaultMs = FN_PANEL_HIDE_DELAY_DEFAULT_MS,
        valueRange = 1000..10000,
    )
    if (showFnSettings) {
        Spacer(Modifier.height(itemSpacing))
        FnPanelSettings(
            dataStore = dataStore,
            switcherModifier = Modifier.padding(horizontal = 20.dp),
            contentHorizontalPadding = 42.dp,
            itemSpacing = 12.dp,
        )
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun FnAppPanelSlider(
    dataStore: DataStoreRepository,
    @androidx.annotation.StringRes labelRes: Int,
    prefKey: Preferences.Key<Int>,
    defaultMs: Int,
    valueRange: IntRange,
) {
    val scope = rememberCoroutineScope()
    val value by dataStore
        .getValueFlow(prefKey, defaultMs)
        .collectAsState(initial = defaultMs)
    val label = stringResource(labelRes)
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 42.dp),
        textAlign = TextAlign.Left,
        text = "$label: " + String.format(Locale.US, "%.1f сек", value / 1000.0),
        color = AppTheme.colors.contentPrimary
    )
    ValueSlider(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp),
        value = value,
        valueRange = valueRange,
        onValueChange = { newValue ->
            scope.launch(Dispatchers.IO) {
                dataStore.saveValue(prefKey, newValue)
            }
        },
        enabled = true,
        defaultMark = defaultMs,
        step = 100
    )
}

@Composable
private fun DriveModeToastPrefRow(
    modifier: Modifier = Modifier,
    dataStore: DataStoreRepository,
) {
    val scope = rememberCoroutineScope()
    val showToast by dataStore
        .getValueFlow(GeneralPrefs.DRIVE_MODE_TOAST, false)
        .collectAsState(initial = false)

    Row(
        modifier = modifier
            .wrapContentWidth(Alignment.Start)
            .clip(RoundedCornerShape(4.dp))
            .clickable {
                scope.launch(Dispatchers.IO) {
                    dataStore.saveValue(GeneralPrefs.DRIVE_MODE_TOAST, !showToast)
                }
            }
            .padding(start = 43.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.drive_mode_show_toast),
            style = AppTheme.typography.dialogSubtitle,
            color = AppTheme.colors.contentPrimary.copy(.4f)
        )
        ProfileSwitch(
            scale = 0.6f,
            checked = showToast,
            enabled = true,
            isNegative = false,
            onCheckedChange = null
        )
    }
}

@Composable
private fun CarFunctionChoiceTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        color = AppTheme.colors.contentPrimary,
        style = AppTheme.typography.confirmDialogTitle,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
        maxLines = 2,
    )
}

@Composable
private fun CarFunctionChoiceRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = selectedIndex == index
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) AppTheme.colors.contentAccent.copy(0.25f)
                        else AppTheme.colors.surfaceMenu,
                    )
                    .border(
                        if (selected) 2.dp else 0.dp,
                        if (selected) AppTheme.colors.contentAccent else Color.Transparent,
                        RoundedCornerShape(8.dp),
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = AppTheme.colors.contentPrimary,
                    style = AppTheme.typography.screenTitle,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CarFunctionChoiceSection(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    CarFunctionChoiceTitle(title)
    Spacer(Modifier.height(18.dp))
    CarFunctionChoiceRow(options, selectedIndex, onSelect)
}

@Composable
private fun CarFunctionChoiceDialog(
    uiScaleState: Float?,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) = BaseDialog(uiScaleState = uiScaleState, maxWidth = 420, onDismiss = onDismiss) {
    Column(Modifier.padding(top = 22.dp, bottom = 18.dp)) {
        CarFunctionChoiceSection(title, options, selectedIndex, onSelect)
    }
}

private data class ClimateSettings(
    val tempStep: Float,
    val tempVolume: Boolean,
    val fanVolume: Boolean,
    val seats: Boolean,
)

@Composable
private fun ClimateSettingsDialog(
    uiScaleState: Float?,
    dataStore: DataStoreRepository,
    onConfirm: (ClimateSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(dataStore) { mutableStateOf<ClimateSettings?>(null) }
    LaunchedEffect(dataStore) {
        draft = ClimateSettings(
            tempStep = dataStore.getValueFlow(
                GeneralPrefs.CAR_FN_CLIMATE_TEMP_STEP,
                CarFunction.DEFAULT_CLIMATE_TEMP_STEP,
            ).first(),
            tempVolume = dataStore.getValueFlow(GeneralPrefs.CAR_FN_CLIMATE_TEMP_VOLUME, true).first(),
            fanVolume = dataStore.getValueFlow(GeneralPrefs.CAR_FN_CLIMATE_FAN_VOLUME, false).first(),
            seats = dataStore.getValueFlow(GeneralPrefs.CAR_FN_CLIMATE_SEATS, false).first(),
        )
    }
    val settings = draft ?: return

    BaseDialog(uiScaleState = uiScaleState, maxWidth = 420, onDismiss = onDismiss) {
        Column {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 22.dp, bottom = 26.dp)
            ) {
                CarFunctionChoiceSection(
                    title = stringResource(R.string.car_fn_default_temp_step_title),
                    options = listOf("0.5°", "1.0°"),
                    selectedIndex = if (settings.tempStep >= 1.0f) 1 else 0,
                    onSelect = { index ->
                        draft = settings.copy(tempStep = CarFunction.CLIMATE_TEMP_STEPS[index])
                    },
                )
                Spacer(Modifier.height(26.dp))
                CarFunctionChoiceSection(
                    title = stringResource(R.string.car_fn_climate_temp_control_title),
                    options = listOf(
                        stringResource(R.string.car_fn_climate_temp_control_volume),
                        stringResource(R.string.car_fn_climate_temp_control_arrows),
                    ),
                    selectedIndex = if (settings.tempVolume) 0 else 1,
                    onSelect = { index -> draft = settings.copy(tempVolume = index == 0) },
                )
                Spacer(Modifier.height(26.dp))
                CarFunctionChoiceSection(
                    title = stringResource(R.string.car_fn_climate_fan_control_title),
                    options = listOf(
                        stringResource(R.string.car_fn_climate_temp_control_volume),
                        stringResource(R.string.car_fn_climate_temp_control_arrows),
                    ),
                    selectedIndex = if (settings.fanVolume) 0 else 1,
                    onSelect = { index -> draft = settings.copy(fanVolume = index == 0) },
                )
                Spacer(Modifier.height(26.dp))
                CarFunctionChoiceSection(
                    title = stringResource(R.string.car_fn_climate_menu_mode_title),
                    options = listOf(
                        stringResource(R.string.car_fn_climate_menu_mode_ac),
                        stringResource(R.string.car_fn_climate_menu_mode_seats),
                    ),
                    selectedIndex = if (settings.seats) 1 else 0,
                    onSelect = { index -> draft = settings.copy(seats = index == 1) },
                )
            }

            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(.1f))
            )
            Text(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(vertical = 8.dp, horizontal = 12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onConfirm(settings) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                text = stringResource(R.string.apply).uppercase(),
                style = AppTheme.typography.dialogButton,
                color = AppTheme.colors.contentAccent
            )
        }
    }
}

@Composable
private fun SeatMemoryModeDialog(
    uiScaleState: Float?,
    dataStore: DataStoreRepository,
    defaultStock: Boolean,
    onModeSelected: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val stock by dataStore
        .getValueFlow(GeneralPrefs.CAR_FN_SEAT_MEMORY_STOCK, defaultStock)
        .collectAsState(initial = defaultStock)
    CarFunctionChoiceDialog(
        uiScaleState = uiScaleState,
        title = stringResource(R.string.car_fn_seat_memory_mode_title),
        options = listOf(
            stringResource(R.string.car_fn_seat_memory_mode_stock),
            stringResource(R.string.car_fn_seat_memory_mode_hidden),
        ),
        selectedIndex = if (stock) 0 else 1,
        onSelect = { onModeSelected(it == 0) },
        onDismiss = onDismiss,
    )
}

@Composable
private fun CarFunctionDefaultLevelDialog(
    uiScaleState: Float?,
    function: CarFunction,
    dataStore: DataStoreRepository,
    onLevelSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val prefKey = function.defaultLevelPrefKey()
    val selectedLevel by remember(prefKey) {
        prefKey?.let { dataStore.getValueFlow(it, CarFunction.DEFAULT_HEAT_VENT_LEVEL) }
            ?: flowOf(CarFunction.DEFAULT_HEAT_VENT_LEVEL)
    }.collectAsState(initial = CarFunction.DEFAULT_HEAT_VENT_LEVEL)
    CarFunctionChoiceDialog(
        uiScaleState = uiScaleState,
        title = stringResource(R.string.car_fn_default_level_title),
        options = listOf("1", "2", "3"),
        selectedIndex = (selectedLevel - 1).coerceIn(0, 2),
        onSelect = { onLevelSelected(it + 1) },
        onDismiss = onDismiss,
    )
}

private fun KeyBindPattern.toPickedKeyBind(context: Context): PickedKeyBind {
    val title = when (this) {
        is KeyBindPattern.DoubleClick -> context.getString(R.string.kbd_pattern_double)
        is KeyBindPattern.LongPress -> context.getString(R.string.kbd_pattern_long)
        is KeyBindPattern.MultiLong -> context.getString(R.string.kbd_pattern_multi)
        is KeyBindPattern.ShortClick -> context.resolveShortClickLabel(keyCode)
    }

    val codes = when (this) {
        is KeyBindPattern.DoubleClick -> listOf(keyCode)
        is KeyBindPattern.LongPress -> listOf(keyCode)
        is KeyBindPattern.MultiLong -> keyCodes
        is KeyBindPattern.ShortClick -> listOf(keyCode)
    }

    return PickedKeyBind(
        title = title,
        bind = this,
        keyTitles = codes.associateWith { context.resolveKeyCodeLabel(it) }
    )
}

// The dialog window turns invisible while the panel overlay is dragged into place
@Composable
private fun RenderPanelCalibration(
    value: String,
    appPanel: Boolean,
    onResult: (Int?) -> Unit
) {
    val context = LocalContext.current
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    BackHandler { }
    DisposableEffect(Unit) {
        val attributes = window?.attributes
        val alpha = attributes?.alpha ?: 1f
        val dim = attributes?.dimAmount ?: 0f
        window?.attributes = attributes?.apply {
            this.alpha = 0f
            dimAmount = 0f
        }
        onDispose {
            window?.attributes = window.attributes?.apply {
                this.alpha = alpha
                dimAmount = dim
            }
            stopOverlay<CarFunctionPanelOverlayService>(context)
        }
    }
    LaunchedEffect(Unit) {
        if (!Settings.canDrawOverlays(context)) {
            onResult(null)
            return@LaunchedEffect
        }
        // Subscribe before the service starts so the result cannot be missed
        val result = async(start = CoroutineStart.UNDISPATCHED) {
            CarFunctionPanelOverlayService.awaitCalibration()
        }
        startOverlay<CarFunctionPanelOverlayService>(context, allowRestart = true) {
            putExtra(CarFunctionPanelOverlayService.EXTRA_CALIBRATE, true)
            putExtra(
                if (appPanel) CarFunctionPanelOverlayService.EXTRA_APPS
                else CarFunctionPanelOverlayService.EXTRA_FUNCTIONS,
                value
            )
        }
        onResult(result.await())
    }
}
