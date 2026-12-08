
package com.example.beatmap.data.model

data class MusicBrainzArtist(
    val id: String,
    val name: String,
    val country: String,
    val type: String,
    val score: Int,
    val tags: List<String> = emptyList()
)
