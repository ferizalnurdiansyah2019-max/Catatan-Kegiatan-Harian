
package com.kegiatan.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class PopupOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var popupView: LinearLayout? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val notificationId = 9876
    private val channelId = "popup_service"

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        buatChannel()
        startForeground(notificationId, buatNotifikasi())

        val id = intent?.getIntExtra("id", 1) ?: 1
        val judul = intent?.getStringExtra("judul")
            ?: "Catatan Kegiatan"
        val isi = intent?.getStringExtra("isi") ?: ""

        if (!Settings.canDrawOverlays(this)) {
            stopForeground(true)
            stopSelf()
            return START_NOT_STICKY
        }

        nyalakanLayar()
        tampilkanPopup(id, judul, isi)

        return START_NOT_STICKY
    }

    private fun buatChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "Layanan Popup Pengingat",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager = getSystemService(
                NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    private fun buatNotifikasi(): Notification {

        val bukaApp = PendingIntent.getActivity(
            this,
            9876,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Catatan Kegiatan")
            .setContentText("Pengingat sedang berjalan")
            .setContentIntent(bukaApp)
            .setOngoing(true)
            .build()
    }

    private fun nyalakanLayar() {
        try {
            val pm = getSystemService(
                Context.POWER_SERVICE
            ) as PowerManager

            wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "$packageName:PopupWakeLock"
            )

            wakeLock?.acquire(30000L)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun dp(nilai: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            nilai.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun tampilkanPopup(
        id: Int,
        judul: String,
        isi: String
    ) {

        hapusPopup()

        windowManager = getSystemService(
            WINDOW_SERVICE
        ) as WindowManager

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(20))

            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(20).toFloat()
            }

            elevation = dp(12).toFloat()
        }

        val titleView = TextView(this).apply {
            text = judul
            setTextColor(Color.rgb(30, 40, 60))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val messageView = TextView(this).apply {
            text = isi
            setTextColor(Color.rgb(65, 65, 65))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setPadding(0, dp(16), 0, dp(22))
        }

        val button = Button(this).apply {
            text = "OK, MENGERTI"
            setTextColor(Color.WHITE)
            setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                    Color.rgb(30, 100, 190)
                )
            )

            setOnClickListener {
                tutupPopup()
            }
        }

        layout.addView(titleView)
        layout.addView(messageView)
        layout.addView(button)

        val params = WindowManager.LayoutParams(
            dp(320),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.55f
        }

        try {
            windowManager?.addView(layout, params)
            popupView = layout
        } catch (e: Exception) {
            e.printStackTrace()
            stopForeground(true)
            stopSelf()
        }
    }

    private fun hapusPopup() {
        try {
            popupView?.let {
                windowManager?.removeView(it)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        popupView = null
    }

    private fun tutupPopup() {
        stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        hapusPopup()

        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
