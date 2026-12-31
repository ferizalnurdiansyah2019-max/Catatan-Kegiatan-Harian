
package com.kegiatan.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

object Alarm {

    fun jadwalkan(
        ctx: Context,
        id: Int,
        waktu: Long,
        judul: String,
        isi: String
    ) {
        if (waktu <= System.currentTimeMillis()) {
            return
        }

        val alarmIntent = Intent(
            ctx,
            AlarmReceiver::class.java
        ).apply {
            putExtra("id", id)
            putExtra("judul", judul)
            putExtra("isi", isi)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            ctx,
            id,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = ctx.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        try {
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms()
            ) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    waktu,
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    waktu,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e("Alarm", "Gagal menjadwalkan alarm", e)

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                waktu,
                pendingIntent
            )
        }
    }

    fun batalkan(
        ctx: Context,
        id: Int
    ) {
        val alarmIntent = Intent(
            ctx,
            AlarmReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            ctx,
            id,
            alarmIntent,
            PendingIntent.FLAG_NO_CREATE or
                PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        val alarmManager = ctx.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(
        ctx: Context,
        intent: Intent
    ) {
        val id = intent.getIntExtra("id", 1)

        val judul = intent.getStringExtra("judul")
            ?: "Catatan Kegiatan"

        val isi = intent.getStringExtra("isi") ?: ""

        val popupIntent = Intent(
            ctx,
            PopupOverlayService::class.java
        )

        popupIntent.putExtra("id", id)
        popupIntent.putExtra("judul", judul)
        popupIntent.putExtra("isi", isi)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(popupIntent)
            } else {
                ctx.startService(popupIntent)
            }
        } catch (e: Exception) {
            Log.e(
                "AlarmReceiver",
                "Gagal menjalankan PopupOverlayService",
                e
            )
        }
    }
}
