package com.ejemplo.streaming.net

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object ImageLoader {
    private val cache = ConcurrentHashMap<String, Bitmap>()
    private val executor = Executors.newFixedThreadPool(3)
    private val main = Handler(Looper.getMainLooper())

    fun load(view: ImageView, url: String?, placeholderRes: Int) {
        view.setImageResource(placeholderRes)
        if (url.isNullOrBlank()) return
        val tag = url
        view.tag = tag
        cache[tag]?.let {
            view.setImageBitmap(it)
            return
        }
        executor.execute {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 AniWave/1.0")
                conn.inputStream.use { input ->
                    val bmp = BitmapFactory.decodeStream(input) ?: return@execute
                    cache[tag] = bmp
                    main.post {
                        if (view.tag == tag) view.setImageBitmap(bmp)
                    }
                }
                conn.disconnect()
            } catch (_: Exception) {}
        }
    }
}
