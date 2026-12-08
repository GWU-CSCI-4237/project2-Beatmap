
package com.example.beatmap.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import com.example.beatmap.data.model.MusicBrainzArtist
import android.util.Log
import java.net.URLEncoder
import java.io.IOException
import kotlinx.coroutines.delay
import com.example.beatmap.data.model.MusicBrainzReleaseGroup
import com.example.beatmap.data.model.PlaylistSong

class MusicBrainzManager {

    val okHttpClient: OkHttpClient

    init {
        val builder = OkHttpClient.Builder()

        val loggingInterceptor = HttpLoggingInterceptor()
        loggingInterceptor.level = HttpLoggingInterceptor.Level.BODY
        builder.addInterceptor(loggingInterceptor)

        okHttpClient = builder.build()
    }

    suspend fun testMusicBrainzConnection(): String =
        withContext(Dispatchers.IO) {

            val url = "https://musicbrainz.org/ws/2/artist/?query=Daft%20Punk&fmt=json&limit=50"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Beatmap/1.0 (edenmarziano@gmail.com)")
                .get()
                .build()

            val response = okHttpClient.newCall(request).execute()

            response.use {
                val body = it.body?.string().orEmpty()

                Log.d("MusicBrainzTest", "Status: ${it.code}")
                Log.d("MusicBrainzTest", "Response: $body")

                return@withContext "HTTP ${it.code}: ${body.take(300)}"
            }
        }

    suspend fun retrieveDiscography(
        artistId: String
    ): List<MusicBrainzReleaseGroup> = withContext(Dispatchers.IO) {

        // Allow time between MusicBrainz requests.
        delay(1100)

        val url =
            "https://musicbrainz.org/ws/2/release-group/" +
                    "?artist=$artistId&type=album|ep&fmt=json&limit=25"

        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Beatmap/1.0 (edenmarziano@gmail.com)"
            )
            .get()
            .build()

        var attempt = 0
        var statusCode = 0
        var responseBody = ""
        var retryDelay = 1000L

        while (attempt < 3) {

            val response = okHttpClient.newCall(request).execute()

            response.use {
                statusCode = it.code
                responseBody = it.body?.string().orEmpty()

                retryDelay = (
                        (it.header("Retry-After")?.toLongOrNull() ?: 1L) * 1000
                        ).coerceAtLeast(1000L)
            }

            if (statusCode != 503) {
                break
            }

            if (attempt < 2) {
                Log.w("MusicBrainz", "Discography request busy. Retrying.")
                delay(retryDelay)
            }

            attempt++
        }

        if (statusCode !in 200..299) {
            Log.e("MusicBrainz", "Discography status: $statusCode")
            Log.e("MusicBrainz", "Response: $responseBody")

            throw IOException("MusicBrainz returned HTTP $statusCode")
        }

        val json = JSONObject(responseBody)
        val releaseGroups = json.getJSONArray("release-groups")

        val discography = mutableListOf<MusicBrainzReleaseGroup>()

        for (i in 0 until releaseGroups.length()) {

            val current = releaseGroups.getJSONObject(i)

            discography.add(
                MusicBrainzReleaseGroup(
                    id = current.getString("id"),
                    title = current.getString("title"),
                    firstReleaseDate = current.optString(
                        "first-release-date",
                        "Unknown"
                    ),
                    primaryType = current.optString(
                        "primary-type",
                        "Unknown"
                    )
                )
            )
        }

        discography.sortedByDescending {
            it.firstReleaseDate
        }
    }


    suspend fun getAlbumArtworkUrl(releaseGroupId: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val url =
                    "https://coverartarchive.org/release-group/$releaseGroupId"

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header(
                        "User-Agent",
                        "Beatmap/1.0 (edenmarziano@gmail.com)"
                    )
                    .get()
                    .build()

                okHttpClient.newCall(request).execute().use { response ->

                    if (!response.isSuccessful) {
                        Log.w(
                            "BeatmapArtwork",
                            "Artwork unavailable for $releaseGroupId: HTTP ${response.code}"
                        )
                        null
                    } else {
                        val body = response.body?.string().orEmpty()
                        val json = JSONObject(body)
                        val images = json.optJSONArray("images")

                        if (images == null || images.length() == 0) {
                            Log.w(
                                "BeatmapArtwork",
                                "No artwork found for $releaseGroupId"
                            )
                            null
                        } else {
                            var selectedImage: JSONObject? = null

                            // Prefer the front cover.
                            for (i in 0 until images.length()) {
                                val image = images.getJSONObject(i)

                                if (image.optBoolean("front")) {
                                    selectedImage = image
                                    break
                                }
                            }

                            // Use the first available image if no front exists.
                            if (selectedImage == null) {
                                selectedImage = images.getJSONObject(0)
                            }

                            val thumbnails =
                                selectedImage.optJSONObject("thumbnails")

                            val imageUrl =
                                thumbnails?.optString("250")
                                    ?.takeIf { it.isNotBlank() && it != "null" }
                                    ?: selectedImage.optString("image")
                                        .takeIf { it.isNotBlank() && it != "null" }

                            val secureUrl = imageUrl?.replace(
                                "http://",
                                "https://"
                            )

                            Log.d(
                                "BeatmapArtwork",
                                "Artwork URL: $secureUrl"
                            )

                            secureUrl
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(
                    "BeatmapArtwork",
                    "Failed to retrieve artwork for $releaseGroupId",
                    e
                )
                null
            }
        }



    private suspend fun fetchMusicBrainzJson(url: String): JSONObject {
        delay(1100)

        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Beatmap/1.0 (edenmarziano@gmail.com)"
            )
            .get()
            .build()

        var attempt = 0

        while (attempt < 3) {
            val response = okHttpClient.newCall(request).execute()

            var statusCode = 0
            var responseBody = ""
            var retryDelay = 1000L

            response.use {
                statusCode = it.code
                responseBody = it.body?.string().orEmpty()
                retryDelay = (
                        (it.header("Retry-After")?.toLongOrNull() ?: 1L) * 1000
                        ).coerceAtLeast(1000L)
            }

            if (statusCode in 200..299) {
                return JSONObject(responseBody)
            }

            if (statusCode != 503 || attempt == 2) {
                throw IOException("MusicBrainz returned HTTP $statusCode")
            }

            delay(retryDelay)
            attempt++
        }

        throw IOException("Could not retrieve MusicBrainz data")
    }

    suspend fun retrieveTracks(
        releaseGroupId: String,
        artistId: String,
        artistName: String,
        albumTitle: String
    ): List<PlaylistSong> = withContext(Dispatchers.IO) {

        // First, find the individual releases belonging to this album.
        val releaseGroupJson = fetchMusicBrainzJson(
            "https://musicbrainz.org/ws/2/release-group/$releaseGroupId?inc=releases&fmt=json"
        )

        val releases = releaseGroupJson.optJSONArray("releases")
            ?: return@withContext emptyList()

        if (releases.length() == 0) {
            return@withContext emptyList()
        }

        // Use the first available release edition.
        val releaseId = releases.getJSONObject(0).optString("id")

        if (releaseId.isBlank()) {
            return@withContext emptyList()
        }

        // Retrieve the recording tracklist for that release.
        val releaseJson = fetchMusicBrainzJson(
            "https://musicbrainz.org/ws/2/release/$releaseId?inc=recordings&fmt=json"
        )

        val media = releaseJson.optJSONArray("media")
            ?: return@withContext emptyList()

        val songs = mutableListOf<PlaylistSong>()

        for (i in 0 until media.length()) {
            val medium = media.getJSONObject(i)
            val tracks = medium.optJSONArray("tracks") ?: continue

            for (j in 0 until tracks.length()) {
                val track = tracks.getJSONObject(j)
                val recording = track.optJSONObject("recording")
                    ?: continue

                val recordingId = recording.optString("id")
                val title = recording.optString("title")

                if (recordingId.isBlank() || title.isBlank()) {
                    continue
                }

                songs.add(
                    PlaylistSong(
                        id = recordingId,
                        title = title,
                        artistId = artistId,
                        artistName = artistName,
                        albumId = releaseGroupId,
                        albumTitle = albumTitle,
                        position = track.optInt("position", j + 1),
                        length = track.optInt(
                            "length",
                            recording.optInt("length", 0)
                        )
                    )
                )
            }
        }

        songs
    }


    suspend fun retrieveArtists(
        searchQuery: String
    ): List<MusicBrainzArtist> = withContext(Dispatchers.IO) {

        val encodedQuery = URLEncoder.encode(searchQuery, "UTF-8")

        val request = Request.Builder()
            .url(
                "https://musicbrainz.org/ws/2/artist/?query=$encodedQuery&fmt=json&limit=50"
            )
            .header(
                "User-Agent",
                "Beatmap/1.0 (edenmarziano@gmail.com)"
            )
            .get()
            .build()



        var attempt = 0
        var responseBody = ""
        var statusCode = 0
        var retryDelay = 1000L

        while (attempt < 3) {

            val response = okHttpClient.newCall(request).execute()

            response.use {
                statusCode = it.code
                responseBody = it.body?.string().orEmpty()

                retryDelay = (
                        (it.header("Retry-After")?.toLongOrNull() ?: 1L) * 1000
                        ).coerceAtLeast(1000L)
            }

            if (statusCode != 503) {
                break
            }

            if (attempt < 2) {
                Log.w("MusicBrainz", "Server busy. Retrying...")
                delay(retryDelay)
            }

            attempt++
        }

        if (statusCode !in 200..299) {
            Log.e("MusicBrainz", "Status: $statusCode")
            Log.e("MusicBrainz", "Response: $responseBody")

            throw IOException("MusicBrainz returned HTTP $statusCode")
        }

        val artists = mutableListOf<MusicBrainzArtist>()

        val json = JSONObject(responseBody)
        val artistArray = json.getJSONArray("artists")

        Log.d("MusicBrainz", "Artists returned: ${artistArray.length()}")

        for (i in 0 until artistArray.length()) {

            val currentArtist = artistArray.getJSONObject(i)

            val id = currentArtist.getString("id")
            val name = currentArtist.getString("name")
            val country = currentArtist.optString("country", "Unknown")
            val type = currentArtist.optString("type", "Unknown")
            val score = currentArtist.optInt("score", 0)

            val tags = mutableListOf<String>()
            val tagArray = currentArtist.optJSONArray("tags")

            if (tagArray != null) {
                for (j in 0 until tagArray.length()) {
                    val tag = tagArray.getJSONObject(j).optString("name")

                    if (tag.isNotEmpty()) {
                        tags.add(tag)
                    }
                }
            }

            artists.add(
                MusicBrainzArtist(
                    id = id,
                    name = name,
                    country = country,
                    type = type,
                    score = score,
                    tags = tags
                )
            )
        }

// This is now the final expression returned by withContext
        artists

    }

}