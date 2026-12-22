package com.salat.gbinder.features.carFunctions

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.geely.lib.oneosapi.input.KeyCode
import com.salat.gbinder.NightScreen
import com.salat.gbinder.R
import com.salat.gbinder.car.data.CarPropertyKey
import com.salat.gbinder.car.domain.repository.CarRepository
import com.salat.gbinder.entity.CarFunction
import com.salat.gbinder.entity.CarFunctionIds
import com.salat.gbinder.entity.CarModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

class CarFunctionController(
    private val context: Context,
    private val car: CarRepository,
    private val scope: CoroutineScope,
    private val launchPackage: (String) -> Unit,
    private val lockMediaControl: (seconds: Int, restartIfActive: Boolean) -> Unit,
    private val climatePackage: String,
    private val isClimateVisible: () -> Boolean,
    private val resolveCarModel: () -> CarModel?,
    private val showVolumeDialog: () -> Unit,
    private val showMirrorDialog: () -> Unit,
    private val defaultHeatVentLevel: (CarFunction) -> Int = { CarFunction.DEFAULT_HEAT_VENT_LEVEL },
    private val climateTempStep: () -> Float = { CarFunction.DEFAULT_CLIMATE_TEMP_STEP },
    private val climateSeats: () -> Boolean = { false },
    private val climateTempVolume: () -> Boolean = { true },
    private val climateFanVolume: () -> Boolean = { false },
    private val setClimateWheelVolumeActive: (Boolean) -> Unit = {},
    private val seatMemoryStock: () -> Boolean = { false },
    private val isIgnitionDriving: () -> Boolean = { true },
) {
    private val mutex = Mutex()
    private val session = AtomicReference<PadSession?>(null)
    private var levelExpireJob: Job? = null
    private var silentToasts = false

    private val carModel: CarModel? get() = resolveCarModel()

    private var tempLo = DEFAULT_TEMP_LO
    private var tempHi = DEFAULT_TEMP_HI
    var meHotActive = false
        private set
    var meColdActive = false
        private set
    private var meHotSavedTemp: Float? = null
    private var meHotSavedFanMode: Int? = null
    private var meHotSavedFanValue: Int? = null

    private sealed class PadSession {
        data class Climate(var fanMode: Boolean) : PadSession()
        data class LevelCycle(
            val function: CarFunction,
            val includeOff: Boolean = true,
        ) : PadSession()
    }

    fun onVisibleAppChanged(packageName: String) {
        if (packageName != climatePackage && session.get() is PadSession.Climate) {
            scope.launch { clearClimateSession() }
        }
    }

    suspend fun handleMediaKey(keyCode: Int): Boolean = mutex.withLock {
        silentToasts = false
        val current = session.get() ?: return false

        when (current) {
            is PadSession.LevelCycle -> {
                when (keyCode) {
                    KEY_PREV -> {
                        cycleLevel(
                            current.function,
                            forward = false,
                            includeOff = current.includeOff && current.function != CarFunction.LIGHT
                        )
                        lockMediaControl(LEVEL_LOCK_SEC, false)
                        true
                    }
                    KEY_NEXT -> {
                        cycleLevel(
                            current.function,
                            forward = true,
                            includeOff = current.includeOff && current.function != CarFunction.LIGHT
                        )
                        lockMediaControl(LEVEL_LOCK_SEC, false)
                        true
                    }
                    else -> false
                }
            }

            is PadSession.Climate -> {
                if (!isClimateUiVisible()) return false
                when (keyCode) {
                    KEY_PLAY -> {
                        if (climateTempVolume() != climateFanVolume()) return true
                        current.fanMode = !current.fanMode
                        session.set(current)
                        requestClimateOpen()
                        lockMediaControl(LEVEL_LOCK_SEC, false)
                        toast(
                            if (current.fanMode) R.string.car_fn_toast_fan
                            else R.string.car_fn_toast_temperature
                        )
                        true
                    }
                    KEY_PREV, KEY_NEXT -> {
                        val tempArrows = !climateTempVolume()
                        val fanArrows = !climateFanVolume()
                        if (!tempArrows && !fanArrows) return false
                        val up = keyCode == KEY_NEXT
                        val fan = when {
                            tempArrows && fanArrows -> current.fanMode
                            else -> fanArrows
                        }
                        if (fan) adjustFan(up) else adjustTemp(up)
                        lockMediaControl(LEVEL_LOCK_SEC, false)
                        true
                    }
                    else -> false
                }
            }
        }
    }

    suspend fun handleWheelVolumeKey(keyCode: Int): Boolean = mutex.withLock {
        silentToasts = false
        val current = session.get() as? PadSession.Climate ?: return false
        val tempVolume = climateTempVolume()
        val fanVolume = climateFanVolume()
        if ((!tempVolume && !fanVolume) || !isClimateUiVisible()) return false
        val up = when (keyCode) {
            KeyCode.KEYCODE_R_VOLUME_UP -> true
            KeyCode.KEYCODE_R_VOLUME_DOWN -> false
            else -> return false
        }
        val fan = when {
            tempVolume && fanVolume -> current.fanMode
            else -> fanVolume
        }
        if (fan) adjustFan(up) else adjustTemp(up)
        true
    }

    suspend fun trigger(
        function: CarFunction,
        triggerKeyCode: Int = -1,
        explicit: Boolean = false,
        silent: Boolean = false,
    ): Boolean {
        var consumePadEcho = false
        runCatching {
            mutex.withLock {
                silentToasts = silent
                if (!function.isAvailableFor(carModel)) {
                    return@withLock
                }
                if (function.requiresIgnition() && !isIgnitionDriving()) {
                    return@withLock
                }
                when (function) {
                    CarFunction.CLIMATE_MENU -> {
                        openClimateMenu()
                        consumePadEcho = triggerKeyCode.isMediaPadKey()
                    }
                    CarFunction.SEAT_MEMORY -> openSeatMemory()
                    CarFunction.VOLUME_SETTINGS -> showVolumeDialog()
                    CarFunction.MIRROR_SETTINGS -> showMirrorDialog()
                    CarFunction.WHEEL_HEAT,
                    CarFunction.DRIVER_HEAT,
                    CarFunction.PASSENGER_HEAT,
                    CarFunction.REAR_LEFT_HEAT,
                    CarFunction.REAR_RIGHT_HEAT,
                    CarFunction.DRIVER_VENT,
                    CarFunction.PASSENGER_VENT -> {
                        val turnedOn = toggleHeatVent(function)
                        renewLevelSession(
                            function = function,
                            includeOff = !turnedOn,
                        )
                        lockMediaControl(LEVEL_LOCK_SEC, true)
                        consumePadEcho = triggerKeyCode.isMediaPadKey()
                    }
                    CarFunction.RECIRCULATION -> toggleRecirculation()
                    CarFunction.ANTIBUKS -> toggleAntiSlip()
                    CarFunction.LIGHT -> {
                        val turnedOn = triggerLight()
                        renewLevelSession(
                            function = CarFunction.LIGHT,
                            includeOff = !turnedOn,
                        )
                        lockMediaControl(LEVEL_LOCK_SEC, true)
                        consumePadEcho = triggerKeyCode.isMediaPadKey()
                    }
                    CarFunction.FRONT_DEFROST -> toggleFrontDefrost()
                    CarFunction.MAX_DEFROST -> toggleMaxFan()
                    CarFunction.REAR_DEFROST -> toggleRearDefrost()
                    CarFunction.ME_HOT, CarFunction.ME_COOLED -> {
                        val turnOn = if (explicit) function == CarFunction.ME_HOT else !meHotActive
                        if (turnOn) applyMeHot() else applyMeCooled()
                    }
                    CarFunction.ME_COLD, CarFunction.ME_WARMED -> {
                        val turnOn = if (explicit) {
                            function == CarFunction.ME_COLD
                        } else {
                            !isMeColdActive()
                        }
                        if (turnOn) applyMeCold() else applyMeWarmed()
                    }
                    CarFunction.TRUNK -> toggleTrunk()
                    CarFunction.MIRRORS -> toggleMirrors()
                    CarFunction.WIPERS -> toggleWipers()
                    CarFunction.NIGHT_MODE -> toggleNightMode()
                }
            }
        }.onFailure { Timber.e(it) }
        return consumePadEcho
    }

    suspend fun triggerFromTouch(function: CarFunction, maxFirst: Boolean) {
        when {
            function == CarFunction.ME_HOT -> {
                trigger(if (meHotActive) CarFunction.ME_COOLED else CarFunction.ME_HOT, explicit = true, silent = true)
            }
            levelSpec(function) == null -> trigger(function, silent = true)
            else -> runCatching {
                mutex.withLock {
                    if (!function.isAvailableFor(carModel)) return@withLock
                    silentToasts = true
                    cycleLevel(function, forward = !maxFirst, includeOff = true)
                }
            }.onFailure { Timber.e(it) }
        }
    }

    suspend fun turnOffFromTouch(function: CarFunction, maxFirst: Boolean) {
        if (levelSpec(function) == null) return triggerFromTouch(function, maxFirst)
        runCatching {
            mutex.withLock {
                if (!function.isAvailableFor(carModel)) return@withLock
                silentToasts = true
                if (!turnOffLevel(function)) cycleLevel(function, forward = !maxFirst, includeOff = true)
            }
        }.onFailure { Timber.e(it) }
    }

    private fun CarFunction.requiresIgnition(): Boolean = when (this) {
        CarFunction.WHEEL_HEAT,
        CarFunction.DRIVER_HEAT,
        CarFunction.PASSENGER_HEAT,
        CarFunction.REAR_LEFT_HEAT,
        CarFunction.REAR_RIGHT_HEAT,
        CarFunction.DRIVER_VENT,
        CarFunction.PASSENGER_VENT,
        CarFunction.FRONT_DEFROST,
        CarFunction.REAR_DEFROST,
        CarFunction.RECIRCULATION -> true
        else -> false
    }

    private suspend fun openClimateMenu() {
        if (isClimateUiVisible()) {
            hideClimateMenu()
            return
        }
        refreshTempLimits()
        if (climateSeats()) {
            openHvacPage(HVAC_PAGE_SEAT)
        } else {
            launchPackage(climatePackage)
        }
        beginClimatePadSession()
    }

    private suspend fun beginClimatePadSession() {
        levelExpireJob?.cancel()
        levelExpireJob = null
        session.set(PadSession.Climate(fanMode = false))
        setClimateWheelVolumeActive(climateTempVolume() || climateFanVolume())
        lockMediaControl(LEVEL_LOCK_SEC, true)
        if (climateTempVolume() == climateFanVolume()) toast(R.string.car_fn_toast_temperature)
    }

    private fun openHvacPage(page: Int, seatPage: Int? = null) {
        scope.launch(Dispatchers.Main) {
            runCatching {
                context.startActivity(
                    Intent().apply {
                        component = ComponentName(SEAT_MEMORY_PACKAGE, HVAC_MAIN_ACTIVITY)
                        putExtra(ENTER_HVAC_PAGE, page)
                        if (seatPage != null) putExtra(ENTER_SEAT_PAGE, seatPage)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
            }.onFailure { Timber.e(it) }
        }
    }

    private suspend fun hideClimateMenu() {
        requestClimateClose()
        if (carModel == CarModel.ATLAS) {
            delay(ATLAS_CLIMATE_CLOSE)
            launchXcapa()
        }
        clearClimateSession()
    }

    private suspend fun launchXcapa() {
        withContext(Dispatchers.Main) {
            runCatching {
                context.startActivity(
                    Intent().apply {
                        component = ComponentName(XCAPA_PACKAGE, XCAPA_ACTIVITY)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                )
            }.onFailure { Timber.e(it) }
        }
    }

    private suspend fun clearClimateSession() {
        val current = session.get()
        if (current is PadSession.Climate) {
            session.compareAndSet(current, null)
        }
        setClimateWheelVolumeActive(false)
        levelExpireJob?.cancel()
        levelExpireJob = null
        CarFunctionToast.hide()
    }

    fun isClimateUiVisible(): Boolean = runCatching {
        context.contentResolver.query(
            CLIMATE_QUERY_URI,
            arrayOf(CLIMATE_QUERY_GET_VISIBILITY),
            null,
            null,
            null,
        )?.use { cursor ->
            cursor.moveToFirst() && cursor.getLong(0) == 0L
        } ?: false
    }.getOrDefault(isClimateVisible())

    private fun requestClimateOpen() {
        queryClimate(CLIMATE_QUERY_OPEN)
    }

    private fun requestClimateClose() {
        queryClimate(CLIMATE_QUERY_CLOSE)
    }

    private fun queryClimate(type: String) {
        runCatching {
            context.contentResolver.query(
                CLIMATE_QUERY_URI,
                arrayOf(type, ""),
                null,
                null,
                null,
            )?.close()
        }.onFailure { Timber.e(it) }
    }

    private fun openSeatMemory() {
        if (CarFunction.SEAT_MEMORY.hasSeatMemorySettings(carModel) && seatMemoryStock()) {
            openHvacPage(HVAC_PAGE_SEAT, SEAT_PAGE_POSITION)
            return
        }
        scope.launch(Dispatchers.Main) {
            runCatching {
                context.startActivity(
                    Intent().apply {
                        component = ComponentName(SEAT_MEMORY_PACKAGE, SEAT_MEMORY_ACTIVITY)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
            }.onFailure { Timber.e(it) }
        }
    }

    private fun toggleNightMode() {
        scope.launch(Dispatchers.Main) {
            runCatching {
                if (!NightScreen.closeIfVisible()) {
                    context.startActivity(
                        Intent(context, NightScreen::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }.onFailure { Timber.e(it) }
        }
    }

    private suspend fun toggleHeatVent(function: CarFunction): Boolean {
        val (propertyId, areaId, levels) = levelSpec(function) ?: return false
        val raw = car.readLevelValue(propertyId, areaId)
        val current = normalizeLevelValue(function, raw)
        val isOn = current != 0
        val nextIndex = if (isOn) {
            0
        } else {
            defaultHeatVentLevel(function).coerceIn(1, levels.lastIndex)
        }
        setHeatVentLevel(function, propertyId, areaId, levels[nextIndex])
        toastLevel(function, nextIndex)
        return !isOn
    }

    private suspend fun cycleLevel(
        function: CarFunction,
        forward: Boolean,
        includeOff: Boolean = true,
    ) {
        if (function.requiresIgnition() && !isIgnitionDriving()) return
        val (propertyId, areaId, allLevels) = levelSpec(function) ?: return
        val levels = if (!includeOff) {
            allLevels.drop(1)
        } else {
            allLevels
        }
        if (levels.isEmpty()) return
        val current = readLevel(function, propertyId, areaId)
        val index = levels.indexOf(current).takeIf { it >= 0 } ?: 0
        val nextIndex = if (forward) {
            if (index >= levels.lastIndex) 0 else index + 1
        } else {
            if (index <= 0) levels.lastIndex else index - 1
        }
        val next = levels[nextIndex]
        setHeatVentLevel(function, propertyId, areaId, next)
        if (function == CarFunction.LIGHT) {
            toastLight(next)
        } else {
            toastLevel(function, allLevels.indexOf(next).coerceAtLeast(0))
        }
    }

    private suspend fun turnOffLevel(function: CarFunction): Boolean {
        if (function.requiresIgnition() && !isIgnitionDriving()) return false
        val (propertyId, areaId, levels) = levelSpec(function) ?: return false
        val off = levels.first()
        if (readLevel(function, propertyId, areaId) == off) return false
        setHeatVentLevel(function, propertyId, areaId, off)
        if (function == CarFunction.LIGHT) toastLight(off) else toastLevel(function, 0)
        return true
    }

    private suspend fun isSteeringWheelAutoA(): Boolean =
        car.getIntProperty(CarPropertyKey.HVAC_FUNC_STEERING_WHEEL_HEAT_A) == 1

    private suspend fun waitSteeringWheelAutoAOff() {
        withTimeoutOrNull(WHEEL_AUTO_OFF_TIMEOUT_MS) {
            val waiter = async(start = CoroutineStart.UNDISPATCHED) {
                car.functionChangedFlow.first {
                    it.propertyId == CarPropertyKey.HVAC_FUNC_STEERING_WHEEL_HEAT_A &&
                        !isSteeringWheelAutoA()
                }
            }
            if (isSteeringWheelAutoA()) waiter.await() else waiter.cancel()
        }
    }

    private suspend fun setHeatVentLevel(
        function: CarFunction,
        propertyId: Int,
        areaId: Int,
        value: Int,
    ) {
        if (function == CarFunction.WHEEL_HEAT && isSteeringWheelAutoA()) {
            val mid = CarFunctionIds.STEERING_HEAT_L2
            car.setPropertyIntValue(propertyId, areaId, mid)
            waitSteeringWheelAutoAOff()
            if (value == mid) return
            if (value == 0) delay(1000)
        }
        car.setPropertyIntValue(propertyId, areaId, value)
    }

    private suspend fun readLevel(function: CarFunction, propertyId: Int, areaId: Int): Int =
        if (function == CarFunction.LIGHT) {
            car.getIntProperty(propertyId)
        } else {
            normalizeLevelValue(function, car.readLevelValue(propertyId, areaId))
        }

    private fun renewLevelSession(
        function: CarFunction,
        includeOff: Boolean = true,
    ) {
        levelExpireJob?.cancel()
        levelExpireJob = null
        session.set(PadSession.LevelCycle(function, includeOff = includeOff))
        setClimateWheelVolumeActive(false)
        levelExpireJob = scope.launch {
            delay(LEVEL_LOCK_SEC * 1000L)
            val current = session.get()
            if (current is PadSession.LevelCycle && current.function == function) {
                session.compareAndSet(current, null)
            }
        }
    }

    private suspend fun toastLevel(function: CarFunction, levelIndex: Int) {
        val (titleRes, offStatusRes) = when (function) {
            CarFunction.WHEEL_HEAT -> R.string.car_fn_toast_wheel_heat to R.string.car_fn_toast_status_off_m
            CarFunction.DRIVER_HEAT -> R.string.car_fn_toast_driver_heat to R.string.car_fn_toast_status_off_m
            CarFunction.PASSENGER_HEAT -> R.string.car_fn_toast_passenger_heat to R.string.car_fn_toast_status_off_m
            CarFunction.REAR_LEFT_HEAT -> R.string.car_fn_toast_rear_left_heat to R.string.car_fn_toast_status_off_m
            CarFunction.REAR_RIGHT_HEAT -> R.string.car_fn_toast_rear_right_heat to R.string.car_fn_toast_status_off_m
            CarFunction.DRIVER_VENT -> R.string.car_fn_toast_driver_vent to R.string.car_fn_toast_status_off_f
            CarFunction.PASSENGER_VENT -> R.string.car_fn_toast_passenger_vent to R.string.car_fn_toast_status_off_f
            else -> return
        }
        when {
            levelIndex <= 0 -> toast(titleRes, offStatusRes)
            else -> toast(titleRes, levelIndex.toString())
        }
    }

    private suspend fun toggleRecirculation() {
        val current = car.getIntProperty(CarPropertyKey.HVAC_FUNC_CIRCULATION)
        val enable = current != CarFunctionIds.CIRCULATION_ON
        val target = if (enable) CarFunctionIds.CIRCULATION_ON else CarFunctionIds.CIRCULATION_OFF
        car.setPropertyIntValue(CarPropertyKey.HVAC_FUNC_CIRCULATION, Integer.MIN_VALUE, target)
        if (enable) {
            toast(R.string.car_fn_toast_recirculation_on)
        } else {
            toast(R.string.car_fn_toast_recirculation_on, R.string.car_fn_toast_status_off_f)
        }
    }

    private suspend fun toggleAntiSlip() {
        val current = car.getIntProperty(CarPropertyKey.SETTING_FUNC_ESC_SPORT_MODE)
        val turnOff = current == 0
        car.setPropertyIntValue(
            CarPropertyKey.SETTING_FUNC_ESC_SPORT_MODE,
            Integer.MIN_VALUE,
            if (turnOff) 1 else 0
        )
        if (turnOff) {
            toast(R.string.car_fn_toast_antibuks, R.string.car_fn_toast_status_off_m)
        } else {
            toast(R.string.car_fn_toast_antibuks, R.string.car_fn_toast_status_on_m)
        }
    }

    private suspend fun triggerLight(): Boolean {
        val current = car.getIntProperty(CarPropertyKey.SETTING_FUNC_LAMP_EXTERIOR_LIGHT_CONTROL)
        val turnOn = current == 0
        val next = if (turnOn) CarFunctionIds.LIGHT_AUTO else 0
        car.setPropertyIntValue(
            CarPropertyKey.SETTING_FUNC_LAMP_EXTERIOR_LIGHT_CONTROL,
            Integer.MIN_VALUE,
            next
        )
        toastLight(next)
        return turnOn
    }

    private suspend fun toastLight(value: Int) {
        when (value) {
            CarFunctionIds.LIGHT_POS -> toast(R.string.car_fn_toast_light_pos)
            CarFunctionIds.LIGHT_LOW -> toast(R.string.car_fn_toast_light_low)
            CarFunctionIds.LIGHT_AUTO -> toast(R.string.car_fn_toast_light_auto)
            else -> toast(R.string.car_fn_toast_light_title, R.string.car_fn_toast_status_off_m)
        }
    }

    private suspend fun toggleFrontDefrost() {
        val model = carModel ?: return
        val id = CarFunctionIds.frontDefrostId(model)
        val current = car.getIntProperty(id)
        val enable = current != 1
        car.setPropertyIntValue(id, Integer.MIN_VALUE, if (enable) 1 else 0)
        if (enable) {
            toast(R.string.car_fn_toast_front_on)
        } else {
            toast(R.string.car_fn_toast_front_on, R.string.car_fn_toast_status_off_n)
        }
    }

    private suspend fun toggleMaxFan() {
        val current = car.getIntProperty(CarPropertyKey.HVAC_FUNC_DEFROST_FRONT_MAX)
        val enable = current != 1
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_DEFROST_FRONT_MAX,
            Integer.MIN_VALUE,
            if (enable) 1 else 0
        )
        if (enable) {
            toast(R.string.car_fn_toast_max_defrost_on)
        } else {
            toast(R.string.car_fn_toast_max_defrost_on, R.string.car_fn_toast_status_off_m)
        }
    }

    private suspend fun toggleRearDefrost() {
        val current = car.getIntProperty(CarPropertyKey.HVAC_FUNC_DEFROST_REAR)
        val enable = current != 1
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_DEFROST_REAR,
            Integer.MIN_VALUE,
            if (enable) 1 else 0
        )
        if (enable) {
            toast(R.string.car_fn_toast_rear_on)
        } else {
            toast(R.string.car_fn_toast_rear_on, R.string.car_fn_toast_status_off_n)
        }
    }

    private suspend fun toggleTrunk() {
        val area = CarFunctionIds.ZONE_TRUNK
        val current = car.readLevelValue(CarPropertyKey.BCM_FUNC_DOOR, area)
        val open = current != CarFunctionIds.TRUNK_OPEN
        car.setPropertyIntValue(
            CarPropertyKey.BCM_FUNC_DOOR,
            area,
            if (open) CarFunctionIds.TRUNK_OPEN else CarFunctionIds.TRUNK_CLOSE
        )
        if (open) {
            toast(R.string.car_fn_toast_trunk_open)
        } else {
            toast(R.string.car_fn_toast_trunk_open, R.string.car_fn_toast_trunk_closing)
        }
    }

    private suspend fun toggleMirrors() {
        val current = car.getIntProperty(CarPropertyKey.BCM_FUNC_FOLD_REAR_MIRROR)
        val fold = current != 1
        car.setPropertyIntValue(
            CarPropertyKey.BCM_FUNC_FOLD_REAR_MIRROR,
            Integer.MIN_VALUE,
            if (fold) 1 else 0
        )
        if (fold) {
            toast(R.string.car_fn_toast_mirrors_folding, R.string.car_fn_toast_mirrors)
        } else {
            toast(R.string.car_fn_toast_mirrors_unfolding, R.string.car_fn_toast_mirrors)
        }
    }

    private suspend fun toggleWipers() {
        val area = CarFunctionIds.ZONE_DRIVER
        val current = car.readLevelValue(
            CarPropertyKey.SETTING_FUNC_WINDSCREEN_SERVICE_POSITION,
            area
        )
        val enable = current != 1
        car.setPropertyIntValue(
            CarPropertyKey.SETTING_FUNC_WINDSCREEN_SERVICE_POSITION,
            area,
            if (enable) 1 else 0
        )
    }

    private suspend fun applyMeHot() {
        refreshTempLimits()
        val currentTemp = car.getFloatProperty(
            CarPropertyKey.HVAC_FUNC_TEMP,
            CarFunctionIds.ZONE_DRIVER
        )
        if (currentTemp >= 0f) meHotSavedTemp = currentTemp
        val fanZone = CarFunctionIds.ZONE_ROW_1_ALL
        if (isFanAutoMode(fanZone)) {
            val currentFan = car.getIntProperty(CarPropertyKey.HVAC_FUNC_AUTO_FAN_SETTING, fanZone)
            if (currentFan != -1) {
                meHotSavedFanMode = CarPropertyKey.HVAC_FUNC_AUTO_FAN_SETTING
                meHotSavedFanValue = currentFan
            }
        } else {
            val currentFan = car.getIntProperty(CarPropertyKey.HVAC_FUNC_FAN_SPEED, fanZone)
            if (currentFan != -1) {
                meHotSavedFanMode = CarPropertyKey.HVAC_FUNC_FAN_SPEED
                meHotSavedFanValue = currentFan
            }
        }
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_AC,
            Integer.MIN_VALUE,
            1
        )
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_CIRCULATION,
            Integer.MIN_VALUE,
            CarFunctionIds.CIRCULATION_ON
        )
        car.setPropertyFloatValue(
            CarPropertyKey.HVAC_FUNC_TEMP,
            CarFunctionIds.ZONE_DRIVER,
            tempLo
        )
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_AUTO_FAN_SETTING,
            CarFunctionIds.ZONE_ROW_1_ALL,
            CarFunctionIds.AUTO_FAN_HIGH
        )
        if (carModel != CarModel.CITYRAY) {
            car.setPropertyIntValue(
                CarPropertyKey.HVAC_FUNC_SEAT_VENTILATION,
                CarFunctionIds.ZONE_DRIVER,
                CarFunctionIds.SEAT_VENT_L3
            )
        }
        meHotActive = true
        toast(R.string.car_fn_toast_me_hot)
    }

    private suspend fun applyMeCooled() {
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_CIRCULATION,
            Integer.MIN_VALUE,
            CarFunctionIds.CIRCULATION_OFF
        )
        meHotSavedTemp?.let { temp ->
            car.setPropertyFloatValue(
                CarPropertyKey.HVAC_FUNC_TEMP,
                CarFunctionIds.ZONE_DRIVER,
                temp
            )
        }
        val fanProperty = meHotSavedFanMode
        val fanValue = meHotSavedFanValue
        if (fanProperty != null && fanValue != null) {
            car.setPropertyIntValue(
                fanProperty,
                CarFunctionIds.ZONE_ROW_1_ALL,
                fanValue
            )
        }
        if (carModel != CarModel.CITYRAY) {
            car.setPropertyIntValue(
                CarPropertyKey.HVAC_FUNC_SEAT_VENTILATION,
                CarFunctionIds.ZONE_DRIVER,
                0
            )
        }
        meHotActive = false
        toast(R.string.car_fn_toast_me_cooled)
    }

    suspend fun isMeColdActive(): Boolean =
        meColdActive || (car.readMeColdLevel() ?: false)

    private suspend fun applyMeCold() {
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_SEAT_HEATING,
            CarFunctionIds.ZONE_DRIVER,
            CarFunctionIds.SEAT_HEAT_L3
        )
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_STEERING_WHEEL_HEAT,
            Integer.MIN_VALUE,
            CarFunctionIds.STEERING_HEAT_L3
        )
        meColdActive = true
        toast(R.string.car_fn_toast_me_cold)
    }

    private suspend fun applyMeWarmed() {
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_SEAT_HEATING,
            CarFunctionIds.ZONE_DRIVER,
            0
        )
        setHeatVentLevel(
            CarFunction.WHEEL_HEAT,
            CarPropertyKey.HVAC_FUNC_STEERING_WHEEL_HEAT,
            Integer.MIN_VALUE,
            0
        )
        meColdActive = false
        toast(R.string.car_fn_toast_me_warmed)
    }

    private suspend fun adjustTemp(up: Boolean) {
        refreshTempLimits()
        val current = car.getFloatProperty(
            CarPropertyKey.HVAC_FUNC_TEMP,
            CarFunctionIds.ZONE_DRIVER
        )
        val base = if (current < 0f) 22f else current
        val step = climateTempStep().coerceIn(0.5f, 1.0f)
        val next = when {
            step >= 1.0f && up && isAtTempLimit(base, tempLo) ->
                ceil(tempLo).coerceAtMost(tempHi)
            step >= 1.0f && !up && isAtTempLimit(base, tempHi) ->
                floor(tempHi).coerceAtLeast(tempLo)
            else -> {
                val rawNext = base + if (up) step else -step
                when {
                    rawNext <= tempLo -> tempLo
                    rawNext >= tempHi -> tempHi
                    else -> rawNext
                }
            }
        }
        if (next == base) return
        car.setPropertyFloatValue(
            CarPropertyKey.HVAC_FUNC_TEMP,
            CarFunctionIds.ZONE_DRIVER,
            next
        )
    }

    private fun isAtTempLimit(value: Float, limit: Float): Boolean =
        abs(value - limit) < 0.01f

    private suspend fun refreshTempLimits() {
        val lo = car.readTempLimit(CarPropertyKey.HVAC_FUNC_TEMP_MIN)
        val hi = car.readTempLimit(CarPropertyKey.HVAC_FUNC_TEMP_MAX)
        if (lo >= 0f && hi >= 0f && hi > lo) {
            tempLo = lo
            tempHi = hi
        }
    }

    private suspend fun adjustFan(up: Boolean) {
        val zone = CarFunctionIds.ZONE_ROW_1_ALL
        when (carModel) {
            CarModel.ATLAS -> adjustFanByLevel(up, zone)
            CarModel.PREFACE, CarModel.CITYRAY -> adjustFanBlower(up, zone)
            null -> Unit
        }
    }

    private suspend fun adjustFanBlower(up: Boolean, zone: Int) {
        car.setPropertyIntValue(
            CarPropertyKey.HVAC_FUNC_FAN_SPEED_BLOWER,
            zone,
            if (up) CarFunctionIds.FAN_BLOWER_UP else CarFunctionIds.FAN_BLOWER_DOWN
        )
    }

    private suspend fun adjustFanByLevel(up: Boolean, zone: Int) {
        if (isFanAutoMode(zone)) {
            val levels = if (carModel == CarModel.ATLAS) {
                CarFunctionIds.ATLAS_AUTO_FAN_LEVELS
            } else {
                CarFunctionIds.AUTO_FAN_LEVELS
            }
            cycleAbsoluteLevel(CarPropertyKey.HVAC_FUNC_AUTO_FAN_SETTING, zone, levels, up)
        } else {
            cycleAbsoluteLevel(
                CarPropertyKey.HVAC_FUNC_FAN_SPEED,
                zone,
                CarFunctionIds.MANUAL_FAN_LEVELS,
                up,
            )
        }
    }

    private suspend fun isFanAutoMode(zone: Int): Boolean {
        val current = car.getIntProperty(CarPropertyKey.HVAC_FUNC_AUTO_FAN_SETTING, zone)
        return current in CarFunctionIds.ATLAS_AUTO_FAN_ALL
    }

    private suspend fun cycleAbsoluteLevel(
        propertyId: Int,
        zone: Int,
        levels: List<Int>,
        up: Boolean,
    ) {
        if (levels.isEmpty()) return
        val current = car.getIntProperty(propertyId, zone)
        val index = levels.indexOf(current).takeIf { it >= 0 }
            ?: if (up) 0 else levels.lastIndex
        val nextIndex = if (up) {
            if (index >= levels.lastIndex) levels.lastIndex else index + 1
        } else {
            if (index <= 0) 0 else index - 1
        }
        car.setPropertyIntValue(propertyId, zone, levels[nextIndex])
    }

    private suspend fun toast(@androidx.annotation.StringRes res: Int) {
        if (silentToasts) return
        CarFunctionToast.show(context, context.getString(res))
    }

    private suspend fun toast(
        @androidx.annotation.StringRes titleRes: Int,
        @androidx.annotation.StringRes subtitleRes: Int,
    ) {
        if (silentToasts) return
        CarFunctionToast.show(
            context,
            context.getString(titleRes),
            context.getString(subtitleRes),
        )
    }

    private suspend fun toast(
        @androidx.annotation.StringRes titleRes: Int,
        subtitle: String,
    ) {
        if (silentToasts) return
        CarFunctionToast.show(context, context.getString(titleRes), subtitle)
    }

    private suspend fun toast(text: String) {
        if (silentToasts) return
        CarFunctionToast.show(context, text)
    }

    private fun Int.isMediaPadKey(): Boolean =
        this == KEY_PREV || this == KEY_NEXT || this == KEY_PLAY

    companion object {
        private val CLIMATE_QUERY_URI = Uri.parse("content://com.geely.hvac/hvac/query")
        private const val CLIMATE_QUERY_OPEN = "open"
        private const val CLIMATE_QUERY_CLOSE = "close"
        private const val CLIMATE_QUERY_GET_VISIBILITY = "getVisibility"
        private const val ATLAS_CLIMATE_CLOSE = 450L
        private const val XCAPA_PACKAGE = "com.ecarx.xcapa"
        private const val XCAPA_ACTIVITY = "com.ecarx.xcapa.MainApaActivity"

        private const val LEVEL_LOCK_SEC = 5
        private const val WHEEL_AUTO_OFF_TIMEOUT_MS = 3_000L
        private const val DEFAULT_TEMP_HI = 28f
        private const val SEAT_MEMORY_PACKAGE = "com.geely.hvac"
        private const val SEAT_MEMORY_ACTIVITY =
            "com.geely.hvac.activity.SeatSetDetailActivity"
        private const val HVAC_MAIN_ACTIVITY =
            "com.geely.hvac.activity.GlyMainActivity"
        private const val ENTER_HVAC_PAGE = "enter_hvac_page"
        private const val ENTER_SEAT_PAGE = "enter_seat_page"
        private const val HVAC_PAGE_SEAT = 1
        private const val SEAT_PAGE_POSITION = 4
        const val KEY_PREV = 200088
        const val KEY_NEXT = 200087
        const val KEY_PLAY = 200085
    }
}
