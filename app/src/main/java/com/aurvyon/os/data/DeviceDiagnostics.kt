package com.aurvyon.os.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs

data class DeviceSnapshot(
    val manufacturerAndModel: String,
    val androidRelease: String,
    val apiLevel: Int,
    val architecture: String,
    val totalMemoryMb: Long,
    val availableMemoryMb: Long,
    val appStorageAvailableGb: Double
)

object DeviceDiagnostics {
    fun read(context: Context): DeviceSnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val stat = StatFs(context.filesDir.absolutePath)
        val storageGb = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)

        return DeviceSnapshot(
            manufacturerAndModel = (Build.MANUFACTURER + " " + Build.MODEL).trim(),
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            architecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            totalMemoryMb = memoryInfo.totalMem / (1024L * 1024L),
            availableMemoryMb = memoryInfo.availMem / (1024L * 1024L),
            appStorageAvailableGb = storageGb
        )
    }
}
