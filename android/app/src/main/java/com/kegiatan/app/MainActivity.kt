
package com.kegiatan.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private val handler = Handler(Looper.getMainLooper())

    private val skripSinkron = """
        (function(){
          try{
            var hasil=[];

            function pad(n){
              return n<10?'0'+n:n;
            }

            function kunci(d){
              return d.getFullYear()+'-'+
                pad(d.getMonth()+1)+'-'+
                pad(d.getDate());
            }

            function idDari(s){
              var h=0;
              for(var i=0;i<s.length;i++){
                h=(h*31+s.charCodeAt(i))|0;
              }
              return Math.abs(h)%2000000000+1;
            }

            for(var o=0;o<=1;o++){
              var d=new Date();
              d.setDate(d.getDate()+o);

              var k=kunci(d);
              var data=JSON.parse(
                localStorage.getItem('jadwal_'+k)||'[]'
              );

              data.forEach(function(x){
                if(x.status==='selesai'||x.status==='batal')return;

                var w=new Date(k+'T'+x.jam+':00').getTime();

                hasil.push({
                  id:idDari(k+x.jam+x.nama),
                  waktu:w,
                  judul:'WAKTUNYA TIBA - '+x.jam+' - '+x.nama,
                  isi:(x.ket||'')+' • '+x.durasi+' menit'
                });
              });
            }

            var md=JSON.parse(
              localStorage.getItem('agenda_mendatang')||'[]'
            );

            md.forEach(function(j){
              var w=new Date(
                j.tanggal+'T'+j.jam+':00'
              ).getTime();

              hasil.push({
                id:idDari(j.tanggal+j.jam+j.nama),
                waktu:w,
                judul:'WAKTUNYA TIBA - '+j.jam+' - '+j.nama,
                isi:(j.tempat||'Janjian')+' • '+j.durasi+' menit'
              });
            });

            if(window.Android){
              Android.sinkron(JSON.stringify(hasil));
            }

          }catch(e){}
        })();
    """.trimIndent()

    private val tugasSinkron = object : Runnable {
        override fun run() {
            if (::webView.isInitialized) {
                webView.evaluateJavascript(
                    skripSinkron,
                    null
                )
            }

            handler.postDelayed(this, 20000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        val s = webView.settings

        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.textZoom = 100
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.builtInZoomControls = false
        s.displayZoomControls = false
        s.setSupportZoom(false)
        s.mediaPlaybackRequiresUserGesture = false

        // Menghubungkan HTML dengan Android
        webView.addJavascriptInterface(
            Atur(this),
            "Android"
        )

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                handler.removeCallbacks(tugasSinkron)
                handler.post(tugasSinkron)
            }
        }

        webView.webChromeClient = WebChromeClient()

        // Meminta izin notifikasi Android 13 ke atas
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.POST_NOTIFICATIONS
                ),
                1
            )
        }

        // Memuat halaman HTML
        if (savedInstanceState == null) {
            webView.loadUrl(
                "file:///android_asset/index.html"
            )
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    override fun onResume() {
        super.onResume()

        // Memeriksa kembali jadwal setelah kembali ke aplikasi
        if (::webView.isInitialized) {
            handler.removeCallbacks(tugasSinkron)
            handler.postDelayed(tugasSinkron, 1000)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        if (::webView.isInitialized) {
            webView.saveState(outState)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tugasSinkron)
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
