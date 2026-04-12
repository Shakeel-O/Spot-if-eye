package com.spotifeye.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Show transient results (UpToDate / Error) via Snackbar, then clear the state.
    LaunchedEffect(state) {
        when (val s = state) {
            is UpdateUiState.UpToDate -> {
                snackbarHostState.showSnackbar("You're on the latest version.")
                viewModel.dismissResult()
            }
            is UpdateUiState.Error -> {
                snackbarHostState.showSnackbar(s.message)
                viewModel.dismissResult()
            }
            else -> Unit
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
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
                    containerColor = Background,
                    titleContentColor = TextPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SettingsRow(
                title = "App version",
                subtitle = viewModel.appVersion
            )

            HorizontalDivider(color = DividerColor, thickness = 1.dp)

            val isChecking = state is UpdateUiState.Checking
            SettingsRow(
                title = "Check for updates",
                subtitle = "Tap to check the latest GitHub release",
                trailing = {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SpotifyGreen
                        )
                    }
                },
                onClick = { if (!isChecking) viewModel.checkForUpdate() }
            )
        }
    }

    (state as? UpdateUiState.Available)?.let { available ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissResult() },
            title = { Text("Update available") },
            text = {
                Text(
                    "Version ${available.version} is available. " +
                        "Open the release page to download the APK?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(available.url))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    viewModel.dismissResult()
                }) {
                    Text("Open release", color = SpotifyGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissResult() }) {
                    Text("Later", color = TextSecondary)
                }
            },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val clickableMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickableMod)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}
