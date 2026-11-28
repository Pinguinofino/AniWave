package com.ejemplo.streaming.net

import com.ejemplo.streaming.model.Anime
import com.ejemplo.streaming.model.Episode
import com.ejemplo.streaming.model.ServerConfig
import com.ejemplo.streaming.model.StreamSource
import org.json.JSONArray
import org.json.JSONObject

class AnimeRepository(private val server: ServerConfig) {

    fun search(query: String, page: Int = 1): List<Anime> {
        val url = "${server.baseUrl}/${HttpClient.encode(query)}?page=$page"
        val body = HttpClient.get(url)
        return parseAnimeList(body)
    }

    fun topAiring(page: Int = 1): List<Anime> {
        val candidates = listOf(
            "${server.baseUrl}/top-airing?page=$page",
            "${server.baseUrl}/trending?page=$page",
            "${server.baseUrl}/popular?page=$page"
        )
        for (u in candidates) {
            try { return parseAnimeList(HttpClient.get(u)) } catch (_: Exception) {}
        }
        return emptyList()
    }

    fun recent(page: Int = 1): List<Anime> {
        val candidates = listOf(
            "${server.baseUrl}/recent-episodes?page=$page",
            "${server.baseUrl}/recent?page=$page"
        )
        for (u in candidates) {
            try { return parseAnimeList(HttpClient.get(u)) } catch (_: Exception) {}
        }
        return emptyList()
    }

    fun info(id: String): Anime {
        val encoded = HttpClient.encode(id)
        val candidates = listOf(
            "${server.baseUrl}/info?id=$encoded",
            "${server.baseUrl}/info/$encoded",
            "${server.baseUrl}/info/${id.replace("/", "%2F")}"
        )
        var last: Exception? = null
        for (u in candidates) {
            try {
                val body = HttpClient.get(u)
                return parseAnimeInfo(body, id)
            } catch (e: Exception) { last = e }
        }
        throw last ?: RuntimeException("No se pudo cargar info")
    }

    fun sources(episodeId: String): List<StreamSource> {
        val encoded = HttpClient.encode(episodeId)
        val candidates = listOf(
            "${server.baseUrl}/watch/$encoded",
            "${server.baseUrl}/watch?episodeId=$encoded",
            "${server.baseUrl}/watch/${episodeId.replace("/", "%2F")}",
            "${server.baseUrl}/episode/$encoded"
        )
        var last: Exception? = null
        for (u in candidates) {
            try {
                val body = HttpClient.get(u)
                val parsed = parseSources(body)
                if (parsed.isNotEmpty()) return parsed
            } catch (e: Exception) { last = e }
        }
        if (last != null) throw last
        return emptyList()
    }

    private fun parseAnimeList(body: String): List<Anime> {
        val arr = extractArray(body) ?: return emptyList()
        val out = mutableListOf<Anime>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val anime = parseAnimeItem(o)
            if (anime.id.isNotBlank()) out.add(anime)
        }
        return out
    }

    private fun extractArray(body: String): JSONArray? {
        val trimmed = body.trim()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        val obj = JSONObject(trimmed)
        val keys = listOf("results", "data", "animes", "items")
        for (k in keys) {
            val v = obj.opt(k)
            if (v is JSONArray) return v
            if (v is JSONObject) {
                for (k2 in keys) {
                    val v2 = v.opt(k2)
                    if (v2 is JSONArray) return v2
                }
            }
        }
        return null
    }

    private fun parseAnimeItem(o: JSONObject): Anime {
        val id = o.optString("id", o.optString("animeId", o.optString("slug", "")))
        val title = parseTitle(o)
        val image = firstNonBlank(o, "image", "poster", "img", "cover", "thumbnail")
        val url = o.optString("url", "")
        val type = o.optString("type", "")
        val release = o.optString("releaseDate", o.optString("released", o.optString("year", "")))
        val status = o.optString("status", "")
        val epNum = o.optInt("episodeNumber", o.optInt("episode", -1))
        val epId = o.optString("episodeId", "")
        val episodes = if (epId.isNotBlank() && epNum > 0) listOf(Episode(epId, epNum)) else emptyList()
        return Anime(id = id, title = title, image = image, url = url, type = type, releaseDate = release, status = status, episodes = episodes)
    }

    private fun parseAnimeInfo(body: String, fallbackId: String): Anime {
        val obj = JSONObject(body.trim())
        val data = obj.optJSONObject("data") ?: obj.optJSONObject("anime") ?: obj
        val id = data.optString("id", fallbackId)
        val title = parseTitle(data)
        val image = firstNonBlank(data, "image", "poster", "img", "cover")
        val description = firstNonBlank(data, "description", "synopsis", "overview", "about")
            .replace(Regex("<[^>]+>"), "").trim()
        val status = data.optString("status", "")
        val release = data.optString("releaseDate", data.optString("released", data.optString("year", data.optString("startDate", ""))))
        val genres = mutableListOf<String>()
        val gArr = data.optJSONArray("genres")
        if (gArr != null) {
            for (i in 0 until gArr.length()) {
                val g = gArr.opt(i)
                when (g) {
                    is String -> genres.add(g)
                    is JSONObject -> genres.add(g.optString("name", g.optString("title", "")))
                }
            }
        }
        val episodes = parseEpisodes(data)
        return Anime(
            id = id, title = title, image = image, description = description, status = status,
            releaseDate = release, genres = genres.filter { it.isNotBlank() }, episodes = episodes,
            url = data.optString("url", "")
        )
    }

    private fun parseEpisodes(data: JSONObject): List<Episode> {
        val arr = data.optJSONArray("episodes") ?: return emptyList()
        val out = mutableListOf<Episode>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", o.optString("episodeId", ""))
            if (id.isBlank()) continue
            val num = when {
                o.has("number") -> o.optInt("number", i + 1)
                o.has("episode") -> o.optInt("episode", i + 1)
                o.has("episodeNumber") -> o.optInt("episodeNumber", i + 1)
                else -> i + 1
            }
            val title = o.optString("title", "")
            val url = o.optString("url", "")
            out.add(Episode(id = id, number = if (num <= 0) i + 1 else num, title = title, url = url))
        }
        return out.sortedBy { it.number }
    }

    private fun parseSources(body: String): List<StreamSource> {
        val obj = JSONObject(body.trim())
        val headers = obj.optJSONObject("headers")
        val referer = headers?.optString("Referer", headers.optString("referer", "")) ?: ""
        val arr = obj.optJSONArray("sources") ?: obj.optJSONArray("data") ?: return emptyList()
        val out = mutableListOf<StreamSource>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val url = firstNonBlank(o, "url", "file", "link")
            if (url.isBlank()) continue
            val quality = o.optString("quality", "default")
            val isM3u8 = o.optBoolean("isM3U8", o.optBoolean("isM3u8", url.contains(".m3u8")))
            out.add(StreamSource(url = url, quality = quality, isM3U8 = isM3u8, referer = referer))
        }
        // some providers return "sources" as url strings
        if (out.isEmpty()) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.startsWith("http")) out.add(StreamSource(url = s, isM3U8 = s.contains(".m3u8"), referer = referer))
            }
        }
        return out
    }

    private fun parseTitle(o: JSONObject): String {
        val t = o.opt("title")
        return when (t) {
            is String -> t
            is JSONObject -> firstNonBlank(t, "english", "romaji", "userPreferred", "native", "romaji")
                .ifBlank { t.optString("english", t.optString("romaji", "")) }
            else -> firstNonBlank(o, "name", "animeTitle", "title")
        }
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = obj.optString(k, "")
            if (v.isNotBlank() && v != "null") return v
        }
        return ""
    }
}
