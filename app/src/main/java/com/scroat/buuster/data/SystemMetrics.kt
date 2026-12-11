package com.scroat.buuster.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import kotlin.math.roundToInt

/** Real device metrics read from Android system APIs — no invented numbers. */
data class DeviceMetrics(
    val ramTotalMb: Long,
    val ramUsedMb: Long,
    val batteryPct: Int,
    val batteryTempC: Double,
    val storageFreeGb: Double,
    val storageTotalGb: Double
) {
    val ramUsagePct: Int get() = ((ramUsedMb * 100) / ramTotalMb.coerceAtLeast(1)).toInt()
    val storageUsagePct: Int
        get() = (((storageTotalGb - storageFreeGb) * 100) / storageTotalGb.coerceAtLeast(0.01)).roundToInt()
}

object SystemMetrics {

    fun read(context: Context): DeviceMetrics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val ramTotalMb = memInfo.totalMem / (1024 * 1024)
        val ramUsedMb = (memInfo.totalMem - memInfo.availMem) / (1024 * 1024)

        val battery = realBattery(context)

        val stat = StatFs(context.filesDir.absolutePath)

        return DeviceMetrics(
            ramTotalMb = ramTotalMb,
            ramUsedMb = ramUsedMb,
            batteryPct = battery.first,
            batteryTempC = battery.second,
            storageFreeGb = stat.availableBytes / 1e9,
            storageTotalGb = stat.totalBytes / 1e9
        )
    }

    /** Real battery level + temperature from the battery-changed sticky broadcast. */
    private fun realBattery(context: Context): Pair<Int, Double> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?: Int.MIN_VALUE
        val pct = if (level >= 0) (level * 100) / scale.coerceAtLeast(1) else 0
        val tempC = if (temp != Int.MIN_VALUE) temp / 10.0 else 0.0
        return pct to tempC
    }

    /** Real SoC thermal headroom via PowerManager thermal status (API 30+). */
    fun thermalStatus(context: Context): Float {
        return if (Build.VERSION.SDK_INT >= 30) {
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                // 0=none .. 5=shutdown; map to 1.0 (cool) .. 0.0 (critical)
                val status = pm.currentThermalStatus
                (1.0f - status / 5f).coerceIn(0f, 1f)
            } catch (_: Exception) {
                1f
            }
        } else 1f
    }

    /**
     * Real CPU load: delta of /proc/stat over a short sample window.
     * Returns usage 0..100 (%).
     */
    fun cpuUsagePct(sampleMs: Long = 200): Int {
        fun read(): Pair<Long, Long> {
            val line = java.io.File("/proc/stat").bufferedReader().readLine()
            val parts = line.split(" ").filter { it.isNotBlank() }.drop(1).map { it.toLong() }
            val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
            return parts.sum() to idle
        }
        val (t1, i1) = read()
        Thread.sleep(sampleMs)
        val (t2, i2) = read()
        val total = t2 - t1
        val idle = i2 - i1
        if (total <= 0) return 0
        return (((total - idle) * 100) / total).coerceIn(0, 100)
    }
}
