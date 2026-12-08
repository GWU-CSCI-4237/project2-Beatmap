package com.example.beatmap.data.model

data class PlaylistSong(
    val id: String = "",
    val title: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val albumTitle: String = "",
    val position: Int = 0,
    val length: Int = 0,
    val albumId: String = ""
)