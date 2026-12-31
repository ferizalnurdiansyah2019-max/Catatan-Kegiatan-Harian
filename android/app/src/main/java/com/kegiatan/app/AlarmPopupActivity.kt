
package com.kegiatan.app

import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

class AlarmPopupActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        val id = intent.getIntExtra("id", 1)
        val judul = intent.getStringExtra("judul") ?: "Catatan Kegiatan"
        val isi = intent.getStringExtra("isi") ?: ""

        val dialog = AlertDialog.Builder(this)
            .setTitle(judul)
            .setMessage(isi)
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ ->
                tutupPopup(id)
            }
            .create()

        dialog.setOnDismissListener {
            tutupPopup(id)
        }

        dialog.show()
        dialog.window?.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
    }

    private fun tutupPopup(id: Int) {
        val nm = getSystemService(NOTIFICATION_SERVICE)
                as NotificationManager

        nm.cancel(id)
        finish()
    }
}
