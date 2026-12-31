
package com.kegiatan.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

object Alarm {

    fun jadwalkan(
        ctx: Context,
        id: Int,
        waktu: Long,
        judul: String,
        isi: String
    ) {
        if (waktu <= System.currentTimeMillis()) return

        val intent = Intent(ctx, AlarmReceiver::class.java).apply {
            putExtra("id", id)
            putExtra("judul", judul)
            putExtra("isi", isi)
        }

        val pending = PendingIntent.getBroadcast(
            ctx,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val am = ctx.getSystemService(Context.ALARM_SERVICE)
            as AlarmManager

        try {
            if (Build.VERSION.SDK_INT >= 31 &&
                !am.canScheduleExactAlarms()
            ) {
                am.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    waktu,
                    pending
                )
            } else {
                am.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    waktu,
                    pending
                )
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                waktu,
                pending
            )
        }
    }

    fun batalkan(ctx: Context, id: Int) {
        val intent = Intent(ctx, AlarmReceiver::class.java)

        val pending = PendingIntent.getBroadcast(
            ctx,
            id,
            intent,
            PendingIntent.FLAG_NO_CREATE or
                PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        val am = ctx.getSystemService(Context.ALARM_SERVICE)
            as AlarmManager

        am.cancel(pending)
        pending.cancel()
    }
}

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {

        val id = intent.getIntExtra("id", 1)
        val judul = intent.getStringExtra("judul")
            ?: "Catatan Kegiatan"
        val isi = intent.getStringExtra("isi") ?: ""

        val popupIntent = Intent(
            ctx,
            PopupOverlayService::class.java
        ).apply {
            putExtra("id", id)
            putExtra("judul", judul)
            putExtra("isi", isi)
        }

        try {
            if (Build.VERSION.SDK_INT >= 26) {
                ctx.startForegroundService(popupIntent)
            } else {
                ctx.startService(popupIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
