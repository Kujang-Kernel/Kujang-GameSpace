package com.kujang.gamespace

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import kotlin.concurrent.thread

class BridgeService : Service() {
    @Volatile private var running = true
    private lateinit var overlay: SidebarOverlay
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        overlay = SidebarOverlay(this)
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
            var lastSession = false
            val games = getSharedPreferences("gs", Context.MODE_PRIVATE)
                .getStringSet("games", emptySet()) ?: emptySet()
            while (running) {
                try {
                    val prop = RootBridge.readProp()
                    if (prop != lastProp) {
                        val mode = if (prop == "1") 3 else 2
                        RootBridge.setProfile(mode)
                        RootBridge.appendLog("prop=$prop -> kp_mode=$mode")
                        lastProp = prop
                    }

                    val pkg = RootBridge.currentApp()
                    val inClonedSession = pkg != null && games.contains(pkg)
                    val inSystemSession = RootBridge.sessionPackage() != null
                    val inSession = inClonedSession || inSystemSession
                    val sidebarOn = getSharedPreferences("gs", Context.MODE_PRIVATE)
                        .getBoolean("sidebar_enabled", false)
                    handler.post { if (sidebarOn && inSession) overlay.show() else overlay.hide() }
                    if (inSession != lastSession) {
                        if (inSession) {
                            RootBridge.writeKcal(275, 265)
                            RootBridge.appendLog("KCAL ON session=$pkg")
                        } else {
                            RootBridge.writeKcal(255, 255)
                            RootBridge.appendLog("KCAL OFF")
                        }
                        lastSession = inSession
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
        handler.post { overlay.hide() }
        RootBridge.writeKcal(255, 255)
        super.onDestroy()
    }

    private fun createChannel() {
        val m = getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(
            NotificationChannel(CHANNEL, "Kujang GameSpace Bridge", NotificationManager.IMPORTANCE_LOW)
        )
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
