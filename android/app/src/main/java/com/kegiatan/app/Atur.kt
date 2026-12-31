package com.kegiatan.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.webkit.JavascriptInterface
import org.json.JSONArray

class Atur(private val ctx: Context) {

    @JavascriptInterface
    fun sinkron(json: String) {
        simpanDanJadwalkan(ctx, json)
    }

    companion object {
        fun simpanDanJadwalkan(ctx: Context, json: String) {
            val prefs = ctx.getSharedPreferences("alarm", Context.MODE_PRIVATE)

            val lama = prefs.getString("ids", "") ?: ""
            lama.split(",").forEach {
                it.toIntOrNull()?.let { id -> Alarm.batalkan(ctx, id) }
            }

            prefs.edit().putString("data", json).apply()

            val ids = mutableListOf<Int>()
            try {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optInt("id")
                    val waktu = o.optLong("waktu")
                    if (id == 0 || waktu <= System.currentTimeMillis()) continue
                    Alarm.jadwalkan(
                        ctx, id, waktu,
                        o.optString("judul", "Catatan Kegiatan"),
                        o.optString("isi", "")
                    )
                    ids.add(id)
                }
            } catch (e: Exception) {
            }

            prefs.edit().putString("ids", ids.joinToString(",")).apply()
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = ctx.getSharedPreferences("alarm", Context.MODE_PRIVATE)
        val json = prefs.getString("data", null) ?: return
        Atur.simpanDanJadwalkan(ctx, json)
    }
}
