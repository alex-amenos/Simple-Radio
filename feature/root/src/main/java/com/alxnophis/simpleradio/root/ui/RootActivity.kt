package com.alxnophis.simpleradio.root.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alxnophis.simpleradio.core.extensions.testTagsAsResourceIdInDebug
import com.alxnophis.simpleradio.core.ui.composable.CoreDecisionDialog
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlayerIntent
import com.alxnophis.simpleradio.root.R
import com.alxnophis.simpleradio.root.ui.composable.OfflineIndicator
import com.alxnophis.simpleradio.root.ui.composable.SystemBarsAppearance
import com.alxnophis.simpleradio.root.ui.crash.CrashReportEmail
import com.alxnophis.simpleradio.root.ui.navigation.Navigation
import com.alxnophis.simpleradio.root.ui.viewmodel.RootViewModel
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferences.ThemeOptions
import org.koin.androidx.viewmodel.ext.android.viewModel

class RootActivity : ComponentActivity() {
    private val rootViewModel: RootViewModel by viewModel()
    private var openRadioPlayerRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !rootViewModel.uiState.value.isReady }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // On recreation (theme, font scale...) getIntent() still holds the launch intent, so it must not be handled twice.
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val state by rootViewModel.uiState.collectAsStateWithLifecycle()
            val isDarkTheme =
                when (state.themeOption) {
                    ThemeOptions.SYSTEM -> isSystemInDarkTheme()
                    ThemeOptions.LIGHT -> false
                    ThemeOptions.DARK -> true
                }
            SystemBarsAppearance(isDarkTheme = isDarkTheme, isOnline = state.isOnline)
            AppTheme(darkTheme = isDarkTheme) {
                state.pendingCrashReport?.let { report ->
                    CoreDecisionDialog(
                        title = R.string.root_crash_dialog_title,
                        message = R.string.root_crash_dialog_message,
                        confirmText = R.string.root_crash_dialog_send,
                        dismissText = R.string.root_crash_dialog_dismiss,
                        onConfirm = { sendCrashReport(report) },
                        onDismiss = rootViewModel::onCrashReportHandled,
                    )
                }
                Column(
                    modifier =
                        Modifier
                            .testTagsAsResourceIdInDebug()
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface),
                ) {
                    OfflineIndicator(isOnline = state.isOnline)
                    Navigation(
                        openRadioPlayer = openRadioPlayerRequest,
                        onRadioPlayerOpened = { openRadioPlayerRequest = false },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .then(
                                    if (!state.isOnline) {
                                        Modifier.consumeWindowInsets(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                                    } else {
                                        Modifier
                                    },
                                ),
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun sendCrashReport(report: String) {
        try {
            startActivity(CrashReportEmail.from(report).toIntent())
        } catch (_: ActivityNotFoundException) {
            // No mail app installed: the report is discarded below like any other answer.
        }
        rootViewModel.onCrashReportHandled()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == RadioPlayerIntent.ACTION_OPEN_PLAYER) openRadioPlayerRequest = true
    }
}
