package com.ejemplo.streaming.model

import java.io.Serializable

data class Episode(
    val id: String,
    val number: Int,
    val title: String = "",
    val url: String = ""
) : Serializable
