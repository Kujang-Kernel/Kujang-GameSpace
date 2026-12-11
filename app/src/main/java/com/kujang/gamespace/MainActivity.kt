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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        satSeek = findViewById(R.id.satSeek)
        valSeek = findViewById(R.id.valSeek)
        satText = findViewById(R.id.satValue)
        valText = findViewById(R.id.valValue)
        status = findViewById(R.id.rootStatus)

        satSeek.setOnSeekBarChangeListener(simpleListener { satText.text = it.toString() })
        valSeek.setOnSeekBarChangeListener(simpleListener { valText.text = it.toString() })

        findViewById<Button>(R.id.applyBtn).setOnClickListener {
            runRoot { RootBridge.writeKcal(satSeek.progress, valSeek.progress) }
        }
        findViewById<Button>(R.id.resetBtn).setOnClickListener {
            satSeek.progress = 255
            valSeek.progress = 255
            runRoot { RootBridge.writeKcal(255, 255) }
        }
        findViewById<Button>(R.id.readBtn).setOnClickListener {
            runRoot {
                val (s, v) = RootBridge.readKcal()
                Pair("sat=$s val=$v", null)
            }
        }
        findViewById<Button>(R.id.batteryBtn).setOnClickListener { runRoot { RootBridge.setProfile(1) } }
        findViewById<Button>(R.id.balancedBtn).setOnClickListener { runRoot { RootBridge.setProfile(2) } }
        findViewById<Button>(R.id.perfBtn).setOnClickListener { runRoot { RootBridge.setProfile(3) } }
        findViewById<Button>(R.id.updateBtn).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Kujang-Kernel/Kujang-GameSpace/releases")))
        }

        thread {
            val ok = RootBridge.isRoot()
            runOnUiThread {
                status.text = getString(R.string.root_status).replace("checking…", if (ok) "granted" else "NOT granted")
            }
        }
    }

    private fun simpleListener(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = onChange(progress)
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }

    private fun runRoot(action: () -> Any?) {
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
