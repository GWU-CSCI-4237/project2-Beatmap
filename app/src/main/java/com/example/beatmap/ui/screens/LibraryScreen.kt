package com.example.beatmap.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.beatmap.data.firebase.FirebaseManager
import com.example.beatmap.data.model.Playlist
import com.example.beatmap.data.model.PlaylistAlbum
import androidx.compose.ui.res.stringResource
import com.example.beatmap.R

private val LibraryBackground = Color(0xFF17151B)
private val LibraryCard = Color(0xFF302B3A)
private val LibraryOrange = Color(0xFFE89A50)
private val LibraryPurple = Color(0xFFB99AE8)
private val LibraryWhite = Color(0xFFF7F3EF)
private val LibraryGray = Color(0xFFAAA5B5)

@Composable
fun LibraryScreen(
    firebaseManager: FirebaseManager,
    onPlaylistClick: (Playlist) -> Unit = {}
) {
    var playlists by remember {
        mutableStateOf<List<Playlist>>(emptyList())
    }

    var savedAlbums by remember {
        mutableStateOf<List<PlaylistAlbum>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }
    var isLoadingAlbums by remember { mutableStateOf(true) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errorLoadingPlaylists = stringResource(R.string.library_error_playlists)
    val errorLoadingAlbums = stringResource(R.string.library_error_albums)
    val errorRemovingAlbum = stringResource(R.string.library_error_remove)
    val errorDeletingPlaylist = stringResource(R.string.library_error_delete)

    fun loadPlaylists() {
        isLoading = true

        firebaseManager.getPlaylists()
            .addOnSuccessListener { snapshot ->
                playlists = snapshot.children.mapNotNull { child ->
                    child.getValue(Playlist::class.java)
                }.sortedByDescending { it.createdAt }

                isLoading = false
            }
            .addOnFailureListener {
                errorMessage = errorLoadingPlaylists
                isLoading = false
            }
    }

    fun loadSavedAlbums() {
        isLoadingAlbums = true

        firebaseManager.getSavedAlbums()
            .addOnSuccessListener { snapshot ->
                savedAlbums = snapshot.children.mapNotNull { child ->
                    child.getValue(PlaylistAlbum::class.java)
                }.sortedBy { it.title }

                isLoadingAlbums = false
            }
            .addOnFailureListener {
                errorMessage = errorLoadingAlbums
                isLoadingAlbums = false
            }
    }

    LaunchedEffect(Unit) {
        loadPlaylists()
        loadSavedAlbums()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LibraryBackground)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(22.dp))

        // HEADER

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.library_your_music),
                    color = LibraryOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = stringResource(R.string.library_title),
                    color = LibraryWhite,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(LibraryPurple.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♫",
                    color = LibraryPurple,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Text(
            text = stringResource(R.string.library_subtitle),
            color = LibraryGray,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(25.dp))

        // CREATE PLAYLIST BUTTON

        Button(
            onClick = {
                playlistName = ""
                showCreateDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LibraryOrange,
                contentColor = LibraryBackground
            ),
            shape = RoundedCornerShape(17.dp)
        ) {
            Text(
                text = stringResource(R.string.library_create_playlist),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp
            )
        }

        Spacer(modifier = Modifier.height(30.dp))

        // SCROLLABLE LIBRARY CONTENT

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            // SAVED ALBUMS HEADING

            item {
                LibrarySectionHeading(
                    title = stringResource(R.string.library_saved_albums),
                    count = stringResource(R.string.library_saved_albums_count, savedAlbums.size)
                )
            }

            // SAVED ALBUMS LOADING

            if (isLoadingAlbums) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 25.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = LibraryOrange
                        )
                    }
                }
            } else if (savedAlbums.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        icon = "♫",
                        title = stringResource(R.string.library_no_saved_albums),
                        subtitle = stringResource(R.string.library_no_saved_albums_subtitle)
                    )
                }
            } else {
                items(
                    items = savedAlbums,
                    key = { it.id }
                ) { album ->

                    // SAVED ALBUM CARD

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                LibraryCard,
                                RoundedCornerShape(20.dp)
                            )
                            .padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // REAL ALBUM COVER

                        LibraryAlbumArtwork(
                            artworkUrl = album.id,
                            modifier = Modifier.size(88.dp)
                        )

                        Spacer(modifier = Modifier.width(15.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = album.title,
                                color = LibraryWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 20.sp,
                                maxLines = 2
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = album.artistName,
                                color = LibraryPurple,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = listOf(
                                    album.primaryType,
                                    album.firstReleaseDate
                                ).filter {
                                    it.isNotBlank()
                                }.joinToString(" • "),
                                color = LibraryGray,
                                fontSize = 11.sp,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(7.dp))

                            TextButton(
                                onClick = {
                                    firebaseManager.removeSavedAlbum(album.id)
                                        .addOnSuccessListener {
                                            savedAlbums = savedAlbums.filter {
                                                it.id != album.id
                                            }
                                        }
                                        .addOnFailureListener {
                                            errorMessage = errorRemovingAlbum
                                        }
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.library_remove_album),
                                    color = LibraryOrange,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                }
            }

            // PLAYLISTS HEADING

            item {
                Spacer(modifier = Modifier.height(13.dp))

                LibrarySectionHeading(
                    title = stringResource(R.string.library_playlists),
                    count = stringResource(R.string.library_playlists_count, playlists.size)
                )
            }

            // PLAYLISTS LOADING

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 25.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = LibraryOrange
                        )
                    }
                }
            } else if (playlists.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        icon = "♫",
                        title = stringResource(R.string.library_no_playlists),
                        subtitle = stringResource(R.string.library_no_playlists_subtitle)
                    )
                }
            } else {
                items(
                    items = playlists,
                    key = { it.id }
                ) { playlist ->

                    // PLAYLIST CARD

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                LibraryCard,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                onPlaylistClick(playlist)
                            }
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            LibraryPurple,
                                            LibraryOrange
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "♫",
                                color = LibraryBackground,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.width(15.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = playlist.name,
                                color = LibraryWhite,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = stringResource(R.string.library_open_playlist),
                                color = LibraryPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                        }

                        TextButton(
                            onClick = {
                                firebaseManager.deletePlaylist(playlist.id)
                                    .addOnSuccessListener {
                                        playlists = playlists.filter {
                                            it.id != playlist.id
                                        }
                                    }
                                    .addOnFailureListener {
                                        errorMessage = errorDeletingPlaylist
                                    }
                            }) {
                            Text(
                                text = stringResource(R.string.library_delete),
                                color = LibraryOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // ERROR MESSAGE

            if (errorMessage != null) {
                item {
                    Text(
                        text = errorMessage ?: "",
                        color = LibraryOrange,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(25.dp))
            }
        }
    }

    // CREATE PLAYLIST DIALOG

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
            },
            containerColor = LibraryCard,
            shape = RoundedCornerShape(25.dp),
            title = {
                Text(
                    text = stringResource(R.string.library_create_dialog_title),
                    color = LibraryWhite,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.library_create_dialog_subtitle),
                        color = LibraryGray,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(15.dp))

                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = {
                            playlistName = it
                        },
                        label = {
                            Text(stringResource(R.string.library_playlist_name))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LibraryWhite,
                            unfocusedTextColor = LibraryWhite,
                            focusedLabelColor = LibraryPurple,
                            unfocusedLabelColor = LibraryGray,
                            focusedBorderColor = LibraryPurple,
                            unfocusedBorderColor = LibraryGray,
                            cursorColor = LibraryOrange
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            firebaseManager.createPlaylist(
                                playlistName.trim()
                            )

                            showCreateDialog = false
                            loadPlaylists()
                        }
                    },
                    enabled = playlistName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LibraryOrange,
                        contentColor = LibraryBackground
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        stringResource(R.string.library_create),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                    }
                ) {
                    Text(
                        stringResource(R.string.library_cancel),
                        color = LibraryGray
                    )
                }
            }
        )
    }
}

// SECTION HEADING

@Composable
private fun LibrarySectionHeading(
    title: String,
    count: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = LibraryWhite,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )

            Text(
                text = count,
                color = LibraryGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .width(43.dp)
                .height(4.dp)
                .background(
                    LibraryOrange,
                    RoundedCornerShape(50.dp)
                )
        )
    }
}

// ALBUM ARTWORK

@Composable
private fun LibraryAlbumArtwork(
    artworkUrl: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(LibraryBackground),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "♫",
            color = LibraryPurple,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold
        )

        if (artworkUrl.isNotBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = stringResource(R.string.library_album_cover),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// EMPTY STATE CARD

@Composable
private fun EmptyLibraryCard(
    icon: String,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                LibraryCard.copy(alpha = 0.7f),
                RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 22.dp, vertical = 25.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            color = LibraryPurple,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = title,
            color = LibraryWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = subtitle,
            color = LibraryGray,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}
