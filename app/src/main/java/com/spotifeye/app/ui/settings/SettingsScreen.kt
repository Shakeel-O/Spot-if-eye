package com.spotifeye.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spotifeye.app.BuildConfig
import com.spotifeye.app.ui.theme.*

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Settings",
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        HorizontalDivider(color = DividerColor, thickness = 1.dp)

        Spacer(modifier = Modifier.height(24.dp))

        // Version info
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "App Version",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = BuildConfig.VERSION_NAME,
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Check for updates button
        Button(
            onClick = { viewModel.checkForUpdates() },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen),
            shape = RoundedCornerShape(12.dp),
            enabled = updateState !is UpdateState.Checking
        ) {
            if (updateState is UpdateState.Checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Background,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (updateState is UpdateState.Checking) "Checking..." else "Check for updates",
                color = Background,
                fontWeight = FontWeight.Bold
            )
        }

        // Status messages
        when (updateState) {
            is UpdateState.UpToDate -> {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "You're on the latest version!",
                    color = SpotifyGreen,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UpdateState.Error -> {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Couldn't check for updates",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            else -> {}
        }
    }

    // Update available dialog
    if (updateState is UpdateState.UpdateAvailable) {
        val state = updateState as UpdateState.UpdateAvailable
        AlertDialog(
            onDismissRequest = { viewModel.dismissUpdate() },
            containerColor = SurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Update Available") },
            text = {
                Text("Version ${state.version} is available. You're currently on ${BuildConfig.VERSION_NAME}.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = state.apkUrl ?: state.releaseUrl
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        viewModel.dismissUpdate()
                    }
                ) {
                    Text(
                        text = if (state.apkUrl != null) "Download APK" else "View Release",
                        color = SpotifyGreen
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissUpdate() }) {
                    Text("Later", color = TextSecondary)
                }
            }
        )
    }
}
