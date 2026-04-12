package com.spotifeye.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.spotifeye.app.auth.AuthManager
import com.spotifeye.app.ui.login.LoginScreen
import com.spotifeye.app.ui.main.MainScreen
import com.spotifeye.app.ui.settings.SettingsScreen
import com.spotifeye.app.ui.theme.SpotIfEyeTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class Screen { Login, Main, Settings }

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
                var showSettings by rememberSaveable { mutableStateOf(false) }

                // Make sure the Settings flag drops when we log out so login always wins.
                LaunchedEffect(isAuthenticated) {
                    if (!isAuthenticated) showSettings = false
                }

                val target = when {
                    !isAuthenticated -> Screen.Login
                    showSettings -> Screen.Settings
                    else -> Screen.Main
                }

                AnimatedContent(
                    targetState = target,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "screen_transition",
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                ) { screen ->
                    when (screen) {
                        Screen.Login -> LoginScreen(onConnectClick = ::startSpotifyAuth)
                        Screen.Main -> MainScreen(onOpenSettings = { showSettings = true })
                        Screen.Settings -> {
                            BackHandler { showSettings = false }
                            SettingsScreen(onBack = { showSettings = false })
                        }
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
