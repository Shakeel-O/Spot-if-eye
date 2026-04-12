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
import androidx.core.content.FileProvider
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

    // Trigger install when APK is ready
    if (updateState is UpdateState.ReadyToInstall) {
        val file = (updateState as UpdateState.ReadyToInstall).apkFile
        LaunchedEffect(file) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            viewModel.dismissUpdate()
        }
    }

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
            enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading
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

    // Update available / downloading dialog
    when (val state = updateState) {
        is UpdateState.UpdateAvailable -> {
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
                    if (state.apkUrl != null) {
                        TextButton(
                            onClick = { viewModel.downloadAndInstall(state.apkUrl) }
                        ) {
                            Text("Download & Install", color = SpotifyGreen)
                        }
                    } else {
                        TextButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(state.releaseUrl))
                                )
                                viewModel.dismissUpdate()
                            }
                        ) {
                            Text("View Release", color = SpotifyGreen)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissUpdate() }) {
                        Text("Later", color = TextSecondary)
                    }
                }
            )
        }
        is UpdateState.Downloading -> {
            AlertDialog(
                onDismissRequest = { },
                containerColor = SurfaceElevated,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = { Text("Downloading Update") },
                text = {
                    Column {
                        Text(
                            "Downloading... ${state.progress}%",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { state.progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = SpotifyGreen,
                            trackColor = DividerColor
                        )
                    }
                },
                confirmButton = {}
            )
        }
        else -> {}
    }
}
