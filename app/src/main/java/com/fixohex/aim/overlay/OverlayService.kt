package com.fixohex.aim.overlay

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.view.*
import android.widget.*
import androidx.core.app.NotificationCompat
import com.fixohex.aim.aim.AimEngine
import com.fixohex.aim.capture.ScreenCapture
import com.fixohex.aim.detect.Detector
import com.fixohex.aim.optimize.GameOptimizer
import com.fixohex.aim.root.RootManager
import java.util.concurrent.atomic.AtomicInteger

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private var aimEngine: AimEngine? = null
    private var detector: Detector? = null
    private var capture: ScreenCapture? = null

    private val frameCount = AtomicInteger(0)
    private val detectCount = AtomicInteger(0)
    @Volatile private var lastError: String = ""
    private var debugText: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(1, notif)
        }

        try {
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            overlayView = buildPanel()
            windowManager.addView(overlayView, buildParams())
        } catch (t: Throwable) {
            Toast.makeText(this, "Overlay error: ${t.message}", Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra("resultCode", -1) ?: -1
        val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra("data")
        }

        if (resultCode == Activity.RESULT_OK && data != null && capture == null) {
            try {
                val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val projection = mpm.getMediaProjection(resultCode, data)
                val dm = resources.displayMetrics

                detector = Detector(this).apply {
                    screenCenterX = dm.widthPixels / 2f
                    screenCenterY = dm.heightPixels / 2f
                }
                aimEngine = AimEngine(detector!!).apply { start() }

                capture = ScreenCapture(
                    this, projection,
                    dm.widthPixels, dm.heightPixels, dm.densityDpi
                ) { bmp ->
                    frameCount.incrementAndGet()
                    try {
                        val boxes = detector!!.detect(bmp)
                        if (boxes.isNotEmpty()) {
                            detectCount.addAndGet(boxes.size)
                        }
                        aimEngine!!.updateDetections(boxes)
                        lastError = ""
                    } catch (t: Throwable) {
                        lastError = t.message ?: "detect err"
                    }
                }
                capture?.start()
            } catch (t: Throwable) {
                Toast.makeText(this, "Capture error: ${t.message}", Toast.LENGTH_LONG).show()
                lastError = t.message ?: "capture err"
            }
        }
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val channelId = "fixohex"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "FixoHex", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("FixoHex")
            .setContentText("Aim assist running")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
    }

    private fun buildParams(): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xCC10101E.toInt())
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), 0x33FF2D6F)
            }
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }

        val title = TextView(this).apply {
            text = "FIXOHEX CONTROL"
            setTextColor(0xFFFF2D6F.toInt())
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        debugText = TextView(this).apply {
            text = "f:0 b:0"
            setTextColor(0xFF00F0FF.toInt())
            textSize = 10f
        }

        val handler = Handler(mainLooper)
        val runnable = object : Runnable {
            override fun run() {
                val err = lastError
                debugText?.text = if (err.isEmpty()) {
                    "f:${frameCount.get()} b:${detectCount.get()}"
                } else {
                    "f:${frameCount.get()} b:${detectCount.get()} | $err"
                }
                handler.postDelayed(this, 500)
            }
        }
        handler.post(runnable)

        val ratioLabel = TextView(this).apply {
            text = "Head Ratio: 65%"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 13f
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
            setOnCheckedChangeListener { _, checked -> GameOptimizer.unlockFps(checked) }
        }

        val rootInputToggle = Switch(this).apply {
            text = "Root Input"
            setTextColor(0xFFFFFFFF.toInt())
            isChecked = RootManager.isReady()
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
        root.addView(debugText)
        root.addView(ratioLabel)
        root.addView(ratioSlider)
        root.addView(fpsToggle)
        root.addView(rootInputToggle)
        root.addView(optimizeBtn)
        root.addView(closeBtn)
        return root
    }

    override fun onDestroy() {
        super.onDestroy()
        aimEngine?.stop()
        capture?.stop()
        detector?.close()
        if (::overlayView.isInitialized) {
            try { windowManager.removeView(overlayView) } catch (_: Throwable) {}
        }
    }
}
