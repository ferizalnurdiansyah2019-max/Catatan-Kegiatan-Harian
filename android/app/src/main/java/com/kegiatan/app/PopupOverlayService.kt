
package com.kegiatan.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

class PopupOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var webView: WebView? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val notificationId = 9876
    private val channelId = "popup_service"
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        buatChannel()
        startForeground(notificationId, buatNotifikasi())

        if (!Settings.canDrawOverlays(this)) {
            stopForeground(true)
            stopSelf()
            return START_NOT_STICKY
        }

        val id = intent?.getIntExtra("id", 1) ?: 1
        val judul = intent?.getStringExtra("judul") ?: "Catatan Kegiatan"
        val isi = intent?.getStringExtra("isi") ?: ""

        nyalakanLayar()
        tampilkanHtml(id, judul, isi)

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

    private fun tampilkanHtml(
        id: Int,
        judul: String,
        isi: String
    ) {
        hapusWebView()

        windowManager = getSystemService(
            WINDOW_SERVICE
        ) as WindowManager

        val web = WebView(this)
        webView = web

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.databaseEnabled = true
        web.settings.textZoom = 100

        web.addJavascriptInterface(
            object {
                @JavascriptInterface
                fun tutupPopupOverlay() {
                    mainHandler.post {
                        stopForeground(true)
                        stopSelf()
                    }
                }
            },
            "AndroidOverlay"
        )

        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                val script = buatSkripPopup(id, judul, isi)
                view.evaluateJavascript(script, null)
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= 26) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START

        try {
            windowManager?.addView(web, params)
            web.loadUrl("file:///android_asset/index.html")
        } catch (e: Exception) {
            e.printStackTrace()
            stopForeground(true)
            stopSelf()
        }
    }

    private fun buatSkripPopup(
        id: Int,
        judul: String,
        isi: String
    ): String {

        val judulJS = JSONObject.quote(judul)
        val isiJS = JSONObject.quote(isi)

        return """
        (function(){
          try {
            function idDari(s) {
              var h=0;
              for(var i=0;i<s.length;i++){
                h=(h*31+s.charCodeAt(i))|0;
              }
              return Math.abs(h)%2000000000+1;
            }

            function selisih(k) {
              var a=new Date(k+'T00:00:00');
              var b=new Date();
              b.setHours(0,0,0,0);
              return Math.round((a-b)/86400000);
            }

            var alarmId=$id;
            var ditemukan=null;
            var offset=0;

            for(var i=0;i<localStorage.length;i++){
              var key=localStorage.key(i);

              if(!key || key.indexOf('jadwal_')!==0) continue;

              var tanggal=key.substring(7);
              var data=JSON.parse(localStorage.getItem(key)||'[]');

              data.forEach(function(x){
                if(idDari(tanggal+x.jam+x.nama)===alarmId){
                  ditemukan=x;
                  offset=selisih(tanggal);
                }
              });
            }

            if(!ditemukan){
              var md=JSON.parse(
                localStorage.getItem('agenda_mendatang')||'[]'
              );

              md.forEach(function(j){
                if(idDari(j.tanggal+j.jam+j.nama)===alarmId){
                  offset=selisih(j.tanggal);

                  if(typeof masukkanMendatang==='function'){
                    masukkanMendatang(offset);
                  }

                  var data=getData(offset);

                  data.forEach(function(x){
                    if(x.mendatangId==j.id){
                      ditemukan=x;
                    }
                  });
                }
              });
            }

            hariAktif=offset;

            if(ditemukan){
              tampilkanPopup(ditemukan);
            } else {
              tampilkanPopup({
                id:0,
                jam:'',
                nama:$judulJS,
                ket:$isiJS,
                durasi:0
              });
            }

            var tutupAsli=tutupPopup;

            tutupPopup=function(){
              tutupAsli();
              if(window.AndroidOverlay){
                AndroidOverlay.tutupPopupOverlay();
              }
            };

          } catch(e) {
            console.log('Popup Android:',e);
          }
        })();
        """.trimIndent()
    }

    private fun hapusWebView() {
        try {
            webView?.let {
                windowManager?.removeView(it)
                it.stopLoading()
                it.destroy()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        webView = null
    }

    override fun onDestroy() {
        hapusWebView()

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
