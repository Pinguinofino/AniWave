package com.ejemplo.streaming.model

import java.io.Serializable

data class StreamSource(
    val url: String,
    val quality: String = "default",
    val isM3U8: Boolean = false,
    val referer: String = ""
) : Serializable
