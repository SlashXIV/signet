package com.gabrielifrim.signet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.ScanEnhancement
import com.gabrielifrim.signet.core.ui.motion.AmbianceMode
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import com.gabrielifrim.signet.ui.BookmarksSheet
import com.gabrielifrim.signet.ui.CropSheet
import com.gabrielifrim.signet.ui.ExternalLinkConfirmSheet
import com.gabrielifrim.signet.ui.HomeScreen
import com.gabrielifrim.signet.ui.ImagesToPdfScreen
import com.gabrielifrim.signet.ui.JumpToPageSheet
import com.gabrielifrim.signet.ui.OutlineSheet
import com.gabrielifrim.signet.ui.PageThemesSheet
import com.gabrielifrim.signet.ui.PdfToolboxScreen
import com.gabrielifrim.signet.ui.ReaderScreen
import com.gabrielifrim.signet.ui.ReflowReaderView
import com.gabrielifrim.signet.ui.SettingsSheet
import com.gabrielifrim.signet.ui.ThumbnailsOverlay
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: SignetViewModel by viewModels()
    private var pendingSaveAsFile: File? = null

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

    private val openImagesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPendingImages(uris)
        }
    }

    private val savePdfAsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { destUri: Uri? ->
        val src = pendingSaveAsFile
        pendingSaveAsFile = null
        if (destUri != null && src != null) {
            val ok = PdfSystemActions.copyLocalFileToSafUri(this, src, destUri)
            if (ok) {
                Toast.makeText(this, getString(R.string.toolbox_saved_toast), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Hygiène d'affichage (audit 01 § 2.2) : aucun mode sombre forcé
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }

        if (savedInstanceState == null) {
            val handledExternal = handleIncomingIntent(intent)
            if (!handledExternal) {
                viewModel.restoreTabsOnLaunch(resources.displayMetrics.densityDpi)
            }
        }

        val appVersionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        }.getOrDefault("")

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val homeTab by viewModel.homeTab.collectAsStateWithLifecycle()
            val recentPositions by viewModel.recentPositions.collectAsStateWithLifecycle()
            val favoritePositions by viewModel.favoritePositions.collectAsStateWithLifecycle()
            val openTabs by viewModel.openTabs.collectAsStateWithLifecycle()
            val readerState by viewModel.readerState.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
            val showMissingNotice by viewModel.homeNoticeMissingFile.collectAsStateWithLifecycle()
            val toolboxState by viewModel.toolboxState.collectAsStateWithLifecycle()
            val exports by viewModel.exports.collectAsStateWithLifecycle()
            val pendingImages by viewModel.pendingImages.collectAsStateWithLifecycle()

            val isDark = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            // Barre d'état et de navigation adaptées au thème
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

            // Garder l'écran allumé en lecture + curseur de luminosité optionnel
            val isReading = readerState is ReaderUiState.Ready
            LaunchedEffect(isReading, settings.keepScreenOn, settings.manualBrightness) {
                if (isReading && settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                val targetBrightness = if (isReading && settings.manualBrightness != null) {
                    settings.manualBrightness!!
                } else {
                    WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                if (window.attributes.screenBrightness != targetBrightness) {
                    window.attributes = window.attributes.apply {
                        screenBrightness = targetBrightness
                    }
                }
            }

            val bookmarkedPageSet = remember(bookmarks) {
                bookmarks.mapTo(HashSet()) { it.pageIndex }
            }

            SignetTheme(
                themeMode = settings.themeMode,
                ambiance = if (settings.expressiveMotion) AmbianceMode.EXPRESSIVE else AmbianceMode.SUBTLE,
                hapticsEnabled = settings.hapticsEnabled,
            ) {
                val ready = readerState as? ReaderUiState.Ready
                BackHandler(
                    enabled = ready?.pendingExternalUrl != null ||
                        activeSheet != ActiveSheet.NONE ||
                        ready?.reflowEnabled == true ||
                        ready?.search?.isActive == true ||
                        ready?.textSelection != null ||
                        readerState != ReaderUiState.Idle,
                ) {
                    when {
                        ready?.pendingExternalUrl != null -> viewModel.dismissExternalLink()
                        activeSheet != ActiveSheet.NONE -> viewModel.dismissSheet()
                        ready?.reflowEnabled == true -> viewModel.toggleReflow()
                        ready?.textSelection != null -> viewModel.setTextSelection(null)
                        ready?.search?.isActive == true -> viewModel.closeSearch()
                        readerState != ReaderUiState.Idle -> viewModel.closeDocumentToHome()
                    }
                }

                val currentDpi = resources.displayMetrics.densityDpi

                Box(modifier = Modifier.fillMaxSize()) {
                    if (activeSheet == ActiveSheet.IMAGES_TO_PDF) {
                        ImagesToPdfScreen(
                            items = pendingImages,
                            executionState = toolboxState,
                            onAddImagesClick = { openImagesLauncher.launch(arrayOf("image/*")) },
                            onMoveUp = { idx -> viewModel.movePendingImage(idx, idx - 1) },
                            onMoveDown = { idx -> viewModel.movePendingImage(idx, idx + 1) },
                            onRemove = { idx -> viewModel.removePendingImage(idx) },
                            onCreatePdf = { viewModel.runCreatePdfFromImages() },
                            onCancelRunning = { viewModel.cancelToolboxJob() },
                            onOpenResultPdf = { file -> viewModel.openExportedPdf(file, currentDpi) },
                            onSaveResultPdfAs = { file ->
                                pendingSaveAsFile = file
                                savePdfAsLauncher.launch(file.name)
                            },
                            onShareResultPdf = { file ->
                                PdfSystemActions.shareLocalFile(
                                    context = this@MainActivity,
                                    file = file,
                                    mimeType = "application/pdf",
                                    chooserTitle = getString(R.string.reader_share),
                                )
                            },
                            onBack = { viewModel.dismissSheet() },
                        )
                    } else if (activeSheet == ActiveSheet.TOOLBOX && ready != null) {
                        PdfToolboxScreen(
                            displayName = ready.displayName,
                            pageCount = ready.pageCount,
                            currentPageIndex = ready.currentPageIndex,
                            executionState = toolboxState,
                            onRunExtract = { pages -> viewModel.runExtractPages(pages) },
                            onRunDelete = { pages -> viewModel.runDeletePages(pages) },
                            onRunSplit = { parts -> viewModel.runSplitPages(parts) },
                            onRunExportImages = { pages, fmt -> viewModel.runExportPagesAsImages(pages, fmt) },
                            onRunOrganize = { order, rotated, turns -> viewModel.runOrganize(order, rotated, turns) },
                            onRunMerge = { uris -> viewModel.runMerge(uris) },
                            onRunSign = { page, strokes -> viewModel.runSign(page, strokes) },
                            exports = exports,
                            isExportOpenInTab = { viewModel.isExportOpenInTab(it) },
                            onRefreshExports = { viewModel.refreshExports() },
                            onDeleteExport = { viewModel.deleteExport(it) },
                            onCancelRunning = { viewModel.cancelToolboxJob() },
                            onOpenResultPdf = { file -> viewModel.openExportedPdf(file, currentDpi) },
                            onSaveResultPdfAs = { file ->
                                pendingSaveAsFile = file
                                savePdfAsLauncher.launch(file.name)
                            },
                            onShareResultPdf = { file ->
                                PdfSystemActions.shareLocalFile(
                                    context = this@MainActivity,
                                    file = file,
                                    mimeType = "application/pdf",
                                    chooserTitle = getString(R.string.reader_share),
                                )
                            },
                            onShareResultImages = { files, fmt ->
                                PdfSystemActions.shareLocalFiles(
                                    context = this@MainActivity,
                                    files = files,
                                    mimeType = fmt.mimeType,
                                    chooserTitle = getString(R.string.toolbox_share_result),
                                )
                            },
                            onBack = { viewModel.dismissSheet() },
                        )
                    } else if (readerState == ReaderUiState.Idle) {
                        HomeScreen(
                            activeTab = homeTab,
                            recentPositions = recentPositions,
                            favoritePositions = favoritePositions,
                            openTabsCount = openTabs.size,
                            showMissingFileNotice = showMissingNotice,
                            onSelectTab = { viewModel.setHomeTab(it) },
                            onOpenPdfClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                            onOpenImagesToPdfClick = { viewModel.openImagesToPdf() },
                            onResumeOpenTabs = { viewModel.resumeOpenTabs(currentDpi) },
                            onOpenRecentClick = { pos ->
                                viewModel.openUri(
                                    uri = pos.uriString.toUri(),
                                    dpi = currentDpi,
                                    takePersistablePermission = false,
                                    fromRecent = true,
                                )
                            },
                            onToggleFavorite = { pos ->
                                viewModel.toggleFavorite(pos.documentKey, !pos.isFavorite)
                            },
                            onOpenSettingsClick = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                        )
                    } else if (activeSheet == ActiveSheet.THUMBNAILS && ready != null) {
                        ThumbnailsOverlay(
                            documentKey = ready.documentKey,
                            session = ready.session,
                            thumbnailCache = viewModel.thumbnailDiskCache,
                            pageCount = ready.pageCount,
                            pageSizes = ready.pageSizesPx,
                            currentPageIndex = ready.currentPageIndex,
                            bookmarkedPages = bookmarkedPageSet,
                            onSelectPage = { page -> viewModel.navigateToPage(page, recordJumpHistory = true) },
                            onOpenJumpToPage = { viewModel.openSheet(ActiveSheet.JUMP_TO_PAGE) },
                            onDismiss = { viewModel.dismissSheet() },
                        )
                    } else if (ready != null && ready.reflowEnabled) {
                        ReflowReaderView(
                            documentKey = ready.documentKey,
                            displayName = ready.displayName,
                            session = ready.session,
                            currentPageIndex = ready.currentPageIndex,
                            pageCount = ready.pageCount,
                            pageTheme = ready.pageTheme,
                            reflowFontScalePercent = settings.reflowFontScalePercent,
                            onChangeReflowScale = { pct -> viewModel.setReflowFontScalePercent(pct) },
                            onNavigateToPage = { page -> viewModel.navigateToPage(page, recordJumpHistory = false) },
                            onOpenPageThemes = { viewModel.openSheet(ActiveSheet.PAGE_THEMES) },
                            onExitReflow = { viewModel.toggleReflow() },
                        )
                    } else {
                        ReaderScreen(
                            state = readerState,
                            openTabs = openTabs,
                            preservePhotosInDark = settings.preservePhotosInDark,
                            tileCache = viewModel.tileCache,
                            thumbnailCache = viewModel.thumbnailDiskCache,
                            bookmarkedPages = bookmarkedPageSet,
                            onBackClick = { viewModel.closeDocumentToHome() },
                            onOpenAnotherPdf = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                            onSelectTab = { docKey -> viewModel.selectTab(docKey, currentDpi) },
                            onCloseTab = { docKey -> viewModel.closeTab(docKey, currentDpi) },
                            onSubmitPassword = { pwd -> viewModel.submitPassword(pwd) },
                            onNavigateToPage = { page, record -> viewModel.navigateToPage(page, record) },
                            onPopJumpHistory = { viewModel.popJumpHistory() },
                            onViewportChanged = { pIdx, z, nx, ny ->
                                viewModel.onViewportChanged(pIdx, z, nx, ny)
                            },
                            onConsumeRestoredHint = { viewModel.consumeRestoredHint() },
                            onToggleBars = { viewModel.toggleBars() },
                            onOpenCropSheet = { viewModel.openSheet(ActiveSheet.CROP) },
                            onToggleHorizontalLock = { viewModel.toggleHorizontalLock() },
                            onToggleReflow = { viewModel.toggleReflow() },
                            onRequestPhotoRegions = { pageIdx -> viewModel.ensurePhotoRegionsLoaded(pageIdx) },
                            onOpenOutline = { viewModel.openSheet(ActiveSheet.OUTLINE) },
                            onOpenBookmarks = { viewModel.openSheet(ActiveSheet.BOOKMARKS) },
                            onOpenThumbnails = { viewModel.openSheet(ActiveSheet.THUMBNAILS) },
                            onOpenJumpToPage = { viewModel.openSheet(ActiveSheet.JUMP_TO_PAGE) },
                            onOpenPageThemes = { viewModel.openSheet(ActiveSheet.PAGE_THEMES) },
                            onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                            onOpenSearch = { viewModel.openSearch() },
                            onCloseSearch = { viewModel.closeSearch() },
                            onSearchQueryChange = { q -> viewModel.updateSearchQuery(q) },
                            onSelectSearchMatch = { idx -> viewModel.selectSearchMatch(idx) },
                            onSetTextSelection = { sel -> viewModel.setTextSelection(sel) },
                            onCopyText = { txt ->
                                PdfSystemActions.copyToClipboard(
                                    context = this@MainActivity,
                                    label = getString(R.string.app_name),
                                    text = txt,
                                )
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.selection_copied),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onRequestExternalLink = { url -> viewModel.requestExternalLink(url) },
                        )
                    }

                    // Feuilles et écrans superposés
                    when (activeSheet) {
                        ActiveSheet.NONE,
                        ActiveSheet.THUMBNAILS,
                        ActiveSheet.TOOLBOX,
                        ActiveSheet.IMAGES_TO_PDF,
                        -> Unit
                        ActiveSheet.OUTLINE -> if (ready != null) {
                            OutlineSheet(
                                outline = ready.outline,
                                currentPageIndex = ready.currentPageIndex,
                                onSelectPage = { page -> viewModel.navigateToPage(page, recordJumpHistory = true) },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                        ActiveSheet.BOOKMARKS -> if (ready != null) {
                            val defaultLabel = getString(R.string.bookmarks_default_label, ready.currentPageIndex + 1)
                            BookmarksSheet(
                                bookmarks = bookmarks,
                                currentPageIndex = ready.currentPageIndex,
                                onToggleCurrentPage = { viewModel.toggleCurrentPageBookmark(defaultLabel) },
                                onSelectBookmark = { page -> viewModel.navigateToPage(page, recordJumpHistory = true) },
                                onDeleteBookmark = { id -> viewModel.deleteBookmark(id) },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                        ActiveSheet.JUMP_TO_PAGE -> if (ready != null) {
                            JumpToPageSheet(
                                currentPageIndex = ready.currentPageIndex,
                                pageCount = ready.pageCount,
                                onJump = { page -> viewModel.navigateToPage(page, recordJumpHistory = true) },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                        ActiveSheet.CROP -> if (ready != null) {
                            CropSheet(
                                cropMode = ready.cropMode,
                                manualCrop = ready.evenOddCropState.manualMargins,
                                onSelectCropMode = { mode -> viewModel.setCropMode(mode) },
                                onChangeManualCrop = { margins -> viewModel.updateManualCrop(margins) },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                        ActiveSheet.PAGE_THEMES -> {
                            val currentPageTheme = ready?.pageTheme ?: settings.defaultPageTheme
                            PageThemesSheet(
                                currentTheme = currentPageTheme,
                                preservePhotosInDark = settings.preservePhotosInDark,
                                scanEnhancement = ready?.scanEnhancement ?: ScanEnhancement.DEFAULT,
                                onSelectTheme = { viewModel.setPageTheme(it) },
                                onTogglePreservePhotos = { viewModel.setPreservePhotosInDark(it) },
                                onChangeScanEnhancement = { c, g -> viewModel.updateScanEnhancement(c, g) },
                                onResetScanEnhancement = { viewModel.resetScanEnhancement() },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                        ActiveSheet.SETTINGS -> {
                            SettingsSheet(
                                settings = settings,
                                hasOpenDocument = ready != null,
                                activeScrollMode = ready?.scrollMode ?: settings.defaultScrollMode,
                                coverPageAlone = ready?.coverPageAlone ?: true,
                                versionName = appVersionName,
                                onSelectThemeMode = { viewModel.setThemeMode(it) },
                                onSelectScrollMode = { viewModel.setScrollMode(it) },
                                onSelectCoverPageAlone = { viewModel.setCoverPageAlone(it) },
                                onSelectKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                                onChangeManualBrightness = { viewModel.setManualBrightness(it) },
                                onSelectExpressiveMotion = { viewModel.setExpressiveMotion(it) },
                                onSelectHaptics = { viewModel.setHapticsEnabled(it) },
                                onOpenToolbox = { viewModel.openSheet(ActiveSheet.TOOLBOX) },
                                onSharePdf = {
                                    if (ready != null) {
                                        PdfSystemActions.sharePdf(
                                            context = this@MainActivity,
                                            uriString = ready.uriString,
                                            tempFilePath = ready.tempFilePath,
                                            displayName = ready.displayName,
                                            chooserTitle = getString(R.string.reader_share),
                                        )
                                    }
                                },
                                onPrintPdf = {
                                    if (ready != null) {
                                        PdfSystemActions.printPdf(
                                            context = this@MainActivity,
                                            uriString = ready.uriString,
                                            tempFilePath = ready.tempFilePath,
                                            displayName = ready.displayName,
                                        )
                                    }
                                },
                                onDismiss = { viewModel.dismissSheet() },
                            )
                        }
                    }

                    // Confirmation explicite avant ouverture d'un lien externe dans le navigateur système
                    val pendingUrl = ready?.pendingExternalUrl
                    if (pendingUrl != null) {
                        ExternalLinkConfirmSheet(
                            url = pendingUrl,
                            onConfirmOpen = {
                                viewModel.dismissExternalLink()
                                PdfSystemActions.openExternalUrl(this@MainActivity, pendingUrl)
                            },
                            onDismiss = { viewModel.dismissExternalLink() },
                        )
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

    private fun handleIncomingIntent(intent: Intent?): Boolean {
        when (intent?.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return false
                val canPersist = (intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0
                viewModel.openUri(
                    uri = uri,
                    dpi = resources.displayMetrics.densityDpi,
                    takePersistablePermission = canPersist,
                )
                return true
            }
            Intent.ACTION_SEND -> {
                val mime = intent.type.orEmpty()
                if (!mime.startsWith("image/")) return false
                val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: return false
                viewModel.openImagesToPdf(listOf(streamUri))
                return true
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val mime = intent.type.orEmpty()
                if (!mime.startsWith("image/")) return false
                val uris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    .orEmpty()
                if (uris.isEmpty()) return false
                viewModel.openImagesToPdf(uris)
                return true
            }
            else -> return false
        }
    }
}
