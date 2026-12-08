package com.example.beatmap.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.beatmap.data.api.MusicBrainzManager
import com.example.beatmap.data.firebase.FirebaseManager
import com.example.beatmap.data.model.PlaylistSong
import androidx.compose.ui.res.stringResource
import com.example.beatmap.R

private val PlaylistBackground = Color(0xFF17151B)
private val PlaylistCard = Color(0xFF302B3A)
private val PlaylistOrange = Color(0xFFE89A50)
private val PlaylistPurple = Color(0xFFB99AE8)
private val PlaylistWhite = Color(0xFFF7F3EF)
private val PlaylistGray = Color(0xFFAAA5B5)

@Composable
fun PlaylistDetailsScreen(
    playlistId: String,
    playlistName: String,
    firebaseManager: FirebaseManager,
    onBackClick: () -> Unit
) {
    var songs by remember {
        mutableStateOf<List<PlaylistSong>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val musicBrainzManager = remember {
        MusicBrainzManager()
    }

    val playlistLoadError = stringResource(R.string.playlist_load_error)
    val playlistRemoveError = stringResource(R.string.playlist_remove_error)

    fun loadSongs() {
        isLoading = true
        errorMessage = null

        firebaseManager.getPlaylistSongs(playlistId)
            .addOnSuccessListener { snapshot ->

                songs = snapshot.children.mapNotNull { child ->
                    child.getValue(PlaylistSong::class.java)
                }.sortedBy { it.position }

                isLoading = false
            }
            .addOnFailureListener {
                errorMessage = playlistLoadError
                isLoading = false
            }
    }

    LaunchedEffect(playlistId) {
        loadSongs()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlaylistBackground)
            .padding(horizontal = 20.dp)
    ) {

        // BACK BUTTON
        TextButton(
            onClick = onBackClick,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = stringResource(R.string.playlist_back_library),
                color = PlaylistOrange,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // PLAYLIST HEADER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF49334F),
                            Color(0xFF302B3A),
                            Color(0xFF24202D)
                        )
                    )
                )
                .padding(22.dp)
        ) {
            Column {

                Text(
                    text = stringResource(R.string.playlist_collection),
                    color = PlaylistOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = playlistName,
                    color = PlaylistWhite,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 36.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (songs.size == 1) {
                        stringResource(R.string.playlist_song_saved, songs.size)
                    } else {
                        stringResource(R.string.playlist_songs_saved, songs.size)
                    },
                    color = PlaylistGray,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(PlaylistOrange)
                    )

                    Text(
                        text = stringResource(R.string.playlist_tagline),
                        color = PlaylistWhite.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // SONG SECTION HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.playlist_tracklist),
                color = PlaylistWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )

            Text(
                text = stringResource(R.string.playlist_tracks_count, songs.size),
                color = PlaylistPurple,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // LOADING / ERROR / EMPTY / SONG LIST
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = PlaylistOrange
                    )
                }
            }

            errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = PlaylistOrange
                    )

                    TextButton(onClick = { loadSongs() }) {
                        Text(
                            text = stringResource(R.string.playlist_try_again),
                            color = PlaylistPurple
                        )
                    }
                }
            }

            songs.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "♫",
                        color = PlaylistPurple,
                        fontSize = 54.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.playlist_empty_title),
                        color = PlaylistWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.playlist_empty_subtitle),
                        color = PlaylistGray,
                        fontSize = 13.sp
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        items = songs,
                        key = { it.id }
                    ) { song ->

                        PlaylistSongCard(
                            song = song,
                            musicBrainzManager = musicBrainzManager,
                            onRemove = {
                                firebaseManager.removeSongFromPlaylist(
                                    playlistId,
                                    song.id
                                )
                                    .addOnSuccessListener {
                                        songs = songs.filter {
                                            it.id != song.id
                                        }
                                    }
                                    .addOnFailureListener {
                                        errorMessage =
                                            playlistRemoveError
                                    }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistSongCard(
    song: PlaylistSong,
    musicBrainzManager: MusicBrainzManager,
    onRemove: () -> Unit
) {
    var artworkUrl by remember(song.albumId) {
        mutableStateOf<String?>(null)
    }

    var artworkLoaded by remember(song.albumId) {
        mutableStateOf(false)
    }

    // LOAD THE ALBUM COVER USING THE SONG'S ALBUM ID
    LaunchedEffect(song.albumId) {

        Log.d(
            "BeatmapArtwork",
            "Loading artwork for ${song.title}, album ID: ${song.albumId}"
        )

        artworkUrl = if (song.albumId.isNotBlank()) {
            musicBrainzManager.getAlbumArtworkUrl(song.albumId)
        } else {
            null
        }

        Log.d(
            "BeatmapArtwork",
            "Finished loading artwork: $artworkUrl"
        )

        artworkLoaded = true
    }

    val duration = if (song.length > 0) {
        "${song.length / 60000}:" +
                ((song.length % 60000) / 1000)
                    .toString()
                    .padStart(2, '0')
    } else {
        ""
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = PlaylistCard,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // ALBUM COVER
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF60466F),
                                Color(0xFF302B3A)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = stringResource(R.string.playlist_album_cover),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = "♫",
                        color = PlaylistPurple,
                        fontSize = 30.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // SONG INFORMATION
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = song.title,
                    color = PlaylistWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = song.artistName,
                    color = PlaylistPurple,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = song.albumTitle,
                    color = PlaylistGray,
                    fontSize = 11.sp,
                    maxLines = 1
                )

                if (duration.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = duration,
                        color = PlaylistGray.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                }
            }

            // REMOVE CONTROL
            TextButton(
                onClick = onRemove,
                contentPadding = PaddingValues(
                    horizontal = 6.dp,
                    vertical = 4.dp
                )
            ) {
                Text(
                    text = stringResource(R.string.playlist_remove_song),
                    color = PlaylistOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
