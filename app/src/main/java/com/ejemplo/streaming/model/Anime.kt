package com.ejemplo.streaming.model

import java.io.Serializable

data class Anime(
    val id: String,
    val title: String,
    val image: String = "",
    val url: String = "",
    val type: String = "",
    val releaseDate: String = "",
    val status: String = "",
    val genres: List<String> = emptyList(),
    val description: String = "",
    val episodes: List<Episode> = emptyList(),
    val otherName: String = ""
) : Serializable
