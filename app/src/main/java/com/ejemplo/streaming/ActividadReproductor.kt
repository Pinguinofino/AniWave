package com.ejemplo.streaming

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.ejemplo.streaming.data.ServerStore
import com.ejemplo.streaming.model.StreamSource
import com.ejemplo.streaming.net.AnimeRepository
import java.util.concurrent.Executors

class ActividadReproductor : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var store: ServerStore
    private lateinit var webView: WebView
    private lateinit var progreso: ProgressBar
    private lateinit var txtError: TextView
    private var currentSource: StreamSource? = null
    private var sources: List<StreamSource> = emptyList()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.actividad_reproductor)
        store = ServerStore(this)

        webView = findViewById(R.id.webReproductor)
        progreso = findViewById(R.id.progresoReproductor)
        txtError = findViewById(R.id.txtErrorReproductor)

        val episodeId = intent.getStringExtra("episode_id") ?: ""
        val episodeNum = intent.getIntExtra("episode_num", 0)
        val animeTitle = intent.getStringExtra("anime_title") ?: getString(R.string.nombre_app)
        findViewById<TextView>(R.id.txtTituloReproductor).text =
            if (episodeNum > 0) "$animeTitle - Ep $episodeNum" else animeTitle

        findViewById<ImageButton>(R.id.btnCerrarReproductor).setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.btnAbrirExterno).setOnClickListener { abrirExterno() }

        configurarWebView()

        if (episodeId.isBlank()) {
            mostrarError(getString(R.string.no_stream))
            return
        }
        cargarFuentes(episodeId)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configurarWebView() {
        val s = webView.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        s.userAgentString = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView?, url: String?) {
                progreso.visibility = View.GONE
            }
        }
    }

    private fun cargarFuentes(episodeId: String) {
        progreso.visibility = View.VISIBLE
        txtError.visibility = View.GONE
        val server = store.activeServer()
        executor.execute {
            try {
                val result = AnimeRepository(server).sources(episodeId)
                main.post {
                    if (result.isEmpty()) {
                        mostrarError(getString(R.string.no_stream))
                    } else {
                        sources = result
                        if (result.size == 1) {
                            reproducir(result[0])
                        } else {
                            elegirCalidad(result)
                        }
                    }
                }
            } catch (e: Exception) {
                main.post { mostrarError(e.message ?: getString(R.string.error_carga)) }
            }
        }
    }

    private fun elegirCalidad(list: List<StreamSource>) {
        val labels = list.map { it.quality.ifBlank { "default" } }.toTypedArray()
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle(R.string.seleccionar_calidad)
        builder.setItems(labels) { _, which -> reproducir(list[which]) }
        builder.setOnCancelListener { if (currentSource == null) finish() }
        builder.show()
    }

    private fun reproducir(source: StreamSource) {
        currentSource = source
        progreso.visibility = View.VISIBLE
        txtError.visibility = View.GONE
        val url = source.url
        val isM3u8 = source.isM3U8 || url.contains(".m3u8", true)
        val isDirectVideo = url.contains(".mp4", true) || url.contains(".webm", true)

        if (isM3u8) {
            val html = m3u8Html(url, source.referer)
            webView.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
        } else if (isDirectVideo) {
            val html = videoHtml(url)
            webView.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
        } else {
            // Embed / iframe url - load directly in WebView
            val headers = mutableMapOf<String, String>()
            if (source.referer.isNotBlank()) headers["Referer"] = source.referer
            webView.loadUrl(url, headers)
        }
    }

    private fun m3u8Html(url: String, referer: String): String {
        val safeUrl = url.replace("'", "%27").replace("\\", "\\\\")
        return """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;background:#000;height:100%;overflow:hidden}video{width:100%;height:100%;background:#000}</style>
<script src="https://cdn.jsdelivr.net/npm/hls.js@1.5.17/dist/hls.min.js"></script>
</head><body>
<video id="v" controls autoplay playsinline></video>
<script>
const src='$safeUrl';
const v=document.getElementById('v');
if(v.canPlayType('application/vnd.apple.mpegurl')){v.src=src;v.play().catch(()=>{});} 
else if(Hls.isSupported()){const h=new Hls({xhrSetup:function(xhr){}});h.loadSource(src);h.attachMedia(v);h.on(Hls.Events.MANIFEST_PARSED,function(){v.play().catch(()=>{});});}
else{document.body.innerHTML='<p style="color:#fff;font-family:sans-serif;padding:20px">HLS no soportado en este WebView. Usa abrir en navegador.</p>';}
</script></body></html>
""".trimIndent()
    }

    private fun videoHtml(url: String): String {
        val safeUrl = url.replace("'", "%27").replace("\\", "\\\\")
        return """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;background:#000;height:100%;overflow:hidden}video{width:100%;height:100%;background:#000}</style>
</head><body><video id="v" controls autoplay playsinline src='$safeUrl'></video>
<script>document.getElementById('v').play().catch(()=>{});</script></body></html>
""".trimIndent()
    }

    private fun abrirExterno() {
        val src = currentSource
        if (src == null) {
            Toast.makeText(this, R.string.no_stream, Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
        } catch (_: Exception) {
            Toast.makeText(this, R.string.error_carga, Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarError(msg: String) {
        progreso.visibility = View.GONE
        txtError.visibility = View.VISIBLE
        txtError.text = msg
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onDestroy() {
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
