package com.ejemplo.streaming.data

import android.content.Context
import com.ejemplo.streaming.model.ServerConfig
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ServerStore(context: Context) {
    private val prefs = context.getSharedPreferences("servidores", Context.MODE_PRIVATE)

    fun defaults(): List<ServerConfig> = listOf(
        ServerConfig(
            id = "default-consumet-gogoanime",
            name = "Consumet Gogoanime",
            baseUrl = "https://api.consumet.org/anime/gogoanime",
            provider = "gogoanime",
            isDefault = true
        ),
        ServerConfig(
            id = "default-consumet-animepahe",
            name = "Consumet AnimePahe",
            baseUrl = "https://api.consumet.org/anime/animepahe",
            provider = "animepahe",
            isDefault = true
        ),
        ServerConfig(
            id = "default-consumet-hianime",
            name = "Consumet Hianime (Zoro)",
            baseUrl = "https://api.consumet.org/anime/hianime",
            provider = "hianime",
            isDefault = true
        )
    )

    fun customServers(): MutableList<ServerConfig> {
        val raw = prefs.getString("custom", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<ServerConfig>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                ServerConfig(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name"),
                    baseUrl = o.optString("baseUrl"),
                    provider = o.optString("provider", "gogoanime"),
                    isDefault = false
                )
            )
        }
        return out
    }

    fun allServers(): List<ServerConfig> = defaults() + customServers()

    fun saveCustom(list: List<ServerConfig>) {
        val arr = JSONArray()
        list.filter { !it.isDefault }.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("baseUrl", it.baseUrl)
                put("provider", it.provider)
            })
        }
        prefs.edit().putString("custom", arr.toString()).apply()
    }

    fun addCustom(name: String, baseUrl: String, provider: String): ServerConfig {
        val cleanUrl = baseUrl.trim().removeSuffix("/")
        val server = ServerConfig(UUID.randomUUID().toString(), name.trim(), cleanUrl, provider, false)
        val list = customServers()
        list.add(server)
        saveCustom(list)
        return server
    }

    fun removeCustom(id: String) {
        val list = customServers().filterNot { it.id == id }
        saveCustom(list)
        if (activeServerId() == id) setActiveServerId(defaults().first().id)
    }

    fun activeServerId(): String = prefs.getString("active", defaults().first().id) ?: defaults().first().id

    fun setActiveServerId(id: String) {
        prefs.edit().putString("active", id).apply()
    }

    fun activeServer(): ServerConfig = allServers().find { it.id == activeServerId() } ?: defaults().first()
}
