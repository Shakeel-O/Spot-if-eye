package com.spotifeye.app.ui.settings

import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spotifeye.app.data.repository.UpdateResult
import com.spotifeye.app.ui.theme.Background
import com.spotifeye.app.ui.theme.DividerColor
import com.spotifeye.app.ui.theme.SpotifyGreen
import com.spotifeye.app.ui.theme.Surface
import com.spotifeye.app.ui.theme.TextPrimary
import com.spotifeye.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Background,
                    titleContentColor = TextPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Version row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Surface)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Version", color = TextPrimary)
                Text(viewModel.versionName, color = TextSecondary)
            }

            Box(modifier = Modifier.size(16.dp))

            Button(
                onClick = { viewModel.checkForUpdates() },
                enabled = state !is UpdateCheckState.Checking,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyGreen,
                    contentColor = Color.Black
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state is UpdateCheckState.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.Black,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Check for updates")
                }
            }

            Box(modifier = Modifier.size(12.dp))

            // Inline status (everything except Available, which uses a dialog)
            when (val current = state) {
                is UpdateCheckState.Result -> when (val r = current.result) {
                    is UpdateResult.UpToDate -> InlineStatus(
                        "You're on the latest version.",
                        TextSecondary
                    )
                    is UpdateResult.NotConfigured -> InlineStatus(
                        "Update checking isn't configured for this build.",
                        TextSecondary
                    )
                    is UpdateResult.Error -> InlineStatus(
                        "Couldn't check for updates: ${r.message}",
                        Color(0xFFEF6A6A)
                    )
                    is UpdateResult.Available -> Unit // handled by dialog below
                }
                else -> Unit
            }
        }

        val currentState = state
        if (currentState is UpdateCheckState.Result && currentState.result is UpdateResult.Available) {
            val available = currentState.result
            AlertDialog(
                onDismissRequest = { viewModel.dismissResult() },
                containerColor = Surface,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = { Text("Update available") },
                text = {
                    Text("A newer version (${available.latestVersion}) is available. You're currently on ${viewModel.versionName}.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        val intent = CustomTabsIntent.Builder()
                            .setShowTitle(true)
                            .build()
                        intent.launchUrl(context, available.releaseUrl.toUri())
                        viewModel.dismissResult()
                    }) {
                        Text("View release", color = SpotifyGreen)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissResult() }) {
                        Text("Later", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun InlineStatus(message: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface)
            .padding(16.dp)
    ) {
        Text(message, color = color)
    }
}
