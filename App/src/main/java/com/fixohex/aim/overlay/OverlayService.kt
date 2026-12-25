package com.fixohex.aim.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import com.fixohex.aim.aim.AimEngine
import com.fixohex.aim.detect.Detector
import com.fixohex.aim.optimize.GameOptimizer
import com.fixohex.aim.shizuku.ShizukuManager

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private var aimEngine: AimEngine? = null
    private var detector: Detector? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        overlayView = buildPanel()
        windowManager.addView(overlayView, params)

        if (!ShizukuManager.isReady()) {
            Toast.makeText(this, "Shizuku not ready", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC0A0A0F.toInt())
            setPadding(24, 24, 24, 24)
        }

        val title = TextView(this).apply {
            text = "FIXOHEX"
            setTextColor(0xFFFF2D6F.toInt())
            textSize = 16f
        }

        val ratioLabel = TextView(this).apply {
            text = "Head Ratio: 65%"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 12f
        }

        val ratioSlider = SeekBar(this).apply {
            max = 100
            progress = 65
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val clamped = p.coerceIn(60, 70)
                    ratioLabel.text = "Head Ratio: $clamped%"
                    aimEngine?.setHeadRatio(clamped / 100f)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val fpsToggle = Switch(this).apply {
            text = "120 FPS Unlock"
            setTextColor(0xFFFFFFFF.toInt())
            setOnCheckedChangeListener { _, checked ->
                GameOptimizer.unlockFps(checked)
            }
        }

        val optimizeBtn = Button(this).apply {
            text = "Optimize Game"
            setOnClickListener { GameOptimizer.optimize() }
        }

        val closeBtn = Button(this).apply {
            text = "Close"
            setOnClickListener { stopSelf() }
        }

        root.addView(title)
        root.addView(ratioLabel)
        root.addView(ratioSlider)
        root.addView(fpsToggle)
        root.addView(optimizeBtn)
        root.addView(closeBtn)
        return root
    }

    override fun onDestroy() {
        super.onDestroy()
        aimEngine?.stop()
        detector?.close()
        if (::overlayView.isInitialized) windowManager.removeView(overlayView)
    }
}