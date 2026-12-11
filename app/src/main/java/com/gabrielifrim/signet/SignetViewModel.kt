package com.gabrielifrim.signet

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gabrielifrim.signet.core.data.SignetLibraryRepository
import com.gabrielifrim.signet.core.data.SignetSettingsRepository
import com.gabrielifrim.signet.core.data.SignetUserSettings
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.CropMode
import com.gabrielifrim.signet.core.domain.EvenOddCropState
import com.gabrielifrim.signet.core.domain.JumpEntry
import com.gabrielifrim.signet.core.domain.JumpHistoryStack
import com.gabrielifrim.signet.core.domain.NormalizedRect
import com.gabrielifrim.signet.core.domain.OpenTabEntry
import com.gabrielifrim.signet.core.domain.OutlineItem
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReadingPosition
import com.gabrielifrim.signet.core.domain.ScanEnhancement
import com.gabrielifrim.signet.core.domain.ScrollMode
import com.gabrielifrim.signet.core.domain.SearchBatchAccumulator
import com.gabrielifrim.signet.core.domain.SearchMatch
import com.gabrielifrim.signet.core.domain.TextSelection
import com.gabrielifrim.signet.core.domain.AtomicFileWriter
import com.gabrielifrim.signet.core.pdfedit.EditProgress
import com.gabrielifrim.signet.core.pdfedit.PageImageFormat
import com.gabrielifrim.signet.core.pdfedit.PageImagesExportOutput
import com.gabrielifrim.signet.core.pdfedit.PdfEditOutput
import com.gabrielifrim.signet.core.pdfedit.PdfEditResult
import com.gabrielifrim.signet.core.pdfedit.PagePlanEntry
import com.gabrielifrim.signet.core.pdfedit.PdfSource
import com.gabrielifrim.signet.core.pdfedit.PdfSplitOutput
import com.gabrielifrim.signet.core.pdfedit.PdfToolboxEngine
import com.gabrielifrim.signet.core.pdfrender.OpenedPdfSource
import com.gabrielifrim.signet.core.pdfrender.PdfDocumentSession
import com.gabrielifrim.signet.core.pdfrender.PdfEngine
import com.gabrielifrim.signet.core.pdfrender.PdfOpenResult
import com.gabrielifrim.signet.core.pdfrender.PdfSourceOpener
import com.gabrielifrim.signet.core.pdfrender.ThumbnailDiskCache
import com.gabrielifrim.signet.core.pdfrender.TileBitmapCache
import com.gabrielifrim.signet.ui.PendingImageItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ActiveSheet {
    NONE,
    OUTLINE,
    BOOKMARKS,
    THUMBNAILS,
    PAGE_THEMES,
    CROP,
    SETTINGS,
    JUMP_TO_PAGE,
    TOOLBOX,
    IMAGES_TO_PDF,
}

sealed interface ToolboxExecutionState {
    data object Idle : ToolboxExecutionState
    data class Running(val progress: EditProgress) : ToolboxExecutionState
    data object Cancelled : ToolboxExecutionState
    data class Error(val message: String) : ToolboxExecutionState
    data class PdfReady(val output: PdfEditOutput) : ToolboxExecutionState
    data class SplitReady(val output: PdfSplitOutput) : ToolboxExecutionState
    data class ImagesReady(val output: PageImagesExportOutput, val format: PageImageFormat) : ToolboxExecutionState
}

enum class HomeTab {
    RECENTS,
    FAVORITES,
}

enum class ReaderErrorKind {
    GENERIC,
}

data class RestoredViewportHint(
    val zoomScale: Float,
    val normalizedOffsetX: Float,
    val normalizedOffsetY: Float,
)

data class SearchUiState(
    val isActive: Boolean = false,
    val query: String = "",
    val matches: List<SearchMatch> = emptyList(),
    val totalMatchCount: Int = 0,
    val isCapped: Boolean = false,
    val activeIndex: Int = 0,
    val scannedPages: Int = 0,
    val totalPages: Int = 0,
    val isComplete: Boolean = true,
)

sealed interface ReaderUiState {
    data object Idle : ReaderUiState
    data class Loading(val displayName: String) : ReaderUiState
    data class PasswordRequired(
        val uri: Uri,
        val displayName: String,
        val wrongPassword: Boolean,
        val takePersistablePermission: Boolean,
    ) : ReaderUiState
    data class Error(val kind: ReaderErrorKind, val displayName: String) : ReaderUiState
    data class Ready(
        val documentKey: String,
        val displayName: String,
        val uriString: String,
        val isUriPersistable: Boolean,
        val tempFilePath: String?,
        val session: PdfDocumentSession,
        val pageCount: Int,
        val pageSizesPx: List<PageSizePx>,
        val currentPageIndex: Int,
        val pageTheme: PageTheme,
        val scrollMode: ScrollMode,
        val cropMode: CropMode,
        val evenOddCropState: EvenOddCropState,
        val horizontalLockEnabled: Boolean,
        val coverPageAlone: Boolean,
        val scanEnhancement: ScanEnhancement,
        val reflowEnabled: Boolean,
        val photoRegionsByPage: Map<Int, List<NormalizedRect>>,
        val outline: List<OutlineItem>,
        val jumpHistory: JumpHistoryStack,
        val search: SearchUiState,
        val textSelection: TextSelection?,
        val pendingExternalUrl: String?,
        val restoredHint: RestoredViewportHint?,
        val jumpRequestId: Int,
        val jumpTargetPageIndex: Int,
        val zoomPercent: Int,
        val barsVisible: Boolean,
    ) : ReaderUiState {
        val isCropActive: Boolean get() = cropMode != CropMode.NONE
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SignetViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val pdfEngine: PdfEngine,
    private val toolboxEngine: PdfToolboxEngine,
    private val sourceOpener: PdfSourceOpener,
    private val library: SignetLibraryRepository,
    private val settingsRepo: SignetSettingsRepository,
    val thumbnailDiskCache: ThumbnailDiskCache,
) : ViewModel() {

    val settings: StateFlow<SignetUserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SignetUserSettings())

    val recentPositions: StateFlow<List<ReadingPosition>> = library.recentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoritePositions: StateFlow<List<ReadingPosition>> = library.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val openTabs: StateFlow<List<OpenTabEntry>> = library.openTabsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _homeTab = MutableStateFlow(HomeTab.RECENTS)
    val homeTab: StateFlow<HomeTab> = _homeTab.asStateFlow()

    private val _readerState = MutableStateFlow<ReaderUiState>(ReaderUiState.Idle)
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    private val _activeDocumentKey = MutableStateFlow<String?>(null)
    val bookmarks: StateFlow<List<BookmarkEntry>> = _activeDocumentKey
        .flatMapLatest { key -> if (key == null) flowOf(emptyList()) else library.observeBookmarks(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _homeNoticeMissingFile = MutableStateFlow(false)
    val homeNoticeMissingFile: StateFlow<Boolean> = _homeNoticeMissingFile.asStateFlow()

    private val _toolboxState = MutableStateFlow<ToolboxExecutionState>(ToolboxExecutionState.Idle)
    val toolboxState: StateFlow<ToolboxExecutionState> = _toolboxState.asStateFlow()

    private val _pendingImages = MutableStateFlow<List<PendingImageItem>>(emptyList())
    val pendingImages: StateFlow<List<PendingImageItem>> = _pendingImages.asStateFlow()

    val tileCache: TileBitmapCache = TileBitmapCache()

    private var activeSource: OpenedPdfSource? = null
    private var activeSession: PdfDocumentSession? = null
    private var activeSessionPassword: String? = null
    private var lastDpi: Int = 320
    private var saveJob: Job? = null
    private var searchJob: Job? = null
    private var toolboxJob: Job? = null
    private var hasRestoredTabsOnce: Boolean = false
    private val photoScanRequested = HashSet<Int>()
    private var lastNormX: Float = 0f
    private var lastNormY: Float = 0f
    private var lastZoom: Float = 1f

    fun setHomeTab(tab: HomeTab) {
        _homeTab.value = tab
    }

    fun toggleFavorite(documentKey: String, favorite: Boolean) {
        viewModelScope.launch {
            library.setFavorite(documentKey, favorite)
        }
    }

    /** Restaure les onglets persistés au démarrage à froid si aucun intent externe n'est reçu. */
    fun restoreTabsOnLaunch(dpi: Int) {
        if (hasRestoredTabsOnce) return
        hasRestoredTabsOnce = true
        lastDpi = dpi.coerceAtLeast(120)
        viewModelScope.launch {
            if (_readerState.value != ReaderUiState.Idle) return@launch
            val tabs = library.getOpenTabs()
            if (tabs.isEmpty()) return@launch
            val active = tabs.firstOrNull { it.isActive } ?: tabs.last()
            openUri(
                uri = active.uriString.toUri(),
                dpi = lastDpi,
                takePersistablePermission = false,
                fromRecent = true,
            )
        }
    }

    fun resumeOpenTabs(dpi: Int) {
        lastDpi = dpi.coerceAtLeast(120)
        viewModelScope.launch {
            val tabs = library.getOpenTabs()
            val active = tabs.firstOrNull { it.isActive } ?: tabs.lastOrNull() ?: return@launch
            openUri(
                uri = active.uriString.toUri(),
                dpi = lastDpi,
                takePersistablePermission = false,
                fromRecent = true,
            )
        }
    }

    fun selectTab(documentKey: String, dpi: Int) {
        val current = _readerState.value as? ReaderUiState.Ready
        if (current != null && current.documentKey == documentKey) return
        val tab = openTabs.value.firstOrNull { it.documentKey == documentKey } ?: return
        lastDpi = dpi.coerceAtLeast(120)
        viewModelScope.launch {
            saveCurrentState()
            openUri(
                uri = tab.uriString.toUri(),
                dpi = lastDpi,
                takePersistablePermission = false,
                fromRecent = true,
            )
        }
    }

    fun closeTab(documentKey: String, dpi: Int) {
        lastDpi = dpi.coerceAtLeast(120)
        val current = _readerState.value as? ReaderUiState.Ready
        val closingActive = current?.documentKey == documentKey
        viewModelScope.launch {
            if (closingActive) {
                saveCurrentState()
            }
            val nextActive = library.closeTab(documentKey)
            if (closingActive) {
                if (nextActive != null) {
                    openUri(
                        uri = nextActive.uriString.toUri(),
                        dpi = lastDpi,
                        takePersistablePermission = false,
                        fromRecent = true,
                    )
                } else {
                    closeCurrentDocument()
                    _activeDocumentKey.value = null
                    _readerState.value = ReaderUiState.Idle
                    _activeSheet.value = ActiveSheet.NONE
                }
            }
        }
    }

    fun openUri(
        uri: Uri,
        dpi: Int,
        takePersistablePermission: Boolean = false,
        fromRecent: Boolean = false,
        password: String? = null,
    ) {
        hasRestoredTabsOnce = true
        lastDpi = dpi.coerceAtLeast(120)
        _homeNoticeMissingFile.value = false
        val preliminaryName = OpenedPdfSource.safeDisplayName(uri, null)
        _readerState.value = ReaderUiState.Loading(preliminaryName)

        viewModelScope.launch {
            saveCurrentState()
            closeCurrentDocument()

            val openedResult = sourceOpener.openSource(
                uri = uri,
                takePersistablePermission = takePersistablePermission,
            )
            val source = openedResult.getOrNull()
            if (source == null) {
                if (fromRecent) {
                    _readerState.value = ReaderUiState.Idle
                    _homeNoticeMissingFile.value = true
                } else {
                    _readerState.value = ReaderUiState.Error(
                        kind = ReaderErrorKind.GENERIC,
                        displayName = preliminaryName,
                    )
                }
                return@launch
            }

            activeSource = source
            when (val openRes = pdfEngine.open(source.pfd, password = password)) {
                is PdfOpenResult.Success -> {
                    val session = openRes.document
                    activeSession = session
                    activeSessionPassword = password
                    _activeDocumentKey.value = source.documentKey
                    photoScanRequested.clear()

                    val saved = library.getPosition(source.documentKey)
                    val currentSettings = settingsRepo.settingsFlow.first()

                    val restoredPage = (saved?.pageIndex ?: 0).coerceIn(0, session.pageCount - 1)
                    val restoredZoom = (saved?.zoomScale ?: 1f).coerceIn(0.5f, 12f)
                    val restoredX = saved?.normalizedOffsetX ?: 0f
                    val restoredY = saved?.normalizedOffsetY ?: 0f
                    val restoredTheme = saved?.pageTheme ?: currentSettings.defaultPageTheme
                    val restoredScroll = saved?.scrollMode ?: currentSettings.defaultScrollMode
                    val restoredCropMode = saved?.cropMode ?: if (saved?.autoCropEnabled == true) {
                        CropMode.AUTO_UNIFORM
                    } else {
                        CropMode.NONE
                    }
                    val restoredManualCrop = saved?.manualCrop ?: CropMargins.NONE
                    val restoredLock = saved?.horizontalLockEnabled ?: false
                    val restoredCoverAlone = saved?.coverPageAlone ?: true
                    val restoredScan = saved?.scanEnhancement ?: ScanEnhancement.DEFAULT

                    lastZoom = restoredZoom
                    lastNormX = restoredX
                    lastNormY = restoredY

                    val allSizes = session.getAllPageSizesPx(lastDpi).ifEmpty {
                        List(session.pageCount) { PageSizePx(1280, 1810) }
                    }
                    val initialCropState = when (restoredCropMode) {
                        CropMode.AUTO_UNIFORM, CropMode.AUTO_EVEN_ODD ->
                            session.detectEvenOddCropMargins(restoredPage)
                                .copy(manualMargins = restoredManualCrop)
                        CropMode.MANUAL -> EvenOddCropState(manualMargins = restoredManualCrop)
                        CropMode.NONE -> EvenOddCropState(manualMargins = restoredManualCrop)
                    }

                    _readerState.value = ReaderUiState.Ready(
                        documentKey = source.documentKey,
                        displayName = source.displayName,
                        uriString = source.uriString,
                        isUriPersistable = source.isPersistableUri,
                        tempFilePath = source.tempFilePath,
                        session = session,
                        pageCount = session.pageCount,
                        pageSizesPx = allSizes,
                        currentPageIndex = restoredPage,
                        pageTheme = restoredTheme,
                        scrollMode = restoredScroll,
                        cropMode = restoredCropMode,
                        evenOddCropState = initialCropState,
                        horizontalLockEnabled = restoredLock,
                        coverPageAlone = restoredCoverAlone,
                        scanEnhancement = restoredScan,
                        reflowEnabled = false,
                        photoRegionsByPage = emptyMap(),
                        outline = emptyList(),
                        jumpHistory = JumpHistoryStack(),
                        search = SearchUiState(totalPages = session.pageCount),
                        textSelection = null,
                        pendingExternalUrl = null,
                        restoredHint = RestoredViewportHint(
                            zoomScale = restoredZoom,
                            normalizedOffsetX = restoredX,
                            normalizedOffsetY = restoredY,
                        ),
                        jumpRequestId = 1,
                        jumpTargetPageIndex = restoredPage,
                        zoomPercent = (restoredZoom * 100f).toInt(),
                        barsVisible = true,
                    )

                    library.openOrActivateTab(
                        documentKey = source.documentKey,
                        displayName = source.displayName,
                        uriString = source.uriString,
                    )
                    persistPositionNow()

                    // Charge le sommaire en arrière-plan sans retarder l'affichage de la première page
                    viewModelScope.launch {
                        val outline = session.getOutline()
                        _readerState.update { st ->
                            val r = st as? ReaderUiState.Ready ?: return@update st
                            if (r.documentKey == source.documentKey) r.copy(outline = outline) else st
                        }
                    }
                }
                PdfOpenResult.PasswordRequired -> {
                    // Mot de passe jamais stocké : seul l'URI en mémoire sert à la nouvelle tentative
                    closeCurrentDocument()
                    _readerState.value = ReaderUiState.PasswordRequired(
                        uri = uri,
                        displayName = source.displayName,
                        wrongPassword = password != null,
                        takePersistablePermission = takePersistablePermission,
                    )
                }
                is PdfOpenResult.Error -> {
                    closeCurrentDocument()
                    _readerState.value = ReaderUiState.Error(
                        kind = ReaderErrorKind.GENERIC,
                        displayName = source.displayName,
                    )
                }
            }
        }
    }

    fun submitPassword(password: String) {
        val prompt = _readerState.value as? ReaderUiState.PasswordRequired ?: return
        openUri(
            uri = prompt.uri,
            dpi = lastDpi,
            takePersistablePermission = prompt.takePersistablePermission,
            password = password,
        )
    }

    /** Navigation directe vers [pageIndex], avec empilement optionnel dans l'historique « Retour p. X ». */
    fun navigateToPage(pageIndex: Int, recordJumpHistory: Boolean = false) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        val target = pageIndex.coerceIn(0, current.pageCount - 1)
        val nextHistory = if (recordJumpHistory) {
            current.jumpHistory.push(
                from = JumpEntry(
                    pageIndex = current.currentPageIndex,
                    zoomScale = lastZoom,
                    normalizedOffsetX = lastNormX,
                    normalizedOffsetY = lastNormY,
                ),
                destinationPageIndex = target,
            )
        } else {
            current.jumpHistory
        }

        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(
                currentPageIndex = target,
                jumpHistory = nextHistory,
                jumpRequestId = ready.jumpRequestId + 1,
                jumpTargetPageIndex = target,
                textSelection = null,
            )
        }
        persistPositionNow()
    }

    fun popJumpHistory() {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        val (entry, nextStack) = current.jumpHistory.pop()
        if (entry == null) return
        val target = entry.pageIndex.coerceIn(0, current.pageCount - 1)
        lastZoom = entry.zoomScale
        lastNormX = entry.normalizedOffsetX
        lastNormY = entry.normalizedOffsetY

        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(
                currentPageIndex = target,
                jumpHistory = nextStack,
                restoredHint = RestoredViewportHint(
                    zoomScale = entry.zoomScale,
                    normalizedOffsetX = entry.normalizedOffsetX,
                    normalizedOffsetY = entry.normalizedOffsetY,
                ),
                jumpRequestId = ready.jumpRequestId + 1,
                jumpTargetPageIndex = target,
                zoomPercent = (entry.zoomScale * 100f).toInt().coerceIn(50, 1200),
                textSelection = null,
            )
        }
        persistPositionNow()
    }

    fun onViewportChanged(
        currentPageIndex: Int,
        zoom: Float,
        normalizedX: Float,
        normalizedY: Float,
    ) {
        lastZoom = zoom
        lastNormX = normalizedX
        lastNormY = normalizedY
        val pct = (zoom * 100f).toInt().coerceIn(50, 1200)
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            val clampedPage = currentPageIndex.coerceIn(0, ready.pageCount - 1)
            if (ready.currentPageIndex == clampedPage &&
                ready.zoomPercent == pct &&
                ready.restoredHint == null
            ) {
                state
            } else {
                ready.copy(
                    currentPageIndex = clampedPage,
                    zoomPercent = pct,
                    restoredHint = null,
                )
            }
        }
        schedulePersistPosition()
    }

    fun consumeRestoredHint() {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            if (ready.restoredHint == null) state else ready.copy(restoredHint = null)
        }
    }

    fun toggleBars() {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(barsVisible = !ready.barsVisible, textSelection = null)
        }
    }

    fun setPageTheme(theme: PageTheme) {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(pageTheme = theme)
        }
        viewModelScope.launch { settingsRepo.setDefaultPageTheme(theme) }
        persistPositionNow()
    }

    fun setScrollMode(mode: ScrollMode) {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(
                scrollMode = mode,
                jumpRequestId = ready.jumpRequestId + 1,
                jumpTargetPageIndex = ready.currentPageIndex,
            )
        }
        viewModelScope.launch { settingsRepo.setDefaultScrollMode(mode) }
        persistPositionNow()
    }

    fun setCoverPageAlone(alone: Boolean) {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(
                coverPageAlone = alone,
                jumpRequestId = ready.jumpRequestId + 1,
                jumpTargetPageIndex = ready.currentPageIndex,
            )
        }
        persistPositionNow()
    }

    fun setCropMode(mode: CropMode) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        when (mode) {
            CropMode.NONE -> {
                _readerState.update { st ->
                    val r = st as? ReaderUiState.Ready ?: return@update st
                    r.copy(cropMode = CropMode.NONE)
                }
                persistPositionNow()
            }
            CropMode.MANUAL -> {
                _readerState.update { st ->
                    val r = st as? ReaderUiState.Ready ?: return@update st
                    val existing = r.evenOddCropState.manualMargins
                    val seeded = if (existing.isActive) {
                        existing
                    } else {
                        CropMargins(left = 0.06f, top = 0.06f, right = 0.06f, bottom = 0.06f)
                    }
                    r.copy(
                        cropMode = CropMode.MANUAL,
                        evenOddCropState = r.evenOddCropState.copy(manualMargins = seeded),
                    )
                }
                persistPositionNow()
            }
            CropMode.AUTO_UNIFORM, CropMode.AUTO_EVEN_ODD -> {
                val alreadyDetected = current.evenOddCropState.uniformMargins.isActive ||
                    current.evenOddCropState.oddMargins.isActive ||
                    current.evenOddCropState.evenMargins.isActive
                if (alreadyDetected) {
                    _readerState.update { st ->
                        val r = st as? ReaderUiState.Ready ?: return@update st
                        r.copy(cropMode = mode)
                    }
                    persistPositionNow()
                } else {
                    viewModelScope.launch {
                        val detected = current.session.detectEvenOddCropMargins(current.currentPageIndex)
                        _readerState.update { st ->
                            val r = st as? ReaderUiState.Ready ?: return@update st
                            if (r.documentKey == current.documentKey) {
                                r.copy(
                                    cropMode = mode,
                                    evenOddCropState = detected.copy(
                                        manualMargins = r.evenOddCropState.manualMargins,
                                    ),
                                )
                            } else {
                                st
                            }
                        }
                        persistPositionNow()
                    }
                }
            }
        }
    }

    fun updateManualCrop(margins: CropMargins) {
        val clamped = CropMargins(
            left = margins.left.coerceIn(0f, 0.35f),
            top = margins.top.coerceIn(0f, 0.35f),
            right = margins.right.coerceIn(0f, 0.35f),
            bottom = margins.bottom.coerceIn(0f, 0.35f),
        )
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(
                cropMode = CropMode.MANUAL,
                evenOddCropState = r.evenOddCropState.copy(manualMargins = clamped),
            )
        }
        schedulePersistPosition()
    }

    fun updateScanEnhancement(contrast: Float, gamma: Float) {
        val next = ScanEnhancement(
            contrast = contrast.coerceIn(ScanEnhancement.MIN_CONTRAST, ScanEnhancement.MAX_CONTRAST),
            gamma = gamma.coerceIn(ScanEnhancement.MIN_GAMMA, ScanEnhancement.MAX_GAMMA),
        )
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(scanEnhancement = next)
        }
        schedulePersistPosition()
    }

    fun resetScanEnhancement() {
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(scanEnhancement = ScanEnhancement.DEFAULT)
        }
        persistPositionNow()
    }

    fun toggleReflow() {
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(
                reflowEnabled = !r.reflowEnabled,
                textSelection = null,
            )
        }
    }

    fun ensurePhotoRegionsLoaded(pageIndex: Int) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        if (current.pageTheme != PageTheme.SMART_DARK && current.pageTheme != PageTheme.OLED_BLACK) return
        if (!settings.value.preservePhotosInDark) return
        if (pageIndex in current.photoRegionsByPage || pageIndex in photoScanRequested) return
        photoScanRequested += pageIndex
        val docKey = current.documentKey
        viewModelScope.launch {
            val regions = current.session.detectPhotoRegions(pageIndex)
            _readerState.update { st ->
                val r = st as? ReaderUiState.Ready ?: return@update st
                if (r.documentKey != docKey) return@update st
                r.copy(photoRegionsByPage = r.photoRegionsByPage + (pageIndex to regions))
            }
        }
    }

    fun toggleHorizontalLock() {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(horizontalLockEnabled = !ready.horizontalLockEnabled)
        }
        persistPositionNow()
    }

    fun toggleCurrentPageBookmark(defaultLabel: String) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        viewModelScope.launch {
            library.toggleBookmark(
                documentKey = current.documentKey,
                pageIndex = current.currentPageIndex,
                defaultLabel = defaultLabel,
            )
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { library.deleteBookmark(id) }
    }

    fun openSearch() {
        _activeSheet.value = ActiveSheet.NONE
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(
                search = ready.search.copy(isActive = true, totalPages = ready.pageCount),
                barsVisible = true,
                textSelection = null,
            )
        }
    }

    fun closeSearch() {
        searchJob?.cancel()
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(search = SearchUiState(isActive = false, totalPages = ready.pageCount))
        }
    }

    fun updateSearchQuery(query: String) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        searchJob?.cancel()
        val startPage = current.currentPageIndex
        _readerState.update { state ->
            val r = state as? ReaderUiState.Ready ?: return@update state
            r.copy(
                search = r.search.copy(
                    isActive = true,
                    query = query,
                    matches = emptyList(),
                    totalMatchCount = 0,
                    isCapped = false,
                    activeIndex = 0,
                    scannedPages = 0,
                    totalPages = r.pageCount,
                    isComplete = query.isBlank(),
                ),
            )
        }
        if (query.trim().length < 2) return

        searchJob = viewModelScope.launch {
            delay(220L)
            val accumulator = SearchBatchAccumulator(startPageIndex = startPage)
            current.session.searchStreaming(query = query, startPageIndex = startPage).collect { batch ->
                val update = accumulator.appendBatch(batch.newMatches)
                val jumpIdx = update.firstJumpMatchIndex
                _readerState.update { st ->
                    val r = st as? ReaderUiState.Ready ?: return@update st
                    if (r.documentKey != current.documentKey) return@update st
                    val nextActive = when {
                        jumpIdx != null -> jumpIdx
                        else -> r.search.activeIndex.coerceIn(0, (update.displayedMatches.size - 1).coerceAtLeast(0))
                    }
                    r.copy(
                        search = r.search.copy(
                            matches = update.displayedMatches,
                            totalMatchCount = update.totalMatchCount,
                            isCapped = update.isCapped,
                            activeIndex = nextActive,
                            scannedPages = batch.scannedPages,
                            totalPages = batch.totalPages,
                            isComplete = batch.isComplete,
                        ),
                    )
                }
                if (jumpIdx != null) {
                    val targetPage = update.displayedMatches[jumpIdx].pageIndex
                    navigateToPage(targetPage, recordJumpHistory = true)
                }
            }
        }
    }

    fun selectSearchMatch(index: Int) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        val matches = current.search.matches
        if (matches.isEmpty()) return
        val wrapped = ((index % matches.size) + matches.size) % matches.size
        val targetPage = matches[wrapped].pageIndex
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(search = r.search.copy(activeIndex = wrapped))
        }
        navigateToPage(targetPage, recordJumpHistory = true)
    }

    fun setTextSelection(selection: TextSelection?) {
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(textSelection = selection)
        }
    }

    fun requestExternalLink(url: String) {
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(pendingExternalUrl = url)
        }
    }

    fun dismissExternalLink() {
        _readerState.update { st ->
            val r = st as? ReaderUiState.Ready ?: return@update st
            r.copy(pendingExternalUrl = null)
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        if (sheet == ActiveSheet.TOOLBOX || sheet == ActiveSheet.IMAGES_TO_PDF) {
            _toolboxState.value = ToolboxExecutionState.Idle
        }
        _activeSheet.value = sheet
    }

    fun dismissSheet() {
        if (_activeSheet.value == ActiveSheet.TOOLBOX || _activeSheet.value == ActiveSheet.IMAGES_TO_PDF) {
            cancelToolboxJob()
            _toolboxState.value = ToolboxExecutionState.Idle
        }
        _activeSheet.value = ActiveSheet.NONE
    }

    fun openImagesToPdf(initialUris: List<Uri> = emptyList()) {
        hasRestoredTabsOnce = true
        _toolboxState.value = ToolboxExecutionState.Idle
        if (initialUris.isNotEmpty()) {
            _pendingImages.value = initialUris.map { uri ->
                PendingImageItem(uri = uri, displayName = queryUriDisplayName(uri))
            }
        }
        _activeSheet.value = ActiveSheet.IMAGES_TO_PDF
    }

    fun addPendingImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newItems = uris.map { uri ->
            PendingImageItem(uri = uri, displayName = queryUriDisplayName(uri))
        }
        _pendingImages.update { it + newItems }
    }

    fun movePendingImage(fromIndex: Int, toIndex: Int) {
        _pendingImages.update { list ->
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                list
            } else {
                val mutable = list.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                mutable
            }
        }
    }

    fun removePendingImage(index: Int) {
        _pendingImages.update { list ->
            if (index !in list.indices) list else list.toMutableList().apply { removeAt(index) }
        }
    }

    fun runExtractPages(pagesZeroBased: List<Int>) {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        val sourceUri = resolveToolboxSourceUri(ready)
        val exportsDir = ensureExportsDir()
        val safeBase = PdfToolboxEngine.sanitizeBaseName(ready.displayName)
        val outFile = File(exportsDir, "${safeBase}_extrait_${System.currentTimeMillis()}.pdf")
        launchToolboxJob {
            when (
                val res = toolboxEngine.extractPages(
                    sourceUri = sourceUri,
                    pagesToKeepZeroBased = pagesZeroBased.toSet(),
                    outputFile = outFile,
                    password = activeSessionPassword,
                    onProgress = { prog -> _toolboxState.value = ToolboxExecutionState.Running(prog) },
                )
            ) {
                is PdfEditResult.Success -> _toolboxState.value = ToolboxExecutionState.PdfReady(res.value)
                PdfEditResult.Cancelled -> _toolboxState.value = ToolboxExecutionState.Cancelled
                is PdfEditResult.Failure -> _toolboxState.value = ToolboxExecutionState.Error(res.message)
            }
        }
    }

    fun runDeletePages(pagesZeroBased: List<Int>) {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        val sourceUri = resolveToolboxSourceUri(ready)
        val exportsDir = ensureExportsDir()
        val safeBase = PdfToolboxEngine.sanitizeBaseName(ready.displayName)
        val outFile = File(exportsDir, "${safeBase}_modifie_${System.currentTimeMillis()}.pdf")
        launchToolboxJob {
            when (
                val res = toolboxEngine.deletePages(
                    sourceUri = sourceUri,
                    pagesToDeleteZeroBased = pagesZeroBased.toSet(),
                    outputFile = outFile,
                    password = activeSessionPassword,
                    onProgress = { prog -> _toolboxState.value = ToolboxExecutionState.Running(prog) },
                )
            ) {
                is PdfEditResult.Success -> _toolboxState.value = ToolboxExecutionState.PdfReady(res.value)
                PdfEditResult.Cancelled -> _toolboxState.value = ToolboxExecutionState.Cancelled
                is PdfEditResult.Failure -> _toolboxState.value = ToolboxExecutionState.Error(res.message)
            }
        }
    }

    fun runSplitPages(partsZeroBased: List<List<Int>>) {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        val sourceUri = resolveToolboxSourceUri(ready)
        val exportsDir = File(ensureExportsDir(), "split_${System.currentTimeMillis()}").apply { mkdirs() }
        launchToolboxJob {
            when (
                val res = toolboxEngine.splitByRanges(
                    sourceUri = sourceUri,
                    partsZeroBased = partsZeroBased,
                    outputDir = exportsDir,
                    baseName = ready.displayName,
                    password = activeSessionPassword,
                    onProgress = { prog -> _toolboxState.value = ToolboxExecutionState.Running(prog) },
                )
            ) {
                is PdfEditResult.Success -> _toolboxState.value = ToolboxExecutionState.SplitReady(res.value)
                PdfEditResult.Cancelled -> _toolboxState.value = ToolboxExecutionState.Cancelled
                is PdfEditResult.Failure -> _toolboxState.value = ToolboxExecutionState.Error(res.message)
            }
        }
    }

    /** Organiser : nouvel ordre (pages omises supprimées), rotation de [turns] quarts de tour pour [rotated]. */
    fun runOrganize(orderZeroBased: List<Int>, rotated: Set<Int>, turns: Int) {
        runCompose(emptyList(), "organise") { _ ->
            orderZeroBased.map { PagePlanEntry(0, it, if (it in rotated) turns else 0) }
        }
    }

    /** Fusionner : le document ouvert, puis [others] dans l'ordre choisi. */
    fun runMerge(others: List<Uri>) {
        runCompose(others, "fusion") { sources ->
            sources.flatMapIndexed { i, source ->
                val count = (toolboxEngine.pageCount(source.uri, source.password) as? PdfEditResult.Success)?.value
                    ?: throw IOException(appContext.getString(R.string.toolbox_merge_unreadable, i + 1))
                (0 until count).map { PagePlanEntry(i, it) }
            }
        }
    }

    private fun runCompose(others: List<Uri>, suffix: String, plan: suspend (List<PdfSource>) -> List<PagePlanEntry>) {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        val sources = listOf(PdfSource(resolveToolboxSourceUri(ready), activeSessionPassword)) + others.map { PdfSource(it) }
        val safeBase = PdfToolboxEngine.sanitizeBaseName(ready.displayName)
        val outFile = File(ensureExportsDir(), "${safeBase}_${suffix}_${System.currentTimeMillis()}.pdf")
        launchToolboxJob {
            val res = try {
                toolboxEngine.compose(sources, plan(sources), outFile)
            } catch (e: IOException) {
                PdfEditResult.Failure(e.message.orEmpty())
            }
            publishToolboxResult(res)
        }
    }

    /** Signer : [strokes] normalisés dans la page (voir PdfToolboxEngine.stampSignature). */
    fun runSign(pageIndex: Int, strokes: FloatArray) {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        val source = PdfSource(resolveToolboxSourceUri(ready), activeSessionPassword)
        val safeBase = PdfToolboxEngine.sanitizeBaseName(ready.displayName)
        val outFile = File(ensureExportsDir(), "${safeBase}_signe_${System.currentTimeMillis()}.pdf")
        launchToolboxJob {
            publishToolboxResult(toolboxEngine.stampSignature(source, pageIndex, strokes, outFile))
        }
    }

    private fun publishToolboxResult(res: PdfEditResult<PdfEditOutput>) {
        _toolboxState.value = when (res) {
            is PdfEditResult.Success -> ToolboxExecutionState.PdfReady(res.value)
            PdfEditResult.Cancelled -> ToolboxExecutionState.Cancelled
            is PdfEditResult.Failure -> ToolboxExecutionState.Error(res.message)
        }
    }

    fun runExportPagesAsImages(pagesZeroBased: List<Int>, format: PageImageFormat) {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        val sourceUri = resolveToolboxSourceUri(ready)
        val exportsDir = File(ensureExportsDir(), "images_${System.currentTimeMillis()}").apply { mkdirs() }
        launchToolboxJob {
            when (
                val res = toolboxEngine.exportPagesAsImages(
                    sourceUri = sourceUri,
                    pagesZeroBased = pagesZeroBased,
                    format = format,
                    outputDir = exportsDir,
                    baseName = ready.displayName,
                    password = activeSessionPassword,
                    onProgress = { prog -> _toolboxState.value = ToolboxExecutionState.Running(prog) },
                )
            ) {
                is PdfEditResult.Success -> _toolboxState.value = ToolboxExecutionState.ImagesReady(res.value, format)
                PdfEditResult.Cancelled -> _toolboxState.value = ToolboxExecutionState.Cancelled
                is PdfEditResult.Failure -> _toolboxState.value = ToolboxExecutionState.Error(res.message)
            }
        }
    }

    fun runCreatePdfFromImages() {
        val uris = _pendingImages.value.map { it.uri }
        if (uris.isEmpty()) return
        val exportsDir = ensureExportsDir()
        val outFile = File(exportsDir, "images_${System.currentTimeMillis()}.pdf")
        launchToolboxJob {
            when (
                val res = toolboxEngine.imagesToPdf(
                    imageUris = uris,
                    outputFile = outFile,
                    onProgress = { prog -> _toolboxState.value = ToolboxExecutionState.Running(prog) },
                )
            ) {
                is PdfEditResult.Success -> _toolboxState.value = ToolboxExecutionState.PdfReady(res.value)
                PdfEditResult.Cancelled -> _toolboxState.value = ToolboxExecutionState.Cancelled
                is PdfEditResult.Failure -> _toolboxState.value = ToolboxExecutionState.Error(res.message)
            }
        }
    }

    fun cancelToolboxJob() {
        toolboxJob?.cancel()
        toolboxJob = null
        if (_toolboxState.value is ToolboxExecutionState.Running) {
            _toolboxState.value = ToolboxExecutionState.Cancelled
        }
    }

    fun openExportedPdf(file: File, dpi: Int) {
        _activeSheet.value = ActiveSheet.NONE
        _toolboxState.value = ToolboxExecutionState.Idle
        openUri(
            uri = Uri.fromFile(file),
            dpi = dpi,
            takePersistablePermission = false,
            fromRecent = false,
        )
    }

    private val _exports = MutableStateFlow<List<File>>(emptyList())
    val exports: StateFlow<List<File>> = _exports.asStateFlow()

    /** « Mes exports » : fichiers produits par la boîte à outils, du plus récent au plus ancien. */
    fun refreshExports() {
        _exports.value = ensureExportsDir().walkTopDown()
            .filter { it.isFile && !it.name.endsWith(AtomicFileWriter.TEMP_SUFFIX) }
            .sortedByDescending { it.lastModified() }
            .toList()
    }

    fun isExportOpenInTab(file: File): Boolean =
        openTabs.value.any { it.uriString == Uri.fromFile(file).toString() }

    /** Jamais un fichier ouvert dans un onglet ; le dossier d'une découpe vide est retiré avec. */
    fun deleteExport(file: File) {
        val root = ensureExportsDir()
        if (isExportOpenInTab(file) || !file.canonicalPath.startsWith(root.canonicalPath)) return
        file.delete()
        val parent = file.parentFile
        if (parent != null && parent != root && parent.listFiles().isNullOrEmpty()) parent.delete()
        refreshExports()
    }

    private fun launchToolboxJob(block: suspend () -> Unit) {
        toolboxJob?.cancel()
        _toolboxState.value = ToolboxExecutionState.Running(EditProgress(0, 1))
        toolboxJob = viewModelScope.launch { block() }
    }

    private fun ensureExportsDir(): File =
        File(appContext.filesDir, "exports").apply { mkdirs() }

    private fun resolveToolboxSourceUri(ready: ReaderUiState.Ready): Uri {
        val temp = ready.tempFilePath
        if (!temp.isNullOrBlank()) {
            val f = File(temp)
            if (f.isFile) return Uri.fromFile(f)
        }
        return ready.uriString.toUri()
    }

    private fun queryUriDisplayName(uri: Uri): String {
        val queried = runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
        return OpenedPdfSource.safeDisplayName(uri, queried)
    }

    fun closeDocumentToHome() {
        searchJob?.cancel()
        persistPositionNow()
        viewModelScope.launch {
            closeCurrentDocument()
            _activeDocumentKey.value = null
            _readerState.value = ReaderUiState.Idle
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setExpressiveMotion(expressive: Boolean) {
        viewModelScope.launch { settingsRepo.setExpressiveMotion(expressive) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticsEnabled(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setKeepScreenOn(enabled) }
    }

    fun setManualBrightness(value: Float?) {
        viewModelScope.launch { settingsRepo.setManualBrightness(value) }
    }

    fun setPreservePhotosInDark(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setPreservePhotosInDark(enabled) }
    }

    fun setReflowFontScalePercent(percent: Int) {
        viewModelScope.launch { settingsRepo.setReflowFontScalePercent(percent) }
    }

    fun flushPosition() {
        persistPositionNow()
    }

    private fun schedulePersistPosition() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250L)
            saveCurrentState()
        }
    }

    private fun persistPositionNow() {
        saveJob?.cancel()
        viewModelScope.launch { saveCurrentState() }
    }

    private suspend fun saveCurrentState() {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        library.savePosition(
            ReadingPosition(
                documentKey = ready.documentKey,
                displayName = ready.displayName,
                uriString = ready.uriString,
                isUriPersistable = ready.isUriPersistable,
                pageIndex = ready.currentPageIndex,
                pageCount = ready.pageCount,
                zoomScale = lastZoom,
                normalizedOffsetX = lastNormX,
                normalizedOffsetY = lastNormY,
                pageTheme = ready.pageTheme,
                scrollMode = ready.scrollMode,
                autoCropEnabled = ready.cropMode != CropMode.NONE,
                cropMode = ready.cropMode,
                manualCrop = ready.evenOddCropState.manualMargins,
                horizontalLockEnabled = ready.horizontalLockEnabled,
                coverPageAlone = ready.coverPageAlone,
                scanEnhancement = ready.scanEnhancement,
                lastOpenedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private fun closeCurrentDocument() {
        searchJob?.cancel()
        toolboxJob?.cancel()
        activeSessionPassword = null
        photoScanRequested.clear()
        tileCache.clear()
        runCatching { activeSession?.close() }
        activeSession = null
        runCatching { activeSource?.close() }
        activeSource = null
    }

    override fun onCleared() {
        closeCurrentDocument()
    }
}
