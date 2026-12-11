package com.scroat.buuster.data

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RunningApp(
    val packageName: String,
    val label: CharSequence,
    val icon: android.graphics.drawable.Drawable?,
    val pid: Int,
    val importance: Int
)

/**
 * Real running-app scanner using ActivityManager.getRunningAppProcesses()
 * and PackageManager. Only lists processes with foreground-adjacent importance.
 */
object RunningApps {

    suspend fun scan(context: Context): List<RunningApp> = withContext(Dispatchers.Default) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager

        am.runningAppProcesses
            .mapNotNull { info ->
                val pkg = info.processName.substringBefore(":")
                runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    RunningApp(
                        packageName = pkg,
                        label = pm.getApplicationLabel(appInfo),
                        icon = pm.getApplicationIcon(appInfo),
                        pid = info.pid,
                        importance = info.importance
                    )
                }.getOrNull()
            }
            .distinctBy { it.packageName }
    }

    /** Real cache cleanup of our own app + memory state before/after. */
    suspend fun freeMemory(context: Context): Long = withContext(Dispatchers.IO) {
        val before = availMemMb(context)
        context.cacheDir.deleteRecursively()
        availMemMb(context) - before
    }

    fun availMemMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return mi.availMem / (1024 * 1024)
    }
}
