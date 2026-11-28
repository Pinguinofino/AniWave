package com.ejemplo.streaming

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import com.ejemplo.streaming.data.UserStore
import com.ejemplo.streaming.ui.ThemeManager

class ActividadAjustes : Activity() {

    private lateinit var userStore: UserStore
    private var accentSeleccionado: String = "#F47521"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.actividad_ajustes)
        userStore = UserStore(this)
        accentSeleccionado = userStore.getAccent()
        ThemeManager.apply(this, findViewById(android.R.id.content), userStore)

        findViewById<ImageButton>(R.id.btnVolverAjustes).setOnClickListener { finish() }

        val grupo = findViewById<RadioGroup>(R.id.grupoTemas)
        val grupoLayout = findViewById<RadioGroup>(R.id.grupoLayout)
        val inputBg = findViewById<EditText>(R.id.inputFondoPersonalizado)
        inputBg.setText(userStore.getCustomBg())
        when (userStore.getTheme()) {
            "oscuro" -> grupo.check(R.id.radioOscuro)
            "claro" -> grupo.check(R.id.radioClaro)
            "sakura" -> grupo.check(R.id.radioSakura)
            "neon" -> grupo.check(R.id.radioNeon)
            "personalizado" -> grupo.check(R.id.radioPersonalizado)
            else -> grupo.check(R.id.radioCrunchy)
        }
        when (userStore.getHomeLayout()) {
            "list" -> grupoLayout.check(R.id.layoutLista)
            else -> grupoLayout.check(R.id.layoutGrid)
        }

        configurarAcentos()
        actualizarInfoDescargas()

        findViewById<Button>(R.id.btnAplicarInterfaz).setOnClickListener {
            val theme = when (grupo.checkedRadioButtonId) {
                R.id.radioOscuro -> "oscuro"
                R.id.radioClaro -> "claro"
                R.id.radioSakura -> "sakura"
                R.id.radioNeon -> "neon"
                R.id.radioPersonalizado -> "personalizado"
                else -> "crunchy"
            }
            val layout = if (grupoLayout.checkedRadioButtonId == R.id.layoutLista) "list" else "grid"
            userStore.setTheme(theme)
            userStore.setHomeLayout(layout)
            userStore.setCustomBg(inputBg.text.toString())
            userStore.setAccent(accentSeleccionado)
            ThemeManager.apply(this, findViewById(android.R.id.content), userStore)
            Toast.makeText(this, R.string.interfaz_aplicada, Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnLimpiarHistorial).setOnClickListener {
            userStore.clearHistory()
            Toast.makeText(this, R.string.historial_limpiado, Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnLimpiarDescargas).setOnClickListener {
            userStore.clearDownloads()
            actualizarInfoDescargas()
            Toast.makeText(this, R.string.descargas_limpiadas, Toast.LENGTH_SHORT).show()
        }
    }

    private fun configurarAcentos() {
        val map = listOf(
            R.id.acentoNaranja to "#F47521",
            R.id.acentoRosa to "#FF7EB3",
            R.id.acentoAzul to "#4FC3F7",
            R.id.acentoVerde to "#66BB6A",
            R.id.acentoMorado to "#B388FF"
        )
        map.forEach { (id, colorHex) ->
            val btn = findViewById<Button>(id)
            try { btn.background.setTint(Color.parseColor(colorHex)) } catch (_: Exception) {}
            btn.setOnClickListener {
                accentSeleccionado = colorHex
                Toast.makeText(this, R.string.color_acento, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun actualizarInfoDescargas() {
        val count = userStore.getDownloads().size
        findViewById<TextView>(R.id.txtInfoDescargas).text = getString(R.string.descargas_registradas, count)
    }
}
