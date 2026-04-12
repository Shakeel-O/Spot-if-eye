package com.spotifeye.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.hilt.navigation.compose.hiltViewModel
import com.spotifeye.app.auth.AuthManager
import com.spotifeye.app.ui.login.LoginScreen
import com.spotifeye.app.ui.main.MainScreen
import com.spotifeye.app.ui.main.MainViewModel
import com.spotifeye.app.ui.settings.SettingsScreen
import com.spotifeye.app.ui.theme.SpotIfEyeTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authManager: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle auth redirect if app was launched via deep link
        intent?.data?.let { handleAuthUri(it) }

        setContent {
            SpotIfEyeTheme {
                val isAuthenticated by authManager.isAuthenticated.collectAsState()

                AnimatedContent(
                    targetState = isAuthenticated,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "auth_transition",
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                ) { authenticated ->
                    if (authenticated) {
                        // Share a single MainViewModel between MainScreen and the Settings overlay
                        // so toggling the gear icon survives recomposition and doesn't spawn a new VM.
                        val mainVm: MainViewModel = hiltViewModel()
                        val showSettings by mainVm.showSettings.collectAsState()
                        AnimatedContent(
                            targetState = showSettings,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "settings_transition"
                        ) { inSettings ->
                            if (inSettings) {
                                SettingsScreen(onBack = mainVm::closeSettings)
                            } else {
                                MainScreen(viewModel = mainVm)
                            }
                        }
                    } else {
                        LoginScreen(onConnectClick = ::startSpotifyAuth)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let { handleAuthUri(it) }
    }

    private fun startSpotifyAuth() {
        val authUri = authManager.buildAuthorizationUrl()
        val customTabsIntent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(this, authUri)
    }

    private fun handleAuthUri(uri: Uri) {
        if (uri.scheme == "spotifeye" && uri.host == "callback") {
            lifecycleScope.launch {
                authManager.handleAuthRedirect(uri)
            }
        }
    }
}
