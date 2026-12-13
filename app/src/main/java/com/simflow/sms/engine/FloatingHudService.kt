package com.simflow.sms.engine

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.simflow.sms.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FloatingHudService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var collectJob: Job? = null
    private var windowManager: WindowManager? = null
    private var hudView: View? = null
    private var statusTextView: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(28, 16, 20, 16)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#0F3E7A"), Color.parseColor("#00B14F"))
            ).apply {
                cornerRadius = 60f
                setStroke(2, Color.parseColor("#66FFFFFF"))
            }
            elevation = 12f
        }

        val tvStatus = TextView(this).apply {
            text = "Putie: Đang gửi..."
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(0, 0, 16, 0)
        }
        statusTextView = tvStatus

        val btnStop = TextView(this).apply {
            text = "Dừng"
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(18, 8, 18, 8)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60012"))
                cornerRadius = 40f
            }
            setOnClickListener {
                val stopIntent = Intent(this@FloatingHudService, SmsSenderForegroundService::class.java).apply {
                    action = SmsSenderForegroundService.ACTION_STOP
                }
                startService(stopIntent)
                stopSelf()
            }
        }

        container.addView(tvStatus)
        container.addView(btnStop)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 220
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val openIntent = Intent(this@FloatingHudService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        runCatching { startActivity(openIntent) }
                    }
                    true
                }
                else -> false
            }
        }

        hudView = container
        runCatching { windowManager?.addView(container, params) }

        collectJob = scope.launch {
            SmsSenderForegroundService.progress.collect { p ->
                if (!p.isRunning && p.processedCount > 0) {
                    stopSelf()
                } else {
                    val pct = if (p.totalCount > 0) (p.processedCount * 100) / p.totalCount else 0
                    statusTextView?.text = "SMS ${p.processedCount}/${p.totalCount} ($pct%)"
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        collectJob?.cancel()
        scope.cancel()
        hudView?.let { v -> runCatching { windowManager?.removeView(v) } }
        hudView = null
    }
}
