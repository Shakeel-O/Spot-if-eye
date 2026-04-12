package com.spotifeye.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    (state as? UpdateUiState.UpToDate)?.let { upToDate ->
        LaunchedEffect(upToDate) {
            snackbarHostState.showSnackbar("You're on the latest version (v${upToDate.currentVersion})")
            viewModel.dismiss()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface,
                    titleContentColor = TextPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionLabel("About")
            InfoRow(
                label = "Version",
                value = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"
            )
            InfoRow(
                label = "Repository",
                value = BuildConfig.GH_REPO
            )

            Spacer(Modifier.height(8.dp))

            SectionLabel("Updates")
            Button(
                onClick = viewModel::onCheckClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = state !is UpdateUiState.Checking && state !is UpdateUiState.Downloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyGreen,
                    contentColor = TextPrimary,
                    disabledContainerColor = SurfaceElevated,
                    disabledContentColor = TextMuted
                )
            ) {
                if (state is UpdateUiState.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TextPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Checking...")
                } else {
                    Text("Check for updates")
                }
            }

            (state as? UpdateUiState.Error)?.let { err ->
                ErrorRow(
                    message = err.message,
                    onRetry = viewModel::onCheckClick,
                    onDismiss = viewModel::dismiss
                )
            }
        }
    }

    when (val s = state) {
        is UpdateUiState.UpdateAvailable -> {
            UpdateAvailableDialog(
                state = s,
                onDownload = {
                    if (s.apkDownloadUrl != null && s.apkFileName != null) {
                        viewModel.onDownloadClick(s.apkDownloadUrl, s.apkFileName)
                    }
                },
                onOpenRelease = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(s.releaseUrl))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    viewModel.dismiss()
                },
                onDismiss = viewModel::dismiss
            )
        }
        is UpdateUiState.Downloading -> {
            DownloadingDialog(progress = s.progress)
        }
        is UpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = viewModel::dismiss,
                containerColor = Surface,
                title = { Text("Ready to install", color = TextPrimary) },
                text = {
                    Text(
                        "The update has been downloaded. Tap Install to launch the Android installer.",
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.onInstallClick(s.file) }) {
                        Text("Install", color = SpotifyGreen)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismiss) {
                        Text("Later", color = TextSecondary)
                    }
                }
            )
        }
        else -> {}
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = TextMuted,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(2.dp))
        Text(value, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ErrorRow(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated, MaterialTheme.shapes.medium)
            .padding(16.dp)
    ) {
        Text("Update check failed", color = TextPrimary, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(message, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onRetry) {
                Text("Retry", color = SpotifyGreen)
            }
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    state: UpdateUiState.UpdateAvailable,
    onDownload: () -> Unit,
    onOpenRelease: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasDirectDownload = state.apkDownloadUrl != null && state.apkFileName != null
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text("Update available", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "v${state.latestVersion} is available.",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "You're on v${state.currentVersion}.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                if (!state.releaseNotes.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        state.releaseNotes.take(500),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = if (hasDirectDownload) onDownload else onOpenRelease) {
                Text(
                    if (hasDirectDownload) "Download" else "Open release",
                    color = SpotifyGreen
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Later", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun DownloadingDialog(progress: Float) {
    AlertDialog(
        onDismissRequest = { /* no-op — download in progress */ },
        containerColor = Surface,
        title = { Text("Downloading update", color = TextPrimary) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                if (progress < 0f) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = SpotifyGreen,
                        trackColor = SurfaceElevated
                    )
                    Text("Downloading...", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                } else {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = SpotifyGreen,
                        trackColor = SurfaceElevated
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {}
    )
}
