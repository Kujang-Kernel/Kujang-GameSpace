package com.kujang.gamespace

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import kotlin.concurrent.thread

class BridgeService : Service() {
    @Volatile private var running = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(1, notification("Starting…"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        thread {
            var lastProp = ""
            var lastSession = ""
            while (running) {
                try {
                    val prop = RootBridge.readProp()
                    if (prop != lastProp) {
                        val mode = if (prop == "1") 3 else 2
                        RootBridge.setProfile(mode)
                        RootBridge.appendLog("prop=$prop -> kp_mode=$mode")
                        lastProp = prop
                    }

                    val pkg = RootBridge.sessionPackage()
                    val inSession = pkg != null
                    if (inSession != lastSession.toBoolean()) {
                        if (inSession) {
                            RootBridge.writeKcal(275, 265)
                            RootBridge.appendLog("KCAL ON session=$pkg")
                        } else {
                            RootBridge.writeKcal(255, 255)
                            RootBridge.appendLog("KCAL OFF")
                        }
                        lastSession = inSession.toString()
                    }
                } catch (e: Exception) {
                    Log.e("KujangBridge", "poll", e)
                }
                Thread.sleep(1000)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        RootBridge.writeKcal(255, 255)
        super.onDestroy()
    }

    private fun createChannel() {
        val m = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL, "Kujang GameSpace Bridge", NotificationManager.IMPORTANCE_LOW)
        m.createNotificationChannel(ch)
    }

    private fun notification(text: String): Notification =
        Notification.Builder(this, CHANNEL)
            .setContentTitle("Kujang GameSpace Bridge")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .build()

    companion object {
        const val ACTION_STOP = "com.kujang.gamespace.STOP"
        const val CHANNEL = "kujang_bridge"
    }
}
