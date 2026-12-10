package com.gabrielifrim.signet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import com.gabrielifrim.signet.ui.HomeScreen
import com.gabrielifrim.signet.ui.PageThemesSheet
import com.gabrielifrim.signet.ui.ReaderScreen
import com.gabrielifrim.signet.ui.SettingsSheet
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: SignetViewModel by viewModels()

    private val openPdfLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.openUri(
                uri = uri,
                dpi = resources.displayMetrics.densityDpi,
                takePersistablePermission = true,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Hygiène d'affichage (audit 01 § 2.2) : aucun mode sombre forcé ni surcharge de luminosité
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        val appVersionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        }.getOrDefault("")

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val recentPositions by viewModel.recentPositions.collectAsStateWithLifecycle()
            val readerState by viewModel.readerState.collectAsStateWithLifecycle()
            val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
            val showMissingNotice by viewModel.homeNoticeMissingFile.collectAsStateWithLifecycle()

            val isDark = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            SignetTheme(
                themeMode = settings.themeMode,
                ambiance = settings.ambianceMode,
                hapticsEnabled = settings.hapticsEnabled,
            ) {
                BackHandler(enabled = activeSheet != ActiveSheet.NONE || readerState != ReaderUiState.Idle) {
                    when {
                        activeSheet != ActiveSheet.NONE -> viewModel.dismissSheet()
                        readerState != ReaderUiState.Idle -> viewModel.closeDocumentToHome()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (readerState == ReaderUiState.Idle) {
                        HomeScreen(
                            recentPositions = recentPositions,
                            showMissingFileNotice = showMissingNotice,
                            onOpenPdfClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                            onOpenRecentClick = { pos ->
                                viewModel.openUri(
                                    uri = pos.uriString.toUri(),
                                    dpi = resources.displayMetrics.densityDpi,
                                    takePersistablePermission = false,
                                    fromRecent = true,
                                )
                            },
                            onOpenSettingsClick = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                        )
                    } else {
                        ReaderScreen(
                            state = readerState,
                            tileCache = viewModel.tileCache,
                            onBackClick = { viewModel.closeDocumentToHome() },
                            onOpenAnotherPdf = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                            onGoToPage = { viewModel.goToPage(it) },
                            onViewportChanged = { z, nx, ny -> viewModel.onViewportChanged(z, nx, ny) },
                            onConsumeRestoredHint = { viewModel.consumeRestoredHint() },
                            onToggleBars = { viewModel.toggleBars() },
                            onOpenPageThemes = { viewModel.openSheet(ActiveSheet.PAGE_THEMES) },
                            onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                        )
                    }

                    when (activeSheet) {
                        ActiveSheet.NONE -> Unit
                        ActiveSheet.PAGE_THEMES -> {
                            val currentPageTheme = (readerState as? ReaderUiState.Ready)?.pageTheme
                                ?: settings.defaultPageTheme
                            PageThemesSheet(
                                currentTheme = currentPageTheme,
                                onSelectTheme = {
                                    viewModel.setPageTheme(it)
                                    viewModel.dismissSheet()
                                },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                        ActiveSheet.SETTINGS -> {
                            SettingsSheet(
                                settings = settings,
                                versionName = appVersionName,
                                onSelectThemeMode = { viewModel.setThemeMode(it) },
                                onSelectAmbiance = { viewModel.setAmbianceMode(it) },
                                onSelectHaptics = { viewModel.setHapticsEnabled(it) },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStop() {
        viewModel.flushPosition()
        super.onStop()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            viewModel.openUri(
                uri = uri,
                dpi = resources.displayMetrics.densityDpi,
                takePersistablePermission = false,
            )
        }
    }
}
