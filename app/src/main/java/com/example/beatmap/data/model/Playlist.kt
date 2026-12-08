package com.example.beatmap.data.model

data class Playlist(
    val id: String = "",
    val name: String = "",
    val createdAt: Long = 0L,
    val artists: List<String> = emptyList()
)
