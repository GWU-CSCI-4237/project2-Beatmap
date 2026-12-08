package com.example.beatmap.data.model

data class MusicBrainzReleaseGroup(
    val id: String,
    val title: String,
    val firstReleaseDate: String,
    val primaryType: String,
    val artworkUrl: String = "https://coverartarchive.org/release-group/$id/front-250"
)