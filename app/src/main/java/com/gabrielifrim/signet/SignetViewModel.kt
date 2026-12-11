package com.gabrielifrim.signet

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gabrielifrim.signet.core.data.SignetLibraryRepository
import com.gabrielifrim.signet.core.data.SignetSettingsRepository
import com.gabrielifrim.signet.core.data.SignetUserSettings
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.JumpEntry
import com.gabrielifrim.signet.core.domain.JumpHistoryStack
import com.gabrielifrim.signet.core.domain.OutlineItem
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReadingPosition
import com.gabrielifrim.signet.core.domain.ScrollMode
import com.gabrielifrim.signet.core.domain.SearchMatch
import com.gabrielifrim.signet.core.domain.TextSelection
import com.gabrielifrim.signet.core.pdfrender.OpenedPdfSource
import com.gabrielifrim.signet.core.pdfrender.PdfDocumentSession
import com.gabrielifrim.signet.core.pdfrender.PdfEngine
import com.gabrielifrim.signet.core.pdfrender.PdfOpenResult
import com.gabrielifrim.signet.core.pdfrender.PdfSourceOpener
import com.gabrielifrim.signet.core.pdfrender.ThumbnailDiskCache
import com.gabrielifrim.signet.core.pdfrender.TileBitmapCache
import dagger.hilt.android.lifecycle.HiltViewModel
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
    SETTINGS,
    JUMP_TO_PAGE,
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
        val tempFilePath: String?,
        val session: PdfDocumentSession,
        val pageCount: Int,
        val pageSizesPx: List<PageSizePx>,
        val currentPageIndex: Int,
        val pageTheme: PageTheme,
        val scrollMode: ScrollMode,
        val autoCropEnabled: Boolean,
        val cropMargins: CropMargins,
        val horizontalLockEnabled: Boolean,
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
    ) : ReaderUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SignetViewModel @Inject constructor(
    private val pdfEngine: PdfEngine,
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

    val tileCache: TileBitmapCache = TileBitmapCache()

    private var activeSource: OpenedPdfSource? = null
    private var activeSession: PdfDocumentSession? = null
    private var lastDpi: Int = 320
    private var saveJob: Job? = null
    private var searchJob: Job? = null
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

    fun openUri(
        uri: Uri,
        dpi: Int,
        takePersistablePermission: Boolean = false,
        fromRecent: Boolean = false,
        password: String? = null,
    ) {
        lastDpi = dpi.coerceAtLeast(120)
        _homeNoticeMissingFile.value = false
        val preliminaryName = OpenedPdfSource.safeDisplayName(uri, null)
        _readerState.value = ReaderUiState.Loading(preliminaryName)

        viewModelScope.launch {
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
                    _activeDocumentKey.value = source.documentKey

                    val saved = library.getPosition(source.documentKey)
                    val currentSettings = settingsRepo.settingsFlow.first()

                    val restoredPage = (saved?.pageIndex ?: 0).coerceIn(0, session.pageCount - 1)
                    val restoredZoom = (saved?.zoomScale ?: 1f).coerceIn(0.5f, 12f)
                    val restoredX = saved?.normalizedOffsetX ?: 0f
                    val restoredY = saved?.normalizedOffsetY ?: 0f
                    val restoredTheme = saved?.pageTheme ?: currentSettings.defaultPageTheme
                    val restoredScroll = saved?.scrollMode ?: currentSettings.defaultScrollMode
                    val restoredCrop = saved?.autoCropEnabled ?: false
                    val restoredLock = saved?.horizontalLockEnabled ?: false

                    lastZoom = restoredZoom
                    lastNormX = restoredX
                    lastNormY = restoredY

                    val allSizes = session.getAllPageSizesPx(lastDpi).ifEmpty {
                        List(session.pageCount) { PageSizePx(1280, 1810) }
                    }
                    val initialCrop = if (restoredCrop) {
                        session.detectCropMargins(restoredPage)
                    } else {
                        CropMargins.NONE
                    }

                    _readerState.value = ReaderUiState.Ready(
                        documentKey = source.documentKey,
                        displayName = source.displayName,
                        uriString = source.uriString,
                        tempFilePath = source.tempFilePath,
                        session = session,
                        pageCount = session.pageCount,
                        pageSizesPx = allSizes,
                        currentPageIndex = restoredPage,
                        pageTheme = restoredTheme,
                        scrollMode = restoredScroll,
                        autoCropEnabled = restoredCrop,
                        cropMargins = initialCrop,
                        horizontalLockEnabled = restoredLock,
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

    fun toggleAutoCrop() {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        val nextEnabled = !current.autoCropEnabled
        if (!nextEnabled) {
            _readerState.update { st ->
                val r = st as? ReaderUiState.Ready ?: return@update st
                r.copy(autoCropEnabled = false, cropMargins = CropMargins.NONE)
            }
            persistPositionNow()
            return
        }
        viewModelScope.launch {
            val margins = current.session.detectCropMargins(current.currentPageIndex)
            _readerState.update { st ->
                val r = st as? ReaderUiState.Ready ?: return@update st
                if (r.documentKey == current.documentKey) {
                    r.copy(autoCropEnabled = true, cropMargins = margins)
                } else {
                    st
                }
            }
            persistPositionNow()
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
        _readerState.update { state ->
            val r = state as? ReaderUiState.Ready ?: return@update state
            r.copy(
                search = r.search.copy(
                    isActive = true,
                    query = query,
                    matches = emptyList(),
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
            var jumpedToFirst = false
            current.session.searchStreaming(query).collect { prog ->
                _readerState.update { st ->
                    val r = st as? ReaderUiState.Ready ?: return@update st
                    if (r.documentKey != current.documentKey) return@update st
                    val nextActive = r.search.activeIndex.coerceIn(0, (prog.matches.size - 1).coerceAtLeast(0))
                    r.copy(
                        search = r.search.copy(
                            matches = prog.matches,
                            activeIndex = nextActive,
                            scannedPages = prog.scannedPages,
                            totalPages = prog.totalPages,
                            isComplete = prog.isComplete,
                        ),
                    )
                }
                if (!jumpedToFirst && prog.matches.isNotEmpty()) {
                    jumpedToFirst = true
                    navigateToPage(prog.matches.first().pageIndex, recordJumpHistory = true)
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
        _activeSheet.value = sheet
    }

    fun dismissSheet() {
        _activeSheet.value = ActiveSheet.NONE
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
                pageIndex = ready.currentPageIndex,
                pageCount = ready.pageCount,
                zoomScale = lastZoom,
                normalizedOffsetX = lastNormX,
                normalizedOffsetY = lastNormY,
                pageTheme = ready.pageTheme,
                scrollMode = ready.scrollMode,
                autoCropEnabled = ready.autoCropEnabled,
                horizontalLockEnabled = ready.horizontalLockEnabled,
                lastOpenedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private fun closeCurrentDocument() {
        searchJob?.cancel()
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
