package com.kujang.gamespace

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var satSeek: SeekBar
    private lateinit var valSeek: SeekBar
    private lateinit var satText: TextView
    private lateinit var valText: TextView
    private lateinit var status: TextView
    private lateinit var bridgeBtn: Button
    private val prefs by lazy { getSharedPreferences("gs", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        satSeek = findViewById(R.id.satSeek)
        valSeek = findViewById(R.id.valSeek)
        satText = findViewById(R.id.satValue)
        valText = findViewById(R.id.valValue)
        status = findViewById(R.id.rootStatus)
        bridgeBtn = findViewById(R.id.bridgeBtn)

        satSeek.setOnSeekBarChangeListener(simpleListener { satText.text = it.toString() })
        valSeek.setOnSeekBarChangeListener(simpleListener { valText.text = it.toString() })

        findViewById<Button>(R.id.applyBtn).setOnClickListener { manual { RootBridge.writeKcal(satSeek.progress, valSeek.progress) } }
        findViewById<Button>(R.id.resetBtn).setOnClickListener {
            satSeek.progress = 255
            valSeek.progress = 255
            manual { RootBridge.writeKcal(255, 255) }
        }
        findViewById<Button>(R.id.readBtn).setOnClickListener {
            manual {
                val (s, v) = RootBridge.readKcal()
                Pair("sat=$s val=$v", null)
            }
        }
        findViewById<Button>(R.id.batteryBtn).setOnClickListener { manual { RootBridge.setProfile(1) } }
        findViewById<Button>(R.id.balancedBtn).setOnClickListener { manual { RootBridge.setProfile(2) } }
        findViewById<Button>(R.id.perfBtn).setOnClickListener { manual { RootBridge.setProfile(3) } }
        findViewById<Button>(R.id.updateBtn).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Kujang-Kernel/Kujang-GameSpace/releases")))
        }

        bridgeBtn.setOnClickListener {
            val on = prefs.getBoolean("bridge_enabled", false)
            prefs.edit().putBoolean("bridge_enabled", !on).apply()
            if (on) {
                startService(Intent(this, BridgeService::class.java).setAction(BridgeService.ACTION_STOP))
            } else {
                startForegroundService(Intent(this, BridgeService::class.java))
            }
            bridgeBtn.text = getString(if (!on) R.string.bridge_on else R.string.bridge_off)
            Toast.makeText(this, if (!on) "Bridge started" else "Bridge stopped", Toast.LENGTH_SHORT).show()
        }

        thread {
            val ok = RootBridge.isRoot()
            val module = RootBridge.bridgeModuleInstalled()
            runOnUiThread {
                status.text = getString(R.string.root_status).replace("checking…", if (ok) "granted" else "NOT granted") +
                    if (module) "\nWARNING: KSU bridge module still installed — uninstall it to avoid conflict." else ""
                bridgeBtn.text = getString(if (prefs.getBoolean("bridge_enabled", false)) R.string.bridge_on else R.string.bridge_off)
            }
        }
    }

    private fun simpleListener(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = onChange(progress)
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }

    private fun manual(action: () -> Any?) {
        thread {
            val result = action()
            runOnUiThread {
                val msg = when (result) {
                    is Pair<*, *> -> result.first as? String ?: "done"
                    is String -> if (result.isBlank()) "done" else result.trim()
                    else -> "done"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
