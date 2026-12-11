package com.salat.gbinder.adb.domain.repository

import com.salat.gbinder.adb.data.entity.AdbCommandResult
import com.salat.gbinder.adb.data.entity.AdbConnectionState
import com.salat.gbinder.entity.AdbRecentTaskInfo
import kotlinx.coroutines.flow.StateFlow

interface AdbRepository {
    val connectionState: StateFlow<AdbConnectionState>

    suspend fun execute(command: String): String

    // Keeps the command output even when the exit code is not zero
    suspend fun executeRaw(command: String): AdbCommandResult

    suspend fun executeBackground(command: String, timeoutMs: Long): AdbCommandResult

    fun cancelTerminalCommand()

    suspend fun setAtlasWheelSettings(): String

    suspend fun isAppInFreeform(packageName: String): Boolean?

    suspend fun isAppLaunched(packageName: String): Boolean

    suspend fun getTaskId(packageName: String): Int?

    suspend fun forceStop(packageName: String): String

    suspend fun forceStop(vararg packageNames: String): String

    suspend fun allowActivateVpnAppOp(packageName: String): String

    suspend fun enablePackage(packageName: String): String

    suspend fun enableAndLaunchApp(packageName: String, launchActivity: String?): String

    suspend fun disableUserPackage(packageName: String): String

    suspend fun restartLauncher3(): String

    suspend fun minimize(taskId: Int)

    suspend fun getForegroundAppPackageName(): String?

    suspend fun getRecentTasksFromActivitiesDump(): List<AdbRecentTaskInfo>

    suspend fun pressHome()

    suspend fun pressBack()
}
