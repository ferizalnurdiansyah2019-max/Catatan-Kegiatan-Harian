
package com.kegiatan.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.JavascriptInterface
import org.json.JSONArray

class Atur(private val ctx: Context) {

    // Sinkronisasi jadwal dari HTML
    @JavascriptInterface
    fun sinkron(json: String) {
        simpanDanJadwalkan(ctx, json)
    }

    // Memeriksa apakah izin Overlay sudah diberikan
    @JavascriptInterface
    fun statusIzinOverlay(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(ctx)
        } else {
            true
        }
    }

    // Membuka pengaturan izin tampil di atas aplikasi lain
    @JavascriptInterface
    fun bukaPengaturanOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !Settings.canDrawOverlays(ctx)
        ) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${ctx.packageName}")
                )

                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(intent)

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    companion object {

        fun simpanDanJadwalkan(
            ctx: Context,
            json: String
        ) {
            val prefs = ctx.getSharedPreferences(
                "alarm",
                Context.MODE_PRIVATE
            )

            // Batalkan alarm yang sebelumnya tersimpan
            val lama = prefs.getString("ids", "") ?: ""

            lama.split(",").forEach { teks ->
                teks.toIntOrNull()?.let { id ->
                    Alarm.batalkan(ctx, id)
                }
            }

            // Simpan data jadwal terbaru
            prefs.edit()
                .putString("data", json)
                .apply()

            val ids = mutableListOf<Int>()

            try {
                val arr = JSONArray(json)

                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)

                    val id = o.optInt("id")
                    val waktu = o.optLong("waktu")

                    if (id == 0 ||
                        waktu <= System.currentTimeMillis()
                    ) {
                        continue
                    }

                    val judul = o.optString(
                        "judul",
                        "Catatan Kegiatan"
                    )

                    val isi = o.optString("isi", "")

                    Alarm.jadwalkan(
                        ctx,
                        id,
                        waktu,
                        judul,
                        isi
                    )

                    ids.add(id)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Simpan daftar ID alarm
            prefs.edit()
                .putString("ids", ids.joinToString(","))
                .apply()
        }
    }
}

// Memulihkan alarm setelah HP dinyalakan ulang
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(
        ctx: Context,
        intent: Intent
    ) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        val prefs = ctx.getSharedPreferences(
            "alarm",
            Context.MODE_PRIVATE
        )

        val json = prefs.getString("data", null) ?: return

        Atur.simpanDanJadwalkan(ctx, json)
    }
}
