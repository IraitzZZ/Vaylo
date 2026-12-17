package com.vaylo.app.car

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import com.vaylo.app.MainActivity
import com.vaylo.app.R
import com.vaylo.app.VayloApplication
import kotlinx.coroutines.*

internal class ProjectedLocationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val nav get() = (application as VayloApplication).navigator
    private var watch: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP" || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED || nav.route == null) {
            nav.carNavigationActive = false
            stopSelf()
            return START_NOT_STICKY
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("car_location", "GPS para Android Auto", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 1, Intent(this, javaClass).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(this, "car_location").setSmallIcon(R.drawable.ic_locate)
            .setContentTitle("GPS de Vaylo para Android Auto")
            .setContentText("Abre Vaylo en el coche e inicia la ruta")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Desactivar", stop).build())
            .build()
        try {
            startForeground(620, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } catch (_: SecurityException) {
            stopSelf()
            return START_NOT_STICKY
        }
        nav.listen(this)
        watch?.cancel()
        watch = scope.launch {
            val prepared = SystemClock.elapsedRealtime()
            var wasActive = false
            while (isActive) {
                val active = nav.carNavigationActive
                if (nav.route == null || (!active && (wasActive ||
                            SystemClock.elapsedRealtime() - prepared >= 10 * 60_000L))) {
                    stopSelf()
                    break
                }
                wasActive = wasActive || active
                nav.expireFix()
                delay(1000)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        nav.unlisten(this)
        super.onDestroy()
    }

    companion object {
        fun prepare(context: Context): Boolean = runCatching {
            context.startForegroundService(Intent(context, ProjectedLocationService::class.java))
        }.isSuccess
    }
}
