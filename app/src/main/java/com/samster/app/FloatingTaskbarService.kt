package com.samster.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout

class FloatingTaskbarService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingView: LinearLayout? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundServiceNotification()
        showFloatingBar()
    }

    private fun startForegroundServiceNotification() {
        val channelId = "samster_media_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Samster Background Media",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        val notification: Notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("Samster Active")
                .setContentText("Background media & floating taskbar running")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Samster Active")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        }
        startForeground(101, notification)
    }

    private fun showFloatingBar() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#CC121826"))
            setPadding(8, 16, 8, 16)
        }

        val btnOpen = Button(this).apply {
            text = "S"
            textSize = 12f
            setOnClickListener {
                val intent = Intent(this@FloatingTaskbarService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
            }
        }

        val btnClose = Button(this).apply {
            text = "X"
            textSize = 11f
            setOnClickListener { stopSelf() }
        }

        bar.addView(btnOpen)
        bar.addView(btnClose)

        val typeFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            typeFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            x = 0
            y = 0
        }

        floatingView = bar
        try {
            windowManager?.addView(floatingView, params)
        } catch (_: Exception) {
            // Ruhusa ya overlay ikikosekana, service itaendelea bila crash
        }
    }

    override fun onDestroy() {
        floatingView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
