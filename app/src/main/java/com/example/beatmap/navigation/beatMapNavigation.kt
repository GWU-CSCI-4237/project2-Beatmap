
package com.example.beatmap.navigation

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.beatmap.ui.screens.ProfileScreen
import com.example.beatmap.data.firebase.FirebaseManager
import com.example.beatmap.data.model.MusicBrainzArtist
import com.example.beatmap.ui.screens.ArtistDetailsScreen
import com.example.beatmap.ui.screens.LoginScreen
import com.example.beatmap.ui.screens.SignUpScreen
import com.example.beatmap.ui.screens.HomeScreen
import com.example.beatmap.ui.screens.LibraryScreen
import com.example.beatmap.ui.screens.PlaylistDetailsScreen

@Composable
fun BeatmapNavigation() {

    val navController = rememberNavController()
    val firebaseManager = remember { FirebaseManager() }
    val context = LocalContext.current

    fun navigateToHome() {
        navController.navigate("home") {
            popUpTo("login") {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (firebaseManager.isUserLoggedIn()) {
            "home"
        } else {
            "login"
        }
    ) {

        // LOGIN SCREEN
        composable("login") {
            LoginScreen(
                onLoginClick = { email, password ->

                    firebaseManager.loginUser(email, password)
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {
                                navigateToHome()
                            } else {
                                Toast.makeText(
                                    context,
                                    task.exception?.localizedMessage
                                        ?: "Login failed. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                },
                onSignUpClick = {
                    navController.navigate("signup")
                }
            )
        }

        // SIGN UP SCREEN
        composable("signup") {
            SignUpScreen(
                onSignUpClick = { name, email, password ->

                    firebaseManager.registerUser(email, password)
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {

                                // Save the user's name in Realtime Database
                                firebaseManager.getUserReference()
                                    .child("profile")
                                    .child("name")
                                    .setValue(name)
                                    .addOnCompleteListener { saveTask ->

                                        if (!saveTask.isSuccessful) {
                                            Toast.makeText(
                                                context,
                                                "Account created, but profile name could not be saved.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }

                                        navigateToHome()
                                    }

                            } else {
                                Toast.makeText(
                                    context,
                                    task.exception?.localizedMessage
                                        ?: "Account creation failed.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                },
                onLoginClick = {
                    navController.navigate("login") {
                        popUpTo("signup") {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }

        // COMBINED HOME AND EXPLORE SCREEN
        composable("home") {
            MainScreenShell(
                navController = navController,
                currentRoute = "home"
            ) {
                HomeScreen(
                    onArtistClick = { artist ->

                        val tags = artist.tags.joinToString("|||")

                        navController.navigate(
                            "artist/${Uri.encode(artist.id)}" +
                                    "?name=${Uri.encode(artist.name)}" +
                                    "&country=${Uri.encode(artist.country)}" +
                                    "&artistType=${Uri.encode(artist.type)}" +
                                    "&score=${artist.score}" +
                                    "&tags=${Uri.encode(tags)}"
                        )
                    }
                )
            }
        }

        // ARTIST DETAILS SCREEN
        composable(
            route = "artist/{id}?name={name}&country={country}&artistType={artistType}&score={score}&tags={tags}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.StringType
                },
                navArgument("name") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("country") {
                    type = NavType.StringType
                    defaultValue = "Unknown"
                },
                navArgument("artistType") {
                    type = NavType.StringType
                    defaultValue = "Unknown"
                },
                navArgument("score") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("tags") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->

            val args = backStackEntry.arguments!!

            val artist = MusicBrainzArtist(
                id = args.getString("id") ?: "",
                name = args.getString("name") ?: "",
                country = args.getString("country") ?: "Unknown",
                type = args.getString("artistType") ?: "Unknown",
                score = args.getInt("score"),
                tags = args.getString("tags")
                    ?.split("|||")
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()
            )

            MainScreenShell(
                navController = navController,
                currentRoute = "home"
            ) {
                ArtistDetailsScreen(
                    artist = artist,
                    firebaseManager = firebaseManager,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }


        // LIBRARY SCREEN
        composable("library") {
            MainScreenShell(
                navController = navController,
                currentRoute = "library"
            ) {
                LibraryScreen(
                    firebaseManager = firebaseManager,
                    onPlaylistClick = { playlist ->
                        navController.navigate(
                            "playlist/${Uri.encode(playlist.id)}" +
                                    "?name=${Uri.encode(playlist.name)}"
                        )
                    }
                )
            }
        }

// PLAYLIST DETAILS SCREEN
        composable(
            route = "playlist/{playlistId}?name={name}",
            arguments = listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
                navArgument("name") {
                    type = NavType.StringType
                    defaultValue = "My Playlist"
                }
            )
        ) { backStackEntry ->

            val playlistId =
                backStackEntry.arguments?.getString("playlistId") ?: ""

            val playlistName =
                backStackEntry.arguments?.getString("name") ?: "My Playlist"

            MainScreenShell(
                navController = navController,
                currentRoute = "library"
            ) {
                PlaylistDetailsScreen(
                    playlistId = playlistId,
                    playlistName = playlistName,
                    firebaseManager = firebaseManager,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // PROFILE SCREEN
        composable("profile") {
            MainScreenShell(
                navController = navController,
                currentRoute = "profile"
            ) {
                ProfileScreen(
                    firebaseManager = firebaseManager,
                    onLogoutClick = {
                        firebaseManager.logoutUser()

                        navController.navigate("login") {
                            popUpTo("home") {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun MainScreenShell(
    navController: NavHostController,
    currentRoute: String,
    content: @Composable () -> Unit
) {
    Scaffold(
        bottomBar = {
            NavigationBar {

                val tabs = listOf(
                    "home" to "Home",
                    "library" to "Library",
                    "profile" to "Profile"
                )

                tabs.forEach { (route, label) ->

                    NavigationBarItem(
                        selected = currentRoute == route,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo("home") {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(
                                when (route) {
                                    "home" -> "⌂"
                                    "library" -> "♫"
                                    else -> "●"
                                }
                            )
                        },
                        label = {
                            Text(label)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content()
        }
    }
}

@Composable
fun PlaceholderScreen(
    title: String,
    onLogoutClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )

        if (onLogoutClick != null) {
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onLogoutClick
            ) {
                Text("Log Out")
            }
        }
    }
}