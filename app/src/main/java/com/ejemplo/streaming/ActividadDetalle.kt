package com.ejemplo.streaming

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.ejemplo.streaming.data.ServerStore
import com.ejemplo.streaming.data.UserStore
import com.ejemplo.streaming.model.Anime
import com.ejemplo.streaming.model.Episode
import com.ejemplo.streaming.net.AnimeRepository
import com.ejemplo.streaming.net.ImageLoader
import com.ejemplo.streaming.ui.ThemeManager
import java.util.concurrent.Executors

class ActividadDetalle : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var store: ServerStore
    private lateinit var userStore: UserStore
    private var animeId: String = ""
    private var animeTitle: String = ""
    private var animeImage: String = ""
    private var animeActual: Anime? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.actividad_detalle)
        store = ServerStore(this)
        userStore = UserStore(this)
        ThemeManager.apply(this, findViewById(android.R.id.content), userStore)

        animeId = intent.getStringExtra("anime_id") ?: ""
        animeTitle = intent.getStringExtra("anime_title") ?: ""
        animeImage = intent.getStringExtra("anime_image") ?: ""

        findViewById<ImageButton>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<TextView>(R.id.txtTituloDetalle).text = animeTitle
        ImageLoader.load(findViewById(R.id.imgPortada), animeImage, R.drawable.icono)
        ImageLoader.load(findViewById(R.id.imgFondoDetalle), animeImage, R.drawable.fondo_pantalla)

        findViewById<Button>(R.id.btnFavorito).setOnClickListener { toggleFavorito() }
        findViewById<Button>(R.id.btnDescargarTemporada).setOnClickListener { descargarTemporada() }
        findViewById<Button>(R.id.btnCompartirAnime).setOnClickListener { compartirAnime() }

        if (animeId.isBlank()) {
            Toast.makeText(this, R.string.error_carga, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        cargar()
    }

    override fun onResume() {
        super.onResume()
        userStore = UserStore(this)
        ThemeManager.apply(this, findViewById(android.R.id.content), userStore)
        actualizarBotonFavorito()
    }

    private fun cargar() {
        val progreso = findViewById<ProgressBar>(R.id.progresoDetalle)
        progreso.visibility = View.VISIBLE
        val server = store.activeServer()
        val id = animeId
        executor.execute {
            try {
                val info = AnimeRepository(server).info(id)
                main.post {
                    progreso.visibility = View.GONE
                    mostrar(info)
                }
            } catch (e: Exception) {
                main.post {
                    progreso.visibility = View.GONE
                    Toast.makeText(this, e.message ?: getString(R.string.error_carga), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun mostrar(anime: Anime) {
        animeActual = anime
        userStore.addToHistory(anime)
        findViewById<TextView>(R.id.txtTituloDetalle).text = anime.title.ifBlank { animeTitle }
        val metaParts = mutableListOf<String>()
        if (anime.status.isNotBlank()) metaParts.add(anime.status)
        if (anime.releaseDate.isNotBlank()) metaParts.add(anime.releaseDate)
        findViewById<TextView>(R.id.txtMetaDetalle).text = metaParts.joinToString(" • ")
        findViewById<TextView>(R.id.txtGeneros).text = anime.genres.joinToString(", ")
        findViewById<TextView>(R.id.txtGeneros).visibility = if (anime.genres.isEmpty()) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.txtDescripcion).text = anime.description.ifBlank { getString(R.string.sin_resultados) }
        if (anime.image.isNotBlank()) {
            ImageLoader.load(findViewById(R.id.imgPortada), anime.image, R.drawable.icono)
            ImageLoader.load(findViewById(R.id.imgFondoDetalle), anime.image, R.drawable.fondo_pantalla)
        }
        actualizarBotonFavorito()

        val contenedor = findViewById<LinearLayout>(R.id.listaEpisodios)
        contenedor.removeAllViews()
        val vacio = findViewById<TextView>(R.id.txtSinEpisodios)
        if (anime.episodes.isEmpty()) {
            vacio.visibility = View.VISIBLE
            return
        }
        vacio.visibility = View.GONE
        val inflater = LayoutInflater.from(this)
        anime.episodes.forEach { ep ->
            val item = inflater.inflate(R.layout.item_episodio, contenedor, false)
            item.findViewById<TextView>(R.id.txtNumEpisodio).text = getString(R.string.episodio_num, ep.number)
            val t = ep.title.trim()
            item.findViewById<TextView>(R.id.txtTituloEpisodio).text =
                if (t.isNotBlank() && !t.equals("Episode ${ep.number}", true)) t else getString(R.string.ver_episodio, ep.number)
            item.setOnClickListener { abrirEpisodio(anime, ep) }
            item.findViewById<ImageButton>(R.id.btnDescargarEpisodio).setOnClickListener {
                descargarEpisodio(ep)
            }
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            params.bottomMargin = dp(8)
            contenedor.addView(item, params)
        }
    }

    private fun abrirEpisodio(anime: Anime, ep: Episode) {
        val i = Intent(this, ActividadReproductor::class.java)
        i.putExtra("episode_id", ep.id)
        i.putExtra("episode_num", ep.number)
        i.putExtra("anime_title", anime.title.ifBlank { animeTitle })
        startActivity(i)
    }

    private fun toggleFavorito() {
        val anime = animeActual ?: Anime(animeId, animeTitle, animeImage)
        val added = userStore.toggleFavorite(anime)
        Toast.makeText(this, if (added) R.string.agregado_lista else R.string.quitado_lista, Toast.LENGTH_SHORT).show()
        actualizarBotonFavorito()
    }

    private fun actualizarBotonFavorito() {
        val btn = findViewById<Button>(R.id.btnFavorito)
        val fav = userStore.isFavorite(animeId)
        btn.text = if (fav) "✓ ${getString(R.string.mi_lista)}" else "+ ${getString(R.string.mi_lista)}"
    }

    private fun descargarTemporada() {
        val anime = animeActual
        val eps = anime?.episodes.orEmpty()
        if (eps.isEmpty()) {
            Toast.makeText(this, R.string.sin_episodios, Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, getString(R.string.descargando) + " (${eps.size})", Toast.LENGTH_SHORT).show()
        eps.forEach { descargarEpisodio(it, silencioso = true) }
    }

    private fun descargarEpisodio(ep: Episode, silencioso: Boolean = false) {
        if (!silencioso) Toast.makeText(this, R.string.descargando, Toast.LENGTH_SHORT).show()
        val server = store.activeServer()
        val episodeId = ep.id
        val epNum = ep.number
        executor.execute {
            try {
                val sources = AnimeRepository(server).sources(episodeId)
                val source = sources.firstOrNull { it.url.contains(".mp4", true) || it.url.contains(".m3u8", true) }
                    ?: sources.firstOrNull()
                if (source == null) {
                    main.post { if (!silencioso) Toast.makeText(this, R.string.no_stream, Toast.LENGTH_SHORT).show() }
                    return@execute
                }
                main.post { encolarDescarga(source.url, source.referer, animeTitle.ifBlank { "anime" }, epNum, silencioso) }
            } catch (e: Exception) {
                main.post { if (!silencioso) Toast.makeText(this, e.message ?: getString(R.string.descarga_error), Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun encolarDescarga(url: String, referer: String, anime: String, epNum: Int, silencioso: Boolean) {
        try {
            if (url.startsWith("content://")) {
                Toast.makeText(this, R.string.descarga_error, Toast.LENGTH_SHORT).show()
                return
            }
            val request = DownloadManager.Request(Uri.parse(url))
            val safeAnime = anime.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(40).trim().ifBlank { "anime" }
            val filename = "${safeAnime}_ep_${epNum}.mp4"
            request.setTitle("$anime - Ep $epNum")
            request.setDescription(getString(R.string.descargando))
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "AniWave/$filename")
            request.addRequestHeader("User-Agent", "Mozilla/5.0 AniWave/1.0")
            if (referer.isNotBlank()) request.addRequestHeader("Referer", referer)
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            userStore.addDownload(UserStore.DownloadEntry("$animeId-$epNum", anime, epNum, url, System.currentTimeMillis()))
            if (!silencioso) Toast.makeText(this, R.string.descarga_iniciada, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            if (!silencioso) Toast.makeText(this, getString(R.string.descarga_error) + ": " + (e.message ?: ""), Toast.LENGTH_LONG).show()
        }
    }

    private fun compartirAnime() {
        val anime = animeActual ?: Anime(animeId, animeTitle, animeImage)
        val text = buildString {
            append(anime.title.ifBlank { animeTitle })
            if (anime.url.isNotBlank()) append("\n").append(anime.url)
            if (anime.description.isNotBlank()) append("\n\n").append(anime.description.take(180))
        }
        val i = Intent(Intent.ACTION_SEND)
        i.type = "text/plain"
        i.putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(i, getString(R.string.compartir_anime)))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
