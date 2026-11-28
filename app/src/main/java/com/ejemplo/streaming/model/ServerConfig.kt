package com.ejemplo.streaming.model

data class ServerConfig(
    val id: String,
    val name: String,
    val baseUrl: String,
    val provider: String,
    val isDefault: Boolean = false
)
