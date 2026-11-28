package com.ejemplo.streaming

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.ejemplo.streaming.data.ServerStore
import com.ejemplo.streaming.model.ServerConfig

class ActividadServidores : Activity() {

    private lateinit var store: ServerStore
    private lateinit var listaPred: LinearLayout
    private lateinit var listaCustom: LinearLayout
    private lateinit var txtSinCustom: TextView

    private val providers = arrayOf("gogoanime", "animepahe", "hianime", "zoro", "animekai", "animeunity", "custom")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.actividad_servidores)
        store = ServerStore(this)

        listaPred = findViewById(R.id.listaPredeterminados)
        listaCustom = findViewById(R.id.listaPersonalizados)
        txtSinCustom = findViewById(R.id.txtSinPersonalizados)

        findViewById<ImageButton>(R.id.btnVolverServidores).setOnClickListener { finish() }

        val spinner = findViewById<Spinner>(R.id.spinnerProvider)
        val spinnerAdapter = ArrayAdapter(this, R.layout.item_spinner, providers)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        spinner.adapter = spinnerAdapter

        findViewById<Button>(R.id.btnAgregarServidor).setOnClickListener {
            val nombre = findViewById<EditText>(R.id.inputNombreServidor).text.toString().trim()
            val url = findViewById<EditText>(R.id.inputUrlServidor).text.toString().trim()
            val provider = spinner.selectedItem.toString()
            if (nombre.isBlank()) {
                Toast.makeText(this, R.string.nombre_invalido, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
                Toast.makeText(this, R.string.url_invalida, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            store.addCustom(nombre, url, provider)
            findViewById<EditText>(R.id.inputNombreServidor).setText("")
            findViewById<EditText>(R.id.inputUrlServidor).setText("")
            Toast.makeText(this, R.string.servidor_guardado, Toast.LENGTH_SHORT).show()
            render()
        }

        render()
    }

    private fun render() {
        val active = store.activeServerId()
        val inflater = LayoutInflater.from(this)
        listaPred.removeAllViews()
        listaCustom.removeAllViews()

        store.defaults().forEach { srv ->
            listaPred.addView(crearFilaServidor(inflater, listaPred, srv, active, false))
        }

        val customs = store.customServers()
        txtSinCustom.visibility = if (customs.isEmpty()) View.VISIBLE else View.GONE
        customs.forEach { srv ->
            listaCustom.addView(crearFilaServidor(inflater, listaCustom, srv, active, true))
        }
    }

    private fun crearFilaServidor(inflater: LayoutInflater, parent: LinearLayout, srv: ServerConfig, activeId: String, canDelete: Boolean): View {
        val v = inflater.inflate(R.layout.item_servidor, parent, false)
        v.findViewById<TextView>(R.id.txtNombreServidor).text = srv.name
        v.findViewById<TextView>(R.id.txtUrlServidor).text = srv.baseUrl
        v.findViewById<TextView>(R.id.txtTipoServidor).text =
            if (srv.isDefault) getString(R.string.predeterminado) else getString(R.string.personalizado)
        val radio = v.findViewById<RadioButton>(R.id.radioActivo)
        radio.isChecked = srv.id == activeId

        val select = View.OnClickListener {
            store.setActiveServerId(srv.id)
            render()
        }
        v.setOnClickListener(select)
        radio.setOnClickListener(select)

        if (canDelete) {
            v.setOnLongClickListener {
                confirmarEliminar(srv)
                true
            }
        }
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.bottomMargin = dp(8)
        v.layoutParams = params
        return v
    }

    private fun confirmarEliminar(srv: ServerConfig) {
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle(srv.name)
        builder.setMessage(getString(R.string.eliminar) + "?")
        builder.setPositiveButton(R.string.eliminar) { _, _ ->
            store.removeCustom(srv.id)
            Toast.makeText(this, R.string.servidor_eliminado, Toast.LENGTH_SHORT).show()
            render()
        }
        builder.setNegativeButton(R.string.cancelar, null)
        builder.show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
