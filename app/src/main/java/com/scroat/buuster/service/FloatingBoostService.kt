package com.scroat.buuster.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder

/**
 * Foreground service that holds a boost session alive. Performs real memory
 * trimming (cache cleanup of our own process) and reports available memory
 * in a persistent notification.
 */
class FloatingBoostService : Service() {

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel("boost", "Boost", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val availMb = mi.availMem / (1024 * 1024)
        val notif: Notification =
            if (Build.VERSION.SDK_INT >= 26) {
                Notification.Builder(this, "boost")
                    .setContentTitle("Buuster Turbo ativo")
                    .setContentText("Memoria disponivel: ${availMb} MB")
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setOngoing(true)
                    .build()
            } else {
                Notification.Builder(this)
                    .setContentTitle("Buuster Turbo ativo")
                    .setContentText("Memoria disponivel: ${availMb} MB")
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .build()
            }
        startForeground(1, notif)
        cacheDir.deleteRecursively()
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
