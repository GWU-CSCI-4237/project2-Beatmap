package com.example.beatmap.ui.screens


import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.beatmap.data.api.MusicBrainzManager
import com.example.beatmap.data.model.MusicBrainzArtist
import com.example.beatmap.data.model.MusicBrainzReleaseGroup
import com.example.beatmap.data.model.PlaylistSong
import com.example.beatmap.data.sensor.AccelerometerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.example.beatmap.R

private val BeatmapBackground = Color(0xFF17151B)
private val BeatmapCard = Color(0xFF302B3A)
private val BeatmapOrange = Color(0xFFE89A50)
private val BeatmapPurple = Color(0xFFB99AE8)
private val BeatmapWhite = Color(0xFFF7F3EF)
private val BeatmapGray = Color(0xFFAAA5B5)

private data class HomeAlbum(
    val album: MusicBrainzReleaseGroup,
    val artist: MusicBrainzArtist
)

private fun matchesGenre(
    artist: MusicBrainzArtist,
    genre: String
): Boolean {
    if (artist.name.equals("Various Artists", ignoreCase = true)) {
        return false
    }

    val validTags = when (genre) {
        "House" -> listOf(
            "house", "deep house", "tech house",
            "progressive house", "acid house",
            "chicago house", "afro house",
            "electro house", "minimal house", "uk house"
        )

        "Electronic" -> listOf(
            "electronic", "electronica", "electro",
            "ambient", "techno", "trance"
        )

        "Jazz" -> listOf("jazz", "bebop", "smooth jazz")
        "Hip-Hop" -> listOf("hip hop", "rap", "trap")
        "Indie" -> listOf("indie", "indie rock", "indie pop")
        "R&B" -> listOf("r&b", "rnb", "soul", "rhythm and blues")
        else -> listOf(genre.lowercase())
    }

    val artistTags = artist.tags.map {
        it.lowercase()
            .replace("&", "and")
            .replace("-", " ")
            .replace("_", " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    return artistTags.any { tag ->
        validTags.any { validTag ->
            tag == validTag.replace("&", "and")
        }
    }
}

@Composable
fun HomeScreen(
    onArtistClick: (MusicBrainzArtist) -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("All") }

    var artists by remember {
        mutableStateOf<List<MusicBrainzArtist>>(emptyList())
    }

    var albums by remember {
        mutableStateOf<List<HomeAlbum>>(emptyList())
    }

    var songs by remember {
        mutableStateOf<List<PlaylistSong>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val musicBrainzManager = remember { MusicBrainzManager() }

    val genres = listOf(
        "All", "Electronic", "House", "Jazz",
        "Hip-Hop", "Indie", "R&B"
    )

    val genreLabels = mapOf(
        "All" to stringResource(R.string.genre_all),
        "Electronic" to stringResource(R.string.genre_electronic),
        "House" to stringResource(R.string.genre_house),
        "Jazz" to stringResource(R.string.genre_jazz),
        "Hip-Hop" to stringResource(R.string.genre_hip_hop),
        "Indie" to stringResource(R.string.genre_indie),
        "R&B" to stringResource(R.string.genre_rnb)
    )

    // SHAKE TO DISCOVER STATES

    var showShakeDialog by remember { mutableStateOf(false) }

    var discoveredArtist by remember {
        mutableStateOf<MusicBrainzArtist?>(null)
    }

    var isDiscovering by remember { mutableStateOf(false) }
    var discoveryError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    val noDiscoveryArtistsMessage =
        stringResource(R.string.no_discovery_artists)

    val discoveryFailedMessage =
        stringResource(R.string.discovery_failed)

    val unableToLoadMusicMessage =
        stringResource(R.string.unable_to_load_music)

    val coroutineScope = rememberCoroutineScope()

    // DISCOVER A RANDOM ARTIST

    val discoverRandomArtist: () -> Unit = {
        if (!isDiscovering) {
            coroutineScope.launch {
                isDiscovering = true
                discoveryError = null
                discoveredArtist = null

                try {
                    val genreToDiscover =
                        if (selectedGenre == "All") {
                            genres.filter { it != "All" }.random()
                        } else {
                            selectedGenre
                        }

                    val genreTag = when (genreToDiscover) {
                        "Hip-Hop" -> "hip hop"
                        "R&B" -> "r&b"
                        else -> genreToDiscover.lowercase()
                    }

                    val results = musicBrainzManager.retrieveArtists(
                        """tag:"$genreTag""""
                    )

                    discoveredArtist = results.randomOrNull()

                    if (discoveredArtist == null) {
                        discoveryError =
                            noDiscoveryArtistsMessage
                    }
                } catch (e: Exception) {
                    Log.e("BeatmapDiscovery", "Discovery failed", e)
                    discoveryError =
                        discoveryFailedMessage
                } finally {
                    isDiscovering = false
                }
            }
        }
    }

    // ACCELEROMETER

    val accelerometerManager = remember(context, selectedGenre) {
        AccelerometerManager(context) {
            discoverRandomArtist()
        }
    }

    DisposableEffect(showShakeDialog, accelerometerManager) {
        if (showShakeDialog) {
            accelerometerManager.startListening()
        }

        onDispose {
            accelerometerManager.stopListening()
        }
    }

    // LOAD ARTISTS, ALBUMS, AND SONGS WHEN GENRE CHANGES

    LaunchedEffect(searchText, selectedGenre) {
        val typedQuery = searchText.trim()

        val genreTag = when (selectedGenre) {
            "Hip-Hop" -> "hip hop"
            "R&B" -> "r&b"
            else -> selectedGenre.lowercase()
        }

        val query = when {
            typedQuery.isNotBlank() -> typedQuery
            selectedGenre != "All" -> """tag:"$genreTag""""
            else -> ""
        }

        if (query.isBlank()) {
            artists = emptyList()
            albums = emptyList()
            songs = emptyList()
            errorMessage = null
            isLoading = false
        } else {
            isLoading = true
            errorMessage = null

            albums = emptyList()
            songs = emptyList()

            delay(500)

            try {
                // 1. Retrieve artists.

                val results =
                    musicBrainzManager.retrieveArtists(query)

                val genreFilteredResults =
                    if (typedQuery.isBlank() && selectedGenre != "All") {
                        results.filter { artist ->
                            matchesGenre(artist, selectedGenre)
                        }
                    } else {
                        results.filterNot {
                            it.name.equals(
                                "Various Artists",
                                ignoreCase = true
                            )
                        }
                    }

                artists = genreFilteredResults

                Log.d(
                    "BeatmapHome",
                    "Found ${results.size} artists"
                )

                // 2. Retrieve albums for up to six artists.

                if (typedQuery.isBlank() && selectedGenre != "All") {
                    val loadedAlbums = mutableListOf<HomeAlbum>()
                    val loadedSongs = mutableListOf<PlaylistSong>()

                    for (artist in genreFilteredResults.take(6)) {
                        try {
                            val discography =
                                musicBrainzManager.retrieveDiscography(
                                    artist.id
                                )

                            val artistAlbums = discography
                                .filter {
                                    it.primaryType == "Album" ||
                                            it.primaryType == "EP" ||
                                            it.primaryType == "Unknown"
                                }
                                .take(4)

                            artistAlbums.forEach { album ->
                                loadedAlbums.add(
                                    HomeAlbum(
                                        album = album,
                                        artist = artist
                                    )
                                )
                            }
                        } catch (e: Exception) {
                            Log.e(
                                "BeatmapHome",
                                "Could not load albums for ${artist.name}",
                                e
                            )
                        }
                    }

                    albums = loadedAlbums

                    // 3. Retrieve tracks from one album per artist.

                    for (artist in genreFilteredResults.take(6)) {
                        val artistAlbum = loadedAlbums.firstOrNull {
                            it.artist.id == artist.id
                        } ?: continue

                        try {
                            val albumSongs =
                                musicBrainzManager.retrieveTracks(
                                    releaseGroupId = artistAlbum.album.id,
                                    artistId = artist.id,
                                    artistName = artist.name,
                                    albumTitle = artistAlbum.album.title
                                )

                            loadedSongs.addAll(albumSongs.take(5))
                        } catch (e: Exception) {
                            Log.e(
                                "BeatmapHome",
                                "Could not load songs for ${artist.name}",
                                e
                            )
                        }
                    }

                    songs = loadedSongs

                    Log.d(
                        "BeatmapHome",
                        "Loaded ${loadedAlbums.size} albums and ${loadedSongs.size} songs"
                    )
                }
            } catch (e: Exception) {
                Log.e("BeatmapHome", "Music loading failed", e)

                artists = emptyList()
                albums = emptyList()
                songs = emptyList()

                errorMessage =
                    unableToLoadMusicMessage
            } finally {
                isLoading = false
            }
        }
    }

    val filteredArtists = artists.filter { artist ->
        if (searchText.isBlank() && selectedGenre != "All") {
            true
        } else {
            selectedGenre == "All" ||
                    artist.tags.any { tag ->
                        tag.replace("-", " ").contains(
                            selectedGenre.replace("-", " "),
                            ignoreCase = true
                        )
                    }
        }
    }

    // HOME SCREEN

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeatmapBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(18.dp))

        // HEADER

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "beatmap.",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BeatmapWhite,
                letterSpacing = (-1).sp
            )

            Surface(
                color = BeatmapCard,
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.discover),
                    color = BeatmapOrange,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(
                        horizontal = 15.dp,
                        vertical = 9.dp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(38.dp))

        // WELCOME

        Text(
            text = stringResource(R.string.home_title),
            fontSize = 39.sp,
            lineHeight = 43.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BeatmapWhite,
            letterSpacing = (-1.2).sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.home_subtitle),
            color = BeatmapGray,
            fontSize = 16.sp,
            lineHeight = 23.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        // SEARCH

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    stringResource(R.string.search_artists),
                    color = BeatmapGray,
                    fontSize = 15.sp
                )
            },
            leadingIcon = {
                Text(
                    text = "⌕",
                    color = BeatmapOrange,
                    fontSize = 29.sp
                )
            },
            trailingIcon = {
                if (searchText.isNotEmpty()) {
                    TextButton(
                        onClick = { searchText = "" }
                    ) {
                        Text(
                            stringResource(R.string.clear),
                            color = BeatmapOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = BeatmapWhite,
                unfocusedTextColor = BeatmapWhite,
                focusedBorderColor = BeatmapOrange,
                unfocusedBorderColor = BeatmapCard,
                cursorColor = BeatmapOrange,
                focusedContainerColor = BeatmapCard.copy(alpha = 0.45f),
                unfocusedContainerColor = BeatmapCard.copy(alpha = 0.45f)
            )
        )

        Spacer(modifier = Modifier.height(34.dp))

        // GENRE CHIPS

        Text(
            text = stringResource(R.string.explore_genres),
            color = BeatmapOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(15.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(genres) { genre ->
                FilterChip(
                    selected = selectedGenre == genre,
                    onClick = {
                        selectedGenre = genre
                        searchText = ""
                    },
                    modifier = Modifier.height(48.dp),
                    label = {
                        Text(
                            text = genreLabels[genre] ?: genre,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    shape = RoundedCornerShape(15.dp),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedGenre == genre,
                        borderColor = BeatmapCard,
                        selectedBorderColor = BeatmapPurple
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeatmapPurple,
                        selectedLabelColor = BeatmapBackground,
                        containerColor = BeatmapCard,
                        labelColor = BeatmapWhite
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(38.dp))

        // SHAKE TO DISCOVER FEATURE

        Text(
            text = stringResource(R.string.your_next_discovery),
            color = BeatmapOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(15.dp))

        Surface(
            color = BeatmapCard,
            shape = RoundedCornerShape(25.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .align(Alignment.TopEnd)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    BeatmapPurple.copy(alpha = 0.28f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "♫",
                        color = BeatmapPurple,
                        fontSize = 34.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.go_beyond_familiar),
                        color = BeatmapPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.discover_something_unexpected),
                        color = BeatmapWhite,
                        fontSize = 27.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Search for artists, explore new genres, and find your next favorite sound.",
                        color = BeatmapGray,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            discoveredArtist = null
                            discoveryError = null
                            showShakeDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeatmapOrange,
                            contentColor = BeatmapBackground
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shake_to_discover),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(38.dp))

        // LOADING INDICATOR

        if (isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = BeatmapOrange,
                    strokeWidth = 3.dp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.finding_frequency),
                    color = BeatmapGray,
                    fontSize = 14.sp
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage ?: "",
                color = BeatmapOrange,
                fontSize = 14.sp
            )
        }

        // FEATURED ARTISTS

        if (selectedGenre != "All" && searchText.isBlank()) {
            SectionHeading(stringResource(R.string.featured_artists))

            Spacer(modifier = Modifier.height(18.dp))

            if (filteredArtists.isEmpty() && !isLoading) {
                Text(
                    text = stringResource(R.string.no_artists_genre),
                    color = BeatmapGray,
                    fontSize = 14.sp
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    filteredArtists.take(3),
                    key = { it.id }
                ) { artist ->
                    val artistArtwork = albums.firstOrNull {
                        it.artist.id == artist.id
                    }?.album?.artworkUrl

                    Card(
                        modifier = Modifier
                            .width(265.dp)
                            .height(310.dp)
                            .clickable {
                                onArtistClick(artist)
                            },
                        shape = RoundedCornerShape(23.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = BeatmapCard
                        )
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // ARTIST / REPRESENTATIVE ALBUM IMAGE

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(BeatmapPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = artist.name.take(1).uppercase(),
                                    fontSize = 90.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BeatmapBackground
                                )

                                if (!artistArtwork.isNullOrBlank()) {
                                    AsyncImage(
                                        model = artistArtwork,
                                        contentDescription = "${artist.name} artwork",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // DARK GRADIENT

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xF517151B)
                                            )
                                        )
                                    )
                            )

                            // ARTIST INFORMATION

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(20.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.artist_to_explore),
                                    color = BeatmapOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                Text(
                                    text = artist.name,
                                    color = BeatmapWhite,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = artist.country.ifBlank {
                                        stringResource(R.string.discover_artist)
                                    },
                                    color = BeatmapGray,
                                    fontSize = 14.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = stringResource(R.string.view_artist),
                                    color = BeatmapPurple,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(38.dp))

            // ALBUM CAROUSEL

            SectionHeading(stringResource(R.string.albums_to_explore))

            Spacer(modifier = Modifier.height(18.dp))

            if (albums.isEmpty() && !isLoading) {
                Text(
                    text = stringResource(R.string.no_albums_genre),
                    color = BeatmapGray,
                    fontSize = 14.sp
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    albums,
                    key = { it.album.id }
                ) { homeAlbum ->
                    Card(
                        modifier = Modifier
                            .width(185.dp)
                            .clickable {
                                onArtistClick(homeAlbum.artist)
                            },
                        shape = RoundedCornerShape(19.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = BeatmapCard
                        )
                    ) {
                        Column {
                            AlbumArtwork(
                                artworkUrl = homeAlbum.album.artworkUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(185.dp)
                            )

                            Column(
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Text(
                                    text = homeAlbum.album.title,
                                    color = BeatmapWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp,
                                    maxLines = 2
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                Text(
                                    text = homeAlbum.artist.name,
                                    color = BeatmapPurple,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = homeAlbum.album.firstReleaseDate.take(4),
                                    color = BeatmapGray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(38.dp))

            // SONG DISCOVERY

            SectionHeading(stringResource(R.string.songs_to_discover))

            Spacer(modifier = Modifier.height(18.dp))

            if (songs.isEmpty() && !isLoading) {
                Text(
                    text = stringResource(R.string.no_tracks_available),
                    color = BeatmapGray,
                    fontSize = 14.sp
                )
            }

            songs.take(12).forEach { song ->
                SongDiscoveryRow(song = song)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // SEARCH RESULTS

        if (searchText.isNotBlank()) {
            SectionHeading(stringResource(R.string.search_results))

            Spacer(modifier = Modifier.height(18.dp))

            if (!isLoading && filteredArtists.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_artists_search),
                    color = BeatmapGray,
                    fontSize = 14.sp
                )
            }

            filteredArtists.forEach { artist ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 13.dp)
                        .clickable {
                            onArtistClick(artist)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = BeatmapCard
                    ),
                    shape = RoundedCornerShape(19.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(17.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .background(
                                    BeatmapPurple,
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = artist.name.take(1).uppercase(),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BeatmapBackground
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = artist.name,
                                color = BeatmapWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = artist.country.ifBlank {
                                    stringResource(R.string.country_unknown)
                                },
                                color = BeatmapPurple,
                                fontSize = 14.sp
                            )

                            Text(
                                text = artist.type.ifBlank { "Artist" },
                                color = BeatmapGray,
                                fontSize = 12.sp
                            )
                        }

                        Text(
                            text = "›",
                            color = BeatmapOrange,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // DEFAULT ALL-GENRES MESSAGE

        if (selectedGenre == "All" && searchText.isBlank()) {
            Surface(
                color = BeatmapCard.copy(alpha = 0.65f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.choose_genre_message),
                    color = BeatmapGray,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }

    // SHAKE TO DISCOVER DIALOG

    if (showShakeDialog) {
        AlertDialog(
            onDismissRequest = {
                showShakeDialog = false
            },
            containerColor = BeatmapCard,
            shape = RoundedCornerShape(25.dp),
            title = {
                Text(
                    text = stringResource(R.string.shake_to_discover),
                    color = BeatmapWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "♫",
                        color = BeatmapPurple,
                        fontSize = 70.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.let_music_find_you),
                        color = BeatmapWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.shake_instructions),
                        color = BeatmapGray,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    when {
                        isDiscovering -> {
                            CircularProgressIndicator(
                                color = BeatmapOrange
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = stringResource(R.string.finding_next_artist),
                                color = BeatmapGray,
                                fontSize = 14.sp
                            )
                        }

                        discoveryError != null -> {
                            Text(
                                text = discoveryError ?: "",
                                color = BeatmapOrange,
                                fontSize = 14.sp
                            )
                        }

                        discoveredArtist != null -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val artist = discoveredArtist
                                        if (artist != null) {
                                            showShakeDialog = false
                                            onArtistClick(artist)
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = BeatmapBackground
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(19.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.your_discovery),
                                        color = BeatmapPurple,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.3.sp
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = discoveredArtist!!.name,
                                        color = BeatmapWhite,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = discoveredArtist!!.country.ifBlank {
                                            stringResource(R.string.country_unknown)
                                        },
                                        color = BeatmapGray,
                                        fontSize = 14.sp
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = stringResource(R.string.view_artist_profile),
                                        color = BeatmapOrange,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = stringResource(
                                    R.string.selected_genre,
                                    genreLabels[selectedGenre] ?: selectedGenre
                                ),
                                color = BeatmapOrange,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = stringResource(R.string.waiting_for_shake),
                                color = BeatmapPurple,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))


                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showShakeDialog = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.done),
                        color = BeatmapOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                if (discoveredArtist != null) {
                    TextButton(
                        onClick = {
                            discoverRandomArtist()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.discover_again),
                            color = BeatmapPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }
}

// SECTION HEADING

@Composable
private fun SectionHeading(title: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = title,
            color = BeatmapWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp
        )

        Box(
            modifier = Modifier
                .width(46.dp)
                .height(4.dp)
                .background(
                    BeatmapOrange,
                    RoundedCornerShape(50)
                )
        )
    }
}

// ALBUM ARTWORK WITH FALLBACK

@Composable
private fun AlbumArtwork(
    artworkUrl: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(BeatmapCard),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "♫",
            color = BeatmapPurple,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold
        )

        if (artworkUrl.isNotBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = "Album artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// SONG ROW WITH ITS ALBUM COVER

@Composable
private fun SongDiscoveryRow(
    song: PlaylistSong
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                BeatmapCard,
                RoundedCornerShape(17.dp)
            )
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtwork(
            artworkUrl = if (song.albumId.isNotBlank()) {
                "https://coverartarchive.org/release-group/${song.albumId}/front-250"
            } else {
                ""
            },
            modifier = Modifier
                .size(68.dp)
                .background(
                    BeatmapBackground,
                    RoundedCornerShape(12.dp)
                )
        )

        Spacer(modifier = Modifier.width(15.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                color = BeatmapWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = song.artistName,
                color = BeatmapPurple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = song.albumTitle,
                color = BeatmapGray,
                fontSize = 12.sp,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "♫",
            color = BeatmapOrange,
            fontSize = 25.sp
        )
    }
}
