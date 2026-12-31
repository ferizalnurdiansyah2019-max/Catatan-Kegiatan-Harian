
package com.kegiatan.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

object Alarm {

    fun jadwalkan(ctx: Context, id: Int, waktu: Long, judul: String, isi: String) {
        if (waktu <= System.currentTimeMillis()) return

        val intent = Intent(ctx, AlarmReceiver::class.java).apply {
            putExtra("id", id)
            putExtra("judul", judul)
            putExtra("isi", isi)
        }

        val pending = PendingIntent.getBroadcast(
            ctx, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, pending)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, pending)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, pending)
        }
    }

    fun batalkan(ctx: Context, id: Int) {
        val intent = Intent(ctx, AlarmReceiver::class.java)

        val pending = PendingIntent.getBroadcast(
            ctx, id, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending)
        pending.cancel()
    }
}

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {

        val id = intent.getIntExtra("id", 1)
        val judul = intent.getStringExtra("judul") ?: "Catatan Kegiatan"
        val isi = intent.getStringExtra("isi") ?: ""

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "pengingat",
                "Catatan Kegiatan",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pengingat agenda dan sholat"
                enableVibration(true)
            }

            nm.createNotificationChannel(channel)
        }

        // Intent untuk membuka popup di tengah layar
        val popupIntent = Intent(ctx, AlarmPopupActivity::class.java).apply {
            putExtra("id", id)
            putExtra("judul", judul)
            putExtra("isi", isi)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val popupPending = PendingIntent.getActivity(
            ctx,
            id,
            popupIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notif = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(ctx, "pengingat")
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(ctx)
        }.apply {

            setSmallIcon(R.mipmap.ic_launcher)
            setContentTitle(judul)
            setContentText(isi)
            setStyle(Notification.BigTextStyle().bigText(isi))

            setContentIntent(popupPending)

            // INI PERINTAH UTAMA POPUP LAYAR
            setFullScreenIntent(popupPending, true)

            setAutoCancel(false)
            setOngoing(true)
            setCategory(Notification.CATEGORY_ALARM)
            setVisibility(Notification.VISIBILITY_PUBLIC)

            if (Build.VERSION.SDK_INT < 26) {
                @Suppress("DEPRECATION")
                setPriority(Notification.PRIORITY_MAX)
                setDefaults(Notification.DEFAULT_ALL)
            }
        }.build()

        nm.notify(id, notif)
    }
}
