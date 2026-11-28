package com.ejemplo.streaming

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.GridView
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.ejemplo.streaming.data.ServerStore
import com.ejemplo.streaming.data.UserStore
import com.ejemplo.streaming.model.Anime
import com.ejemplo.streaming.net.AnimeRepository
import com.ejemplo.streaming.ui.AnimeAdapter
import com.ejemplo.streaming.ui.ThemeManager
import java.util.concurrent.Executors

class ActividadPrincipal : Activity() {

    private lateinit var store: ServerStore
    private lateinit var userStore: UserStore
    private lateinit var adapter: AnimeAdapter
    private lateinit var grid: GridView
    private lateinit var progreso: ProgressBar
    private lateinit var estadoVacio: LinearLayout
    private lateinit var txtEstado: TextView
    private lateinit var btnReintentar: Button
    private lateinit var txtServidorActivo: TextView
    private lateinit var inputBusqueda: EditText
    private lateinit var tabTendencias: Button
    private lateinit var tabRecientes: Button
    private lateinit var tabMiLista: Button
    private lateinit var tabHistorial: Button

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var modoActual = "tendencias"
    private var ultimaBusqueda = ""

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        setContentView(R.layout.actividad_principal)
        store = ServerStore(this)
        userStore = UserStore(this)
        ThemeManager.apply(this, findViewById(android.R.id.content), userStore)

        grid = findViewById(R.id.gridAnime)
        progreso = findViewById(R.id.progreso)
        estadoVacio = findViewById(R.id.estadoVacio)
        txtEstado = findViewById(R.id.txtEstado)
        btnReintentar = findViewById(R.id.btnReintentar)
        txtServidorActivo = findViewById(R.id.txtServidorActivo)
        inputBusqueda = findViewById(R.id.inputBusqueda)
        tabTendencias = findViewById(R.id.tabTendencias)
        tabRecientes = findViewById(R.id.tabRecientes)
        tabMiLista = findViewById(R.id.tabMiLista)
        tabHistorial = findViewById(R.id.tabHistorial)

        adapter = AnimeAdapter(this, mutableListOf())
        grid.adapter = adapter

        grid.setOnItemClickListener { _, _, position, _ ->
            val anime = adapter.getItem(position)
            val i = Intent(this, ActividadDetalle::class.java)
            i.putExtra("anime_id", anime.id)
            i.putExtra("anime_title", anime.title)
            i.putExtra("anime_image", anime.image)
            startActivity(i)
        }

        findViewById<Button>(R.id.btnBuscar).setOnClickListener { buscar() }
        inputBusqueda.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { buscar(); true } else false
        }

        findViewById<ImageButton>(R.id.btnServidores).setOnClickListener {
            startActivity(Intent(this, ActividadServidores::class.java))
        }
        findViewById<ImageButton>(R.id.btnAjustes).setOnClickListener {
            startActivity(Intent(this, ActividadAjustes::class.java))
        }

        tabTendencias.setOnClickListener { cambiarModo("tendencias") }
        tabRecientes.setOnClickListener { cambiarModo("recientes") }
        tabMiLista.setOnClickListener { cambiarModo("lista") }
        tabHistorial.setOnClickListener { cambiarModo("historial") }
        btnReintentar.setOnClickListener { recargar() }
        configurarChips()

        cargar()
    }

    override fun onResume() {
        super.onResume()
        userStore = UserStore(this)
        ThemeManager.apply(this, findViewById(android.R.id.content), userStore)
        aplicarLayoutHome()
        actualizarBadgeTema()
        actualizarTabs()
        val activo = store.activeServer()
        txtServidorActivo.text = getString(R.string.servidor_activo) + ": " + activo.name
        if (modoActual == "lista" || modoActual == "historial") cargar()
    }

    private fun configurarChips() {
        val chips = listOf(
            R.id.chipAccion to "action",
            R.id.chipRomance to "romance",
            R.id.chipIsekai to "isekai",
            R.id.chipComedia to "comedy",
            R.id.chipFantasia to "fantasy",
            R.id.chipTerror to "horror"
        )
        chips.forEach { (id, q) ->
            findViewById<Button>(id).setOnClickListener {
                inputBusqueda.setText(q)
                buscar()
            }
        }
    }

    private fun aplicarLayoutHome() {
        grid.numColumns = if (userStore.getHomeLayout() == "list") 1 else 2
    }

    private fun actualizarBadgeTema() {
        val badge = findViewById<TextView>(R.id.txtBadgeTema)
        val theme = userStore.getTheme()
        val label = when (theme) {
            "oscuro" -> getString(R.string.tema_oscuro)
            "claro" -> getString(R.string.tema_claro)
            "personalizado" -> getString(R.string.tema_personalizado)
            "sakura" -> getString(R.string.tema_sakura)
            "neon" -> getString(R.string.tema_neon)
            else -> ""
        }
        if (label.isNotBlank() && theme != "crunchy") {
            badge.text = label
            badge.visibility = View.VISIBLE
            badge.setTextColor(ThemeManager.accentColor(userStore))
        } else {
            badge.visibility = View.GONE
        }
        findViewById<TextView>(R.id.txtHeroTip).text = getString(R.string.hero_tip)
    }

    private fun buscar() {
        val q = inputBusqueda.text.toString().trim()
        if (q.isBlank()) return
        ultimaBusqueda = q
        modoActual = "busqueda"
        actualizarTabs()
        cargar()
    }

    private fun cambiarModo(modo: String) {
        modoActual = modo
        actualizarTabs()
        cargar()
    }

    private fun actualizarTabs() {
        val accent = ThemeManager.accentColor(userStore)
        val tabs = listOf(
            "tendencias" to tabTendencias,
            "recientes" to tabRecientes,
            "lista" to tabMiLista,
            "historial" to tabHistorial
        )
        tabs.forEach { (modo, btn) ->
            val active = modoActual == modo
            btn.setBackgroundResource(if (active) R.drawable.fondo_boton else R.drawable.fondo_boton_secundario)
            btn.setTextColor(if (active) resources.getColor(R.color.blanco, theme) else resources.getColor(R.color.texto, theme))
            if (active) ThemeManager.tintButton(btn, accent)
        }
    }

    private fun recargar() { cargar() }

    private fun cargar() {
        if (modoActual == "lista") {
            mostrarResultados(userStore.getFavorites(), getString(R.string.mi_lista))
            return
        }
        if (modoActual == "historial") {
            mostrarResultados(userStore.getHistory(), getString(R.string.historial))
            return
        }

        mostrarCargando(true)
        val server = store.activeServer()
        val modo = modoActual
        val query = ultimaBusqueda
        executor.execute {
            try {
                val repo = AnimeRepository(server)
                val items: List<Anime> = when (modo) {
                    "busqueda" -> repo.search(query)
                    "recientes" -> repo.recent()
                    else -> repo.topAiring()
                }
                main.post { mostrarResultados(items, getString(R.string.sin_resultados)) }
            } catch (e: Exception) {
                main.post {
                    mostrarCargando(false)
                    val msg = (e.message ?: getString(R.string.error_carga)).take(160)
                    mostrarEstado(msg, true)
                }
            }
        }
    }

    private fun mostrarResultados(items: List<Anime>, emptyMsg: String) {
        mostrarCargando(false)
        if (items.isEmpty()) {
            mostrarEstado(emptyMsg, modoActual != "lista" && modoActual != "historial")
        } else {
            estadoVacio.visibility = View.GONE
            grid.visibility = View.VISIBLE
            adapter.setData(items)
        }
    }

    private fun mostrarCargando(loading: Boolean) {
        progreso.visibility = if (loading) View.VISIBLE else View.GONE
        if (loading) {
            estadoVacio.visibility = View.GONE
            grid.visibility = View.INVISIBLE
        }
    }

    private fun mostrarEstado(msg: String, reintentar: Boolean) {
        grid.visibility = View.INVISIBLE
        estadoVacio.visibility = View.VISIBLE
        txtEstado.text = msg
        btnReintentar.visibility = if (reintentar) View.VISIBLE else View.GONE
    }
}
