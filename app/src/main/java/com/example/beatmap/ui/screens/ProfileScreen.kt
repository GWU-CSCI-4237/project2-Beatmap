package com.example.beatmap.ui.screens


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.beatmap.data.firebase.FirebaseManager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.stringResource
import com.example.beatmap.R


private val Background = Color(0xFF17151B)
private val CardColor = Color(0xFF302B3A)
private val Orange = Color(0xFFE89A50)
private val Purple = Color(0xFFB99AE8)
private val White = Color(0xFFF7F3EF)
private val Gray = Color(0xFFAAA5B5)

@Composable
fun ProfileScreen(
    firebaseManager: FirebaseManager,
    onLogoutClick: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    val defaultProfileName = stringResource(R.string.profile_default_name)
    val profileLoadError = stringResource(R.string.profile_load_error)
    val profileUpdateSuccess = stringResource(R.string.profile_update_success)
    val profileUpdateError = stringResource(R.string.profile_update_error)
    val profileEmptyName = stringResource(R.string.profile_empty_name)

    // LOAD PROFILE INFORMATION
    LaunchedEffect(Unit) {
        email = firebaseManager.getProfileEmail() ?: ""

        firebaseManager.getProfileName()
            .addOnSuccessListener { snapshot ->
                name = snapshot.getValue(String::class.java)
                    ?: defaultProfileName
                isLoading = false
            }
            .addOnFailureListener {
                name = defaultProfileName
                isLoading = false
                message = profileLoadError
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Spacer(modifier = Modifier.height(28.dp))

        // HEADER
        Text(
            text = stringResource(R.string.profile_your_profile),
            color = Orange,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.profile_headline),
            color = White,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1).sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // PROFILE IDENTITY
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .background(Purple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.firstOrNull()?.uppercase() ?: "B",
                    color = Background,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (isLoading) {
                CircularProgressIndicator(
                    color = Orange,
                    strokeWidth = 3.dp
                )
            } else {
                Text(
                    text = name,
                    color = White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = email,
                color = Gray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = Purple.copy(alpha = 0.15f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_member),
                    color = Purple,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(
                        horizontal = 15.dp,
                        vertical = 9.dp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(34.dp))

        // ACCOUNT INFORMATION CARD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    CardColor,
                    RoundedCornerShape(24.dp)
                )
                .padding(22.dp)
        ) {
            Text(
                text = stringResource(R.string.profile_account_information),
                color = Orange,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.profile_display_name),
                color = Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (isEditing) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        focusedBorderColor = Purple,
                        unfocusedBorderColor = Gray,
                        cursorColor = Orange,
                        focusedContainerColor = Background.copy(alpha = 0.4f),
                        unfocusedContainerColor = Background.copy(alpha = 0.4f)
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            firebaseManager.updateProfileName(name.trim())
                                .addOnSuccessListener {
                                    name = name.trim()
                                    isEditing = false
                                    message = profileUpdateSuccess
                                }
                                .addOnFailureListener {
                                    message = profileUpdateError
                                }
                        } else {
                            message = profileEmptyName
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange,
                        contentColor = Background
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_save_changes),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = {
                        isEditing = false
                        message = null
                        firebaseManager.getProfileName()
                            .addOnSuccessListener { snapshot ->
                                name = snapshot.getValue(String::class.java)
                                    ?: defaultProfileName
                            }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.profile_cancel),
                        color = Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = name,
                    color = White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = {
                        isEditing = true
                        message = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Purple
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Purple.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.profile_edit),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider(
                color = Gray.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.profile_email_address),
                color = Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = email,
                color = White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }


        // STATUS MESSAGE
        message?.let {
            Text(
                text = it,
                color = Orange,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }


        // LOG OUT
        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color(0xFFE99AAB)
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                Color(0xFF80505D)
            )
        ) {
            Text(
                text = stringResource(R.string.profile_logout),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
