package com.ejemplo.streaming.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import com.ejemplo.streaming.R
import com.ejemplo.streaming.model.Episode

class EpisodeAdapter(private val ctx: Context, private val items: MutableList<Episode>) : BaseAdapter() {
    override fun getCount(): Int = items.size
    override fun getItem(position: Int): Episode = items[position]
    override fun getItemId(position: Int): Long = position.toLong()

    fun setData(newItems: List<Episode>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = convertView ?: LayoutInflater.from(ctx).inflate(R.layout.item_episodio, parent, false)
        val num = v.findViewById<TextView>(R.id.txtNumEpisodio)
        val title = v.findViewById<TextView>(R.id.txtTituloEpisodio)
        val ep = getItem(position)
        num.text = ctx.getString(R.string.episodio_num, ep.number)
        val t = ep.title.trim()
        title.text = if (t.isNotBlank() && !t.equals("Episode ${ep.number}", true)) t else "Toca para reproducir"
        return v
    }
}
