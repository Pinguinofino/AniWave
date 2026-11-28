package com.ejemplo.streaming.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import com.ejemplo.streaming.R
import com.ejemplo.streaming.data.UserStore
import com.ejemplo.streaming.net.ImageLoader

object ThemeManager {
    data class ThemePalette(
        val bg: Int,
        val surface: Int,
        val accent: Int,
        val text: Int,
        val textSecondary: Int
    )

    fun palette(theme: String, accentOverride: String? = null): ThemePalette {
        val base = when (theme) {
            "oscuro" -> ThemePalette(Color.parseColor("#0E0F12"), Color.parseColor("#1A1D24"), Color.parseColor("#4FC3F7"), Color.WHITE, Color.parseColor("#AAB2BD"))
            "claro" -> ThemePalette(Color.parseColor("#F5F5F5"), Color.parseColor("#FFFFFF"), Color.parseColor("#F47521"), Color.parseColor("#1A1A1A"), Color.parseColor("#666666"))
            "personalizado" -> ThemePalette(Color.parseColor("#100B18"), Color.parseColor("#241A33"), Color.parseColor("#FF7BD5"), Color.WHITE, Color.parseColor("#D3C4E3"))
            "sakura" -> ThemePalette(Color.parseColor("#1A1015"), Color.parseColor("#2D1B24"), Color.parseColor("#FF7EB3"), Color.WHITE, Color.parseColor("#E0B0C8"))
            "neon" -> ThemePalette(Color.parseColor("#050510"), Color.parseColor("#12122A"), Color.parseColor("#00E5FF"), Color.WHITE, Color.parseColor("#8AA0B8"))
            else -> ThemePalette(Color.parseColor("#000000"), Color.parseColor("#23252B"), Color.parseColor("#F47521"), Color.WHITE, Color.parseColor("#B0B3B8"))
        }
        val accent = try { Color.parseColor(accentOverride ?: return base) } catch (_: Exception) { return base }
        return base.copy(accent = accent)
    }

    fun apply(activity: Activity, root: View, userStore: UserStore) {
        val theme = userStore.getTheme()
        val p = palette(theme, userStore.getAccent())
        root.setBackgroundColor(p.bg)

        val bgImage = (root.findViewById<View?>(R.id.imgFondoApp) as? ImageView)
            ?: (root.findViewById<View?>(R.id.imgFondoDetalle) as? ImageView)
            ?: (root.findViewById<View?>(R.id.imgFondoAjustes) as? ImageView)
        if (bgImage != null) {
            val custom = userStore.getCustomBg()
            if (custom.isNotBlank() && (theme == "personalizado" || theme == "sakura" || theme == "neon")) {
                ImageLoader.load(bgImage, custom, R.drawable.fondo_pantalla)
                bgImage.alpha = 0.35f
            } else {
                bgImage.setImageResource(R.drawable.fondo_pantalla)
                bgImage.alpha = if (theme == "claro") 0.12f else 1f
            }
        }

        (root.findViewById<View?>(R.id.txtTitulo) as? TextView)?.setTextColor(p.accent)
        (root.findViewById<View?>(R.id.txtHeroTitulo) as? TextView)?.setTextColor(if (theme == "claro") p.text else Color.WHITE)
        (root.findViewById<View?>(R.id.txtHeroSub) as? TextView)?.setTextColor(if (theme == "claro") p.textSecondary else Color.parseColor("#D0D3D8"))

        // tint accent buttons
        listOf(R.id.btnBuscar, R.id.btnAplicarInterfaz, R.id.btnDescargarTemporada, R.id.btnAgregarServidor).forEach { id ->
            (root.findViewById<View?>(id) as? Button)?.let { tintButton(it, p.accent) }
        }
        listOf(R.id.btnAjustes, R.id.btnServidores).forEach { id ->
            (root.findViewById<View?>(id) as? ImageButton)?.setColorFilter(if (theme == "claro") p.text else Color.WHITE)
        }
    }

    fun tintButton(btn: Button, color: Int) {
        try {
            val bg = btn.background?.mutate()
            if (bg is GradientDrawable) {
                bg.setColor(color)
                btn.background = bg
            } else {
                val d = GradientDrawable()
                d.cornerRadius = 10f * btn.resources.displayMetrics.density
                d.setColor(color)
                btn.background = d
            }
        } catch (_: Exception) {}
    }

    fun accentColor(userStore: UserStore): Int = palette(userStore.getTheme(), userStore.getAccent()).accent
}
