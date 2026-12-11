package com.kujang.gamespace

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences("gs", Context.MODE_PRIVATE)
            if (prefs.getBoolean("bridge_enabled", false)) {
                context.startForegroundService(Intent(context, BridgeService::class.java))
            }
        }
    }
}
