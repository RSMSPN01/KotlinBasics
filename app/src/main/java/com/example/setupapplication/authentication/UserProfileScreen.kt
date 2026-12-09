package com.example.setupapplication.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun UserProfileScreen(
    viewModel: UserProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Load the profile when this screen first enters composition.
    //It will only launch the viewmodel once
//    LaunchedEffect(viewModel) {
//        viewModel.loadUserProfile()
//    }
    // Instead we need something that keep tracks when the composition is created and stopped
    DisposableEffect(viewModel) {
        viewModel.observeUserBookings()
        onDispose {
            viewModel.stopObservingBookings()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        when {
            uiState.isLoading -> {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Loading profile...")
            }

            uiState.error != null -> {
                Text(
                    text = uiState.error!!,
                    color = MaterialTheme.colorScheme.error
                )

                Button(onClick = { viewModel.loadUserProfile() }) {
                    Text("Try Again")
                }
            }

            uiState.profile != null -> {
                Text(
                    text = "Welcome, ${uiState.profile!!.name}",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text("Phone: ${uiState.profile!!.phoneNumber}")
                Text("City: ${uiState.profile!!.city}")
            }

            else -> {
                Text("No profile information available.")
            }
        }
        Button(
            onClick = {
                viewModel.createNewUser()
            }
        ) {
            if (uiState.isLoading) CircularProgressIndicator()
            Text("Update Profile")
        }
        Spacer(Modifier.height(16.dp))

        var showBookings by remember { mutableStateOf(false) }

        if (showBookings) {
            BookingScreenUi(viewModel)
        } else {
            Button(
                onClick = {
                    showBookings = true
                }
            ) {
                Text(text = "Show Bookings")
            }
        }
    }
}