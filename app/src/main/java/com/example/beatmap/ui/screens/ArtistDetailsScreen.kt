package com.example.beatmap.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.beatmap.data.api.MusicBrainzManager
import com.example.beatmap.data.firebase.FirebaseManager
import com.example.beatmap.data.model.MusicBrainzArtist
import com.example.beatmap.data.model.MusicBrainzReleaseGroup
import com.example.beatmap.data.model.Playlist
import com.example.beatmap.data.model.PlaylistAlbum
import com.example.beatmap.data.model.PlaylistSong
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.example.beatmap.R

private val DetailsBackground = Color(0xFF17151B)
private val DetailsCard = Color(0xFF302B3A)
private val DetailsOrange = Color(0xFFE89A50)
private val DetailsPurple = Color(0xFFB99AE8)
private val DetailsWhite = Color(0xFFF7F3EF)
private val DetailsGray = Color(0xFFAAA5B5)

@Composable
fun ArtistDetailsScreen(
    artist: MusicBrainzArtist,
    firebaseManager: FirebaseManager,
    onBackClick: () -> Unit
) {
    var releases by remember {
        mutableStateOf<List<MusicBrainzReleaseGroup>>(emptyList())
    }

    var isLoadingReleases by remember { mutableStateOf(true) }
    var releaseError by remember { mutableStateOf(false) }
    var showSongPlaylistDialog by remember { mutableStateOf(false) }
    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var isLoadingPlaylists by remember { mutableStateOf(false) }
    var expandedAlbumId by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf<List<PlaylistSong>>(emptyList()) }
    var isLoadingTracks by remember { mutableStateOf(false) }
    var trackError by remember { mutableStateOf(false) }
    var selectedSong by remember { mutableStateOf<PlaylistSong?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val manager = remember { MusicBrainzManager() }

    val albumSavedMessage = stringResource(R.string.artist_album_saved)
    val albumSaveErrorMessage = stringResource(R.string.artist_album_save_error)
    val playlistLoadErrorMessage = stringResource(R.string.artist_load_playlists_error)
    val songAddErrorMessage = stringResource(R.string.artist_add_song_error)
    val songAddedMessage = stringResource(R.string.artist_song_added)

    LaunchedEffect(artist.id) {
        isLoadingReleases = true
        releaseError = false
        releases = emptyList()

        try {
            releases = manager.retrieveDiscography(artist.id)
        } catch (e: Exception) {
            Log.e("ArtistDetails", "Discography loading failed", e)
            releaseError = true
        } finally {
            isLoadingReleases = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailsBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        // Back navigation
        TextButton(
            onClick = onBackClick,
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) {
            Text(
                text = stringResource(R.string.artist_back_explore),
                color = DetailsOrange,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.artist_profile),
            color = DetailsOrange,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = artist.name,
            color = DetailsWhite,
            fontSize = 38.sp,
            lineHeight = 43.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Artist information
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = DetailsCard
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(19.dp)
            ) {
                Text(
                    text = stringResource(R.string.artist_about),
                    color = DetailsPurple,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                )

                DetailRow(stringResource(R.string.artist_country), artist.country)
                DetailRow(stringResource(R.string.artist_type), artist.type)
                DetailRow(stringResource(R.string.artist_musicbrainz_score), "${artist.score}%")

                HorizontalDivider(
                    color = DetailsGray.copy(alpha = 0.25f)
                )

                Text(
                    text = stringResource(R.string.artist_genres_tags),
                    color = DetailsWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )

                if (artist.tags.isEmpty()) {
                    Text(
                        text = stringResource(R.string.artist_no_tags),
                        color = DetailsGray,
                        fontSize = 14.sp
                    )
                } else {
                    artist.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = DetailsPurple.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = tag,
                                color = DetailsPurple,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(
                                    horizontal = 14.dp,
                                    vertical = 8.dp
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Discography heading
        Text(
            text = stringResource(R.string.artist_discography),
            color = DetailsWhite,
            fontSize = 29.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.artist_discography_subtitle),
            color = DetailsGray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        when {
            isLoadingReleases -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DetailsOrange)
                }
            }

            releaseError -> {
                Text(
                    text = stringResource(R.string.artist_discography_error),
                    color = DetailsGray
                )
            }

            releases.isEmpty() -> {
                Text(
                    text = stringResource(R.string.artist_no_albums),
                    color = DetailsGray
                )
            }

            else -> {
                releases.forEach { release ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = DetailsCard
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            // Album artwork
                            AsyncImage(
                                model = release.artworkUrl,
                                contentDescription = stringResource(R.string.artist_album_cover),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                                    .background(
                                        DetailsBackground,
                                        RoundedCornerShape(17.dp)
                                    )
                            )

                            Spacer(modifier = Modifier.height(17.dp))

                            Text(
                                text = release.title,
                                color = DetailsWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                lineHeight = 27.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = DetailsPurple.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = release.primaryType.ifBlank {
                                            stringResource(R.string.artist_release)
                                        },
                                        color = DetailsPurple,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 6.dp
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Text(
                                    text = release.firstReleaseDate.ifBlank {
                                        stringResource(R.string.artist_release_date_unknown)
                                    },
                                    color = DetailsGray,
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Save album
                            Button(
                                onClick = {
                                    val album = PlaylistAlbum(
                                        id = release.id,
                                        title = release.title,
                                        artistId = artist.id,
                                        artistName = artist.name,
                                        firstReleaseDate = release.firstReleaseDate,
                                        primaryType = release.primaryType
                                    )

                                    firebaseManager.saveAlbumToLibrary(album) { success ->
                                        Toast.makeText(
                                            context,
                                            if (success) {
                                                albumSavedMessage
                                            } else {
                                                albumSaveErrorMessage
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DetailsPurple
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.artist_save_album),
                                    color = DetailsBackground,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // View tracks
                            OutlinedButton(
                                onClick = {
                                    if (expandedAlbumId == release.id) {
                                        expandedAlbumId = null
                                        tracks = emptyList()
                                    } else {
                                        expandedAlbumId = release.id
                                        tracks = emptyList()
                                        trackError = false
                                        isLoadingTracks = true

                                        coroutineScope.launch {
                                            try {
                                                tracks = manager.retrieveTracks(
                                                    releaseGroupId = release.id,
                                                    artistId = artist.id,
                                                    artistName = artist.name,
                                                    albumTitle = release.title
                                                )
                                            } catch (e: Exception) {
                                                Log.e(
                                                    "ArtistDetails",
                                                    "Track loading failed",
                                                    e
                                                )
                                                trackError = true
                                            } finally {
                                                isLoadingTracks = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = DetailsOrange
                                )
                            ) {
                                Text(
                                    text = if (expandedAlbumId == release.id) {
                                        stringResource(R.string.artist_hide_tracks)
                                    } else {
                                        stringResource(R.string.artist_view_tracks)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            // Expanded tracklist
                            if (expandedAlbumId == release.id) {
                                Spacer(modifier = Modifier.height(18.dp))

                                HorizontalDivider(
                                    color = DetailsGray.copy(alpha = 0.25f)
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = stringResource(R.string.artist_tracklist),
                                    color = DetailsPurple,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.5.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                when {
                                    isLoadingTracks -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = DetailsOrange
                                            )
                                        }
                                    }

                                    trackError -> {
                                        Text(
                                            text = stringResource(R.string.artist_tracks_error),
                                            color = DetailsGray
                                        )
                                    }

                                    tracks.isEmpty() -> {
                                        Text(
                                            text = stringResource(R.string.artist_no_tracks),
                                            color = DetailsGray
                                        )
                                    }

                                    else -> {
                                        tracks.forEach { song ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = "${song.position}. ${song.title}",
                                                        color = DetailsWhite,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )

                                                    if (song.length > 0) {
                                                        Text(
                                                            text = "${song.length / 60000}:${((song.length % 60000) / 1000).toString().padStart(2, '0')}",
                                                            color = DetailsGray,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                }

                                                TextButton(
                                                    onClick = {
                                                        selectedSong = song
                                                        isLoadingPlaylists = true

                                                        firebaseManager.getPlaylists()
                                                            .addOnSuccessListener { snapshot ->
                                                                playlists = snapshot.children.mapNotNull {
                                                                    it.getValue(Playlist::class.java)
                                                                        ?.copy(id = it.key ?: "")
                                                                }

                                                                isLoadingPlaylists = false
                                                                showSongPlaylistDialog = true
                                                            }
                                                            .addOnFailureListener {
                                                                isLoadingPlaylists = false

                                                                Toast.makeText(
                                                                    context,
                                                                    playlistLoadErrorMessage,
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                    }
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.artist_add_song),
                                                        color = DetailsPurple,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }

                                            HorizontalDivider(
                                                color = DetailsGray.copy(alpha = 0.13f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom navigation
        Button(
            onClick = onBackClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DetailsOrange
            )
        ) {
            Text(
                text = stringResource(R.string.artist_back_button),
                color = DetailsBackground,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    // Add song to playlist dialog
    if (showSongPlaylistDialog) {
        AlertDialog(
            onDismissRequest = {
                showSongPlaylistDialog = false
                selectedSong = null
            },
            containerColor = DetailsCard,
            title = {
                Text(
                    text = stringResource(R.string.artist_add_to_playlist),
                    color = DetailsWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                )
            },
            text = {
                Column {
                    if (isLoadingPlaylists) {
                        CircularProgressIndicator(color = DetailsOrange)
                    } else if (playlists.isEmpty()) {
                        Text(
                            text = stringResource(R.string.artist_no_playlists),
                            color = DetailsGray
                        )
                    } else {
                        playlists.forEach { playlist ->
                            TextButton(
                                onClick = {
                                    selectedSong?.let { song ->
                                        Log.d(
                                            "BeatmapArtwork",
                                            "Saving song: ${song.title}, albumId: ${song.albumId}"
                                        )

                                        firebaseManager.addSongToPlaylist(
                                            playlist.id,
                                            song
                                        ) { success ->
                                            Log.d(
                                                "BeatmapArtwork",
                                                "Firebase save result: $success"
                                            )

                                            Toast.makeText(
                                                context,
                                                if (success) {
                                                    "Song added to ${playlist.name}!"
                                                } else {
                                                    "Could not add song."
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }

                                    showSongPlaylistDialog = false
                                    selectedSong = null
                                }
                            ) {
                                Text(
                                    text = playlist.name,
                                    color = DetailsPurple,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSongPlaylistDialog = false
                        selectedSong = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.artist_cancel),
                        color = DetailsOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = DetailsGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )

        Text(
            text = value.ifBlank {
                stringResource(R.string.artist_unknown)
            },
            color = DetailsWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}