package com.ejemplo.streaming.data

import android.content.Context
import com.ejemplo.streaming.model.Anime
import org.json.JSONArray
import org.json.JSONObject

class UserStore(context: Context) {
    private val prefs = context.getSharedPreferences("user_data", Context.MODE_PRIVATE)

    fun getTheme(): String = prefs.getString("theme", "crunchy") ?: "crunchy"
    fun setTheme(theme: String) = prefs.edit().putString("theme", theme).apply()

    fun getCustomBg(): String = prefs.getString("custom_bg", "") ?: ""
    fun setCustomBg(url: String) = prefs.edit().putString("custom_bg", url.trim()).apply()

    fun getAccent(): String = prefs.getString("accent", "#F47521") ?: "#F47521"
    fun setAccent(color: String) = prefs.edit().putString("accent", color).apply()

    fun getHomeLayout(): String = prefs.getString("home_layout", "grid") ?: "grid"
    fun setHomeLayout(layout: String) = prefs.edit().putString("home_layout", layout).apply()

    fun getFavorites(): MutableList<Anime> = readAnimeList("favorites")
    fun isFavorite(id: String): Boolean = getFavorites().any { it.id == id }
    fun toggleFavorite(anime: Anime): Boolean {
        val list = getFavorites()
        val existing = list.indexOfFirst { it.id == anime.id }
        val added = if (existing >= 0) { list.removeAt(existing); false } else { list.add(0, anime.copy(episodes = emptyList(), description = "")); true }
        saveAnimeList("favorites", list)
        return added
    }

    fun getHistory(): MutableList<Anime> = readAnimeList("history")
    fun addToHistory(anime: Anime) {
        val list = getHistory().filterNot { it.id == anime.id }.toMutableList()
        list.add(0, anime.copy(episodes = emptyList(), description = ""))
        while (list.size > 30) list.removeAt(list.size - 1)
        saveAnimeList("history", list)
    }

    fun clearHistory() { saveAnimeList("history", emptyList()) }

    fun getDownloads(): MutableList<DownloadEntry> = readDownloads()
    fun addDownload(entry: DownloadEntry) {
        val list = getDownloads().filterNot { it.episodeId == entry.episodeId }.toMutableList()
        list.add(0, entry)
        while (list.size > 50) list.removeAt(list.size - 1)
        saveDownloads(list)
    }
    fun removeDownload(episodeId: String) {
        saveDownloads(getDownloads().filterNot { it.episodeId == episodeId })
    }
    fun clearDownloads() { saveDownloads(emptyList()) }

    private fun readAnimeList(key: String): MutableList<Anime> {
        val raw = prefs.getString(key, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<Anime>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                Anime(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    image = o.optString("image"),
                    type = o.optString("type"),
                    releaseDate = o.optString("releaseDate")
                )
            )
        }
        return out
    }

    private fun saveAnimeList(key: String, list: List<Anime>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("image", it.image)
                put("type", it.type)
                put("releaseDate", it.releaseDate)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun readDownloads(): MutableList<DownloadEntry> {
        val raw = prefs.getString("downloads", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<DownloadEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(DownloadEntry(
                episodeId = o.optString("episodeId"),
                animeTitle = o.optString("animeTitle"),
                episodeNumber = o.optInt("episodeNumber", 0),
                url = o.optString("url"),
                time = o.optLong("time", 0L)
            ))
        }
        return out
    }

    private fun saveDownloads(list: List<DownloadEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("episodeId", it.episodeId)
                put("animeTitle", it.animeTitle)
                put("episodeNumber", it.episodeNumber)
                put("url", it.url)
                put("time", it.time)
            })
        }
        prefs.edit().putString("downloads", arr.toString()).apply()
    }

    data class DownloadEntry(
        val episodeId: String,
        val animeTitle: String,
        val episodeNumber: Int,
        val url: String,
        val time: Long
    )
}
