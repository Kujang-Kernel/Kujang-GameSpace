package com.kujang.gamespace

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.ArrayAdapter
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
        findViewById<Button>(R.id.batteryBtn).setOnClickListener { selectMode(1) }
        findViewById<Button>(R.id.balancedBtn).setOnClickListener { selectMode(2) }
        findViewById<Button>(R.id.perfBtn).setOnClickListener { selectMode(3) }
        findViewById<Button>(R.id.addGameBtn).setOnClickListener {
            val pkg = RootBridge.currentApp()
            if (pkg != null) {
                val games = prefs.getStringSet("games", emptySet())!!.toMutableSet()
                games.add(pkg)
                prefs.edit().putStringSet("games", games).apply()
                Toast.makeText(this, "Added: $pkg", Toast.LENGTH_SHORT).show()
                refreshGames()
        val spinner = findViewById<Spinner>(R.id.appSpinner)
        val pm = packageManager
        val installed = pm.getInstalledApplications(0)
            .filter { it.enabled && pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { it.packageName }
            .sorted()
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, installed)
        findViewById<Button>(R.id.addQuickBtn).setOnClickListener {
            val pkg = spinner.selectedItem as? String ?: return@setOnClickListener
            val q = prefs.getStringSet("quick_apps", emptySet())!!.toMutableSet()
            q.add(pkg)
            prefs.edit().putStringSet("quick_apps", q).apply()
            Toast.makeText(this, "Quick: $pkg", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.addGameFromSpinnerBtn).setOnClickListener {
            val pkg = spinner.selectedItem as? String ?: return@setOnClickListener
            val g = prefs.getStringSet("games", emptySet())!!.toMutableSet()
            g.add(pkg)
            prefs.edit().putStringSet("games", g).apply()
            refreshGames()
            Toast.makeText(this, "Game: $pkg", Toast.LENGTH_SHORT).show()
        }
            } else Toast.makeText(this, "No foreground app", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.removeGameBtn).setOnClickListener {
            val pkg = RootBridge.currentApp()
            if (pkg != null) {
                val games = prefs.getStringSet("games", emptySet())!!.toMutableSet()
                games.remove(pkg)
                prefs.edit().putStringSet("games", games).apply()
                Toast.makeText(this, "Removed: $pkg", Toast.LENGTH_SHORT).show()
                refreshGames()
            } else Toast.makeText(this, "No foreground app", Toast.LENGTH_SHORT).show()
        }
        refreshGames()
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

    private fun selectMode(mode: Int) {
        prefs.edit().putInt("mode", mode).apply()
        manual { RootBridge.setMode(mode) }
    }

    private fun refreshGames() {
        val games = prefs.getStringSet("games", emptySet()) ?: emptySet()
        findViewById<TextView>(R.id.gamesText).text =
            if (games.isEmpty()) "Game list: (empty)" else "Games: " + games.joinToString(", ")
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
