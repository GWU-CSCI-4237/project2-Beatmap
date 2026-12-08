
package com.example.beatmap.data.firebase

import com.example.beatmap.data.model.Playlist
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.example.beatmap.data.model.MusicBrainzArtist
import com.example.beatmap.data.model.PlaylistAlbum
import com.example.beatmap.data.model.PlaylistSong

class FirebaseManager {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val database: FirebaseDatabase =
        FirebaseDatabase.getInstance(
            "https://beatmap-c1a89-default-rtdb.firebaseio.com/"
        )

    // Current logged-in user
    val currentUser
        get() = auth.currentUser

    // Check login status
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    // Register
    fun registerUser(email: String, password: String) =
        auth.createUserWithEmailAndPassword(email, password)

    // Login
    fun loginUser(email: String, password: String) =
        auth.signInWithEmailAndPassword(email, password)

    // Logout
    fun logoutUser() {
        auth.signOut()
    }

    // Get current user's database reference
    fun getUserReference(): DatabaseReference {
        val userId = auth.currentUser?.uid
            ?: throw IllegalStateException("No user is currently logged in")

        return database.getReference("users").child(userId)
    }

    // Retrieve profile name
    fun getProfileName() =
        getUserReference()
            .child("profile")
            .child("name")
            .get()

    // Retrieve profile email
    fun getProfileEmail(): String? {
        return auth.currentUser?.email
    }

    // Update profile name
    fun updateProfileName(name: String) =
        getUserReference()
            .child("profile")
            .child("name")
            .setValue(name.trim())

    // -----------------------------
    // PLAYLIST FUNCTIONALITY
    // -----------------------------

    // Get playlists reference
    private fun getPlaylistsReference(): DatabaseReference {
        return getUserReference().child("playlists")
    }

    // Create a playlist
    fun createPlaylist(name: String) {
        val playlistReference = getPlaylistsReference().push()
        val playlistId = playlistReference.key
            ?: throw IllegalStateException("Could not create playlist ID")

        val playlist = Playlist(
            id = playlistId,
            name = name.trim(),
            createdAt = System.currentTimeMillis(),
            artists = emptyList()
        )

        playlistReference.setValue(playlist)
    }

    // Retrieve all playlists
    fun getPlaylists() =
        getPlaylistsReference().get()

    // Delete a playlist
    fun deletePlaylist(playlistId: String) =
        getPlaylistsReference()
            .child(playlistId)
            .removeValue()

    // Add an artist to a playlist
    fun addArtistToPlaylist(
        playlistId: String,
        artist: MusicBrainzArtist,
        onComplete: (Boolean) -> Unit
    ) {
        val playlistReference = getPlaylistsReference()
            .child(playlistId)

        val artistsReference = playlistReference.child("artists")

        artistsReference.get()
            .addOnSuccessListener { snapshot ->

                val existingArtists =
                    snapshot.getValue(object : com.google.firebase.database.GenericTypeIndicator<List<String>>() {})
                        ?: emptyList()

                if (artist.id in existingArtists) {
                    onComplete(true)
                    return@addOnSuccessListener
                }

                val updatedArtists = existingArtists + artist.id

                artistsReference.setValue(updatedArtists)
                    .addOnSuccessListener {

                        playlistReference
                            .child("artistDetails")
                            .child(artist.id)
                            .setValue(artist)
                            .addOnSuccessListener {
                                onComplete(true)
                            }
                            .addOnFailureListener {
                                onComplete(false)
                            }
                    }
                    .addOnFailureListener {
                        onComplete(false)
                    }
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    // Remove an artist from a playlist
    fun removeArtistFromPlaylist(
        playlistId: String,
        artistId: String,
        onComplete: (Boolean) -> Unit
    ) {
        val playlistReference = getPlaylistsReference()
            .child(playlistId)

        val artistsReference = playlistReference.child("artists")

        artistsReference.get()
            .addOnSuccessListener { snapshot ->

                val existingArtists =
                    snapshot.getValue(object : com.google.firebase.database.GenericTypeIndicator<List<String>>() {})
                        ?: emptyList()

                val updatedArtists = existingArtists.filter {
                    it != artistId
                }

                artistsReference.setValue(updatedArtists)
                    .addOnSuccessListener {

                        playlistReference
                            .child("artistDetails")
                            .child(artistId)
                            .removeValue()
                            .addOnSuccessListener {
                                onComplete(true)
                            }
                            .addOnFailureListener {
                                onComplete(false)
                            }
                    }
                    .addOnFailureListener {
                        onComplete(false)
                    }
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    fun addAlbumToPlaylist(
        playlistId: String,
        album: PlaylistAlbum,
        onComplete: (Boolean) -> Unit
    ) {
        getPlaylistsReference()
            .child(playlistId)
            .child("albums")
            .child(album.id)
            .setValue(album)
            .addOnSuccessListener {
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    // Reference to the user's saved albums
    private fun getSavedAlbumsReference(): DatabaseReference {
        return getUserReference().child("savedAlbums")
    }

    // Save an album to the user's library
    fun saveAlbumToLibrary(
        album: PlaylistAlbum,
        onComplete: (Boolean) -> Unit
    ) {
        getSavedAlbumsReference()
            .child(album.id)
            .setValue(album)
            .addOnSuccessListener {
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    // Retrieve saved albums
    fun getSavedAlbums() =
        getSavedAlbumsReference().get()

    // Remove an album from the library
    fun removeSavedAlbum(albumId: String) =
        getSavedAlbumsReference()
            .child(albumId)
            .removeValue()

    // Retrieve albums saved in a playlist
    fun getPlaylistAlbums(playlistId: String) =
        getPlaylistsReference()
            .child(playlistId)
            .child("albums")
            .get()

    // Remove an album from a playlist
    fun removeAlbumFromPlaylist(
        playlistId: String,
        albumId: String
    ) =
        getPlaylistsReference()
            .child(playlistId)
            .child("albums")
            .child(albumId)
            .removeValue()


    // Add an individual song to a playlist
    fun addSongToPlaylist(
        playlistId: String,
        song: PlaylistSong,
        onComplete: (Boolean) -> Unit
    ) {
        getPlaylistsReference()
            .child(playlistId)
            .child("songs")
            .child(song.id)
            .setValue(song)
            .addOnSuccessListener {
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    // Retrieve songs from a playlist
    fun getPlaylistSongs(playlistId: String) =
        getPlaylistsReference()
            .child(playlistId)
            .child("songs")
            .get()

    // Remove an individual song from a playlist
    fun removeSongFromPlaylist(
        playlistId: String,
        songId: String
    ) =
        getPlaylistsReference()
            .child(playlistId)
            .child("songs")
            .child(songId)
            .removeValue()

}
