package com.ejemplo.streaming.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.ejemplo.streaming.R
import com.ejemplo.streaming.model.Anime
import com.ejemplo.streaming.net.ImageLoader

class AnimeAdapter(private val ctx: Context, private val items: MutableList<Anime>) : BaseAdapter() {
    override fun getCount(): Int = items.size
    override fun getItem(position: Int): Anime = items[position]
    override fun getItemId(position: Int): Long = position.toLong()

    fun setData(newItems: List<Anime>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = convertView ?: LayoutInflater.from(ctx).inflate(R.layout.item_anime, parent, false)
        val img = v.findViewById<ImageView>(R.id.imgAnime)
        val title = v.findViewById<TextView>(R.id.txtTituloAnime)
        val meta = v.findViewById<TextView>(R.id.txtMetaAnime)
        val item = getItem(position)
        title.text = item.title
        val metaParts = mutableListOf<String>()
        if (item.type.isNotBlank()) metaParts.add(item.type)
        if (item.releaseDate.isNotBlank()) metaParts.add(item.releaseDate)
        if (item.episodes.isNotEmpty() && item.episodes.first().number > 0) metaParts.add("Ep ${item.episodes.first().number}")
        meta.text = metaParts.joinToString(" • ")
        meta.visibility = if (meta.text.isNullOrBlank()) View.GONE else View.VISIBLE
        ImageLoader.load(img, item.image, R.drawable.icono)
        return v
    }
}
