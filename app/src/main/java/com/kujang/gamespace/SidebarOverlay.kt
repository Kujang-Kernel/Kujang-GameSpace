package com.kujang.gamespace

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Toast
import kotlin.concurrent.thread

class SidebarOverlay(private val context: Context) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private var params: WindowManager.LayoutParams? = null

    fun show() {
        if (view != null) return
        val v = LayoutInflater.from(context).inflate(R.layout.overlay_panel, null)
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 180
        }

        v.findViewById<Button>(R.id.ovBattery).setOnClickListener { mode(1) }
        v.findViewById<Button>(R.id.ovBalanced).setOnClickListener { mode(2) }
        v.findViewById<Button>(R.id.ovPerf).setOnClickListener { mode(3) }
        v.findViewById<Button>(R.id.ovCycle).setOnClickListener {
            val cur = prefs().getInt("mode", 1)
            mode(if (cur == 1) 2 else if (cur == 2) 3 else 1)
        }

        val sat = v.findViewById<SeekBar>(R.id.ovSat)
        sat.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {}
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {
                val value = s?.progress ?: 275
                thread { RootBridge.writeKcal(value, 265) }
                Toast.makeText(context, "sat=$value", Toast.LENGTH_SHORT).show()
            }
        })
        v.findViewById<Button>(R.id.ovApply).setOnClickListener {
            val value = sat.progress
            thread { RootBridge.writeKcal(value, 265) }
            Toast.makeText(context, "KCAL applied", Toast.LENGTH_SHORT).show()
        }

        val quickRow = v.findViewById<LinearLayout>(R.id.quickRow)
        quickRow.removeAllViews()
        val quick = prefs().getStringSet("quick_apps", emptySet())?.take(4) ?: emptyList()
        for (pkg in quick) {
            val b = Button(context)
            b.text = pkg.substringAfterLast('.').take(10)
            b.textSize = 10f
            b.layoutParams = LinearLayout.LayoutParams(0, 90, 1f)
            b.setOnClickListener {
                try {
                    val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    } else Toast.makeText(context, "No launch intent", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
            quickRow.addView(b)
        }

        v.findViewById<Button>(R.id.ovClose).setOnClickListener { hide() }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        v.findViewById<View>(R.id.overlayHandle).setOnTouchListener { _, event ->
            val p = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = p.x; initialY = p.y
                    initialTouchX = event.rawX; initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    p.x = initialX + (event.rawX - initialTouchX).toInt()
                    p.y = initialY + (event.rawY - initialTouchY).toInt()
                    wm.updateViewLayout(v, p)
                    true
                }
                else -> false
            }
        }

        wm.addView(v, params)
        view = v
    }

    fun hide() {
        view?.let { wm.removeView(it) }
        view = null
    }

    private fun prefs() = context.getSharedPreferences("gs", Context.MODE_PRIVATE)

    private fun mode(m: Int) {
        prefs().edit().putInt("mode", m).apply()
        thread { RootBridge.setMode(m) }
        Toast.makeText(context, "Mode $m", Toast.LENGTH_SHORT).show()
    }
}
