package com.gabrielifrim.signet

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReadingPosition
import com.gabrielifrim.signet.core.pdfrender.OpenedPdfSource
import com.gabrielifrim.signet.core.pdfrender.PdfDocumentSession
import com.gabrielifrim.signet.core.pdfrender.PdfEngine
import com.gabrielifrim.signet.core.pdfrender.PdfOpenResult
import com.gabrielifrim.signet.core.pdfrender.PdfSourceOpener
import com.gabrielifrim.signet.core.pdfrender.TileBitmapCache
import com.gabrielifrim.signet.core.ui.motion.AmbianceMode
import com.gabrielifrim.signet.data.SignetPreferencesRepository
import com.gabrielifrim.signet.data.SignetSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ActiveSheet {
    NONE,
    PAGE_THEMES,
    SETTINGS,
}

enum class ReaderErrorKind {
    PASSWORD_REQUIRED,
    GENERIC,
}

data class RestoredViewportHint(
    val zoomScale: Float,
    val normalizedOffsetX: Float,
    val normalizedOffsetY: Float,
)

sealed interface ReaderUiState {
    data object Idle : ReaderUiState
    data class Loading(val displayName: String) : ReaderUiState
    data class Error(val kind: ReaderErrorKind, val displayName: String) : ReaderUiState
    data class Ready(
        val documentKey: String,
        val displayName: String,
        val uriString: String,
        val session: PdfDocumentSession,
        val pageCount: Int,
        val currentPageIndex: Int,
        val currentPageSizePx: PageSizePx,
        val pageTheme: PageTheme,
        val restoredHint: RestoredViewportHint?,
        val zoomPercent: Int,
        val barsVisible: Boolean,
    ) : ReaderUiState
}

@HiltViewModel
class SignetViewModel @Inject constructor(
    private val pdfEngine: PdfEngine,
    private val sourceOpener: PdfSourceOpener,
    private val preferences: SignetPreferencesRepository,
) : ViewModel() {

    val settings: StateFlow<SignetSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SignetSettings())

    val recentPositions: StateFlow<List<ReadingPosition>> = preferences.recentPositionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _readerState = MutableStateFlow<ReaderUiState>(ReaderUiState.Idle)
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _homeNotice = MutableStateFlow<Boolean>(false)
    val homeNoticeMissingFile: StateFlow<Boolean> = _homeNotice.asStateFlow()

    val tileCache: TileBitmapCache = TileBitmapCache()

    private var activeSource: OpenedPdfSource? = null
    private var activeSession: PdfDocumentSession? = null
    private var lastDpi: Int = 320
    private var saveJob: Job? = null
    private var lastNormX: Float = 0f
    private var lastNormY: Float = 0f
    private var lastZoom: Float = 1f

    fun openUri(
        uri: Uri,
        dpi: Int,
        takePersistablePermission: Boolean = false,
        fromRecent: Boolean = false,
    ) {
        lastDpi = dpi.coerceAtLeast(120)
        _homeNotice.value = false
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
                    _homeNotice.value = true
                } else {
                    _readerState.value = ReaderUiState.Error(
                        kind = ReaderErrorKind.GENERIC,
                        displayName = preliminaryName,
                    )
                }
                return@launch
            }

            activeSource = source
            when (val openRes = pdfEngine.open(source.pfd)) {
                is PdfOpenResult.Success -> {
                    val session = openRes.document
                    activeSession = session
                    val saved = preferences.getPosition(source.documentKey)
                    val currentSettings = preferences.settingsFlow.first()

                    val restoredPage = (saved?.pageIndex ?: 0).coerceIn(0, session.pageCount - 1)
                    val restoredZoom = (saved?.zoomScale ?: 1f).coerceIn(0.5f, 12f)
                    val restoredX = saved?.normalizedOffsetX ?: 0f
                    val restoredY = saved?.normalizedOffsetY ?: 0f
                    val restoredTheme = saved?.pageTheme ?: currentSettings.defaultPageTheme

                    lastZoom = restoredZoom
                    lastNormX = restoredX
                    lastNormY = restoredY

                    val pageSize = session.getPageSizePx(restoredPage, lastDpi)

                    _readerState.value = ReaderUiState.Ready(
                        documentKey = source.documentKey,
                        displayName = source.displayName,
                        uriString = source.uriString,
                        session = session,
                        pageCount = session.pageCount,
                        currentPageIndex = restoredPage,
                        currentPageSizePx = pageSize,
                        pageTheme = restoredTheme,
                        restoredHint = RestoredViewportHint(
                            zoomScale = restoredZoom,
                            normalizedOffsetX = restoredX,
                            normalizedOffsetY = restoredY,
                        ),
                        zoomPercent = (restoredZoom * 100f).toInt(),
                        barsVisible = true,
                    )
                    persistPositionNow()
                }
                PdfOpenResult.PasswordRequired -> {
                    closeCurrentDocument()
                    _readerState.value = ReaderUiState.Error(
                        kind = ReaderErrorKind.PASSWORD_REQUIRED,
                        displayName = source.displayName,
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

    fun goToPage(pageIndex: Int) {
        val current = _readerState.value as? ReaderUiState.Ready ?: return
        val target = pageIndex.coerceIn(0, current.pageCount - 1)
        if (target == current.currentPageIndex) return

        viewModelScope.launch {
            val size = current.session.getPageSizePx(target, lastDpi)
            lastZoom = 1f
            lastNormX = 0f
            lastNormY = 0f
            _readerState.update { state ->
                val ready = state as? ReaderUiState.Ready ?: return@update state
                ready.copy(
                    currentPageIndex = target,
                    currentPageSizePx = size,
                    restoredHint = RestoredViewportHint(1f, 0f, 0f),
                    zoomPercent = 100,
                )
            }
            persistPositionNow()
        }
    }

    fun onViewportChanged(zoom: Float, normalizedX: Float, normalizedY: Float) {
        lastZoom = zoom
        lastNormX = normalizedX
        lastNormY = normalizedY
        val pct = (zoom * 100f).toInt().coerceIn(50, 1200)
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            if (ready.zoomPercent == pct && ready.restoredHint == null) {
                state
            } else {
                ready.copy(zoomPercent = pct, restoredHint = null)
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
            ready.copy(barsVisible = !ready.barsVisible)
        }
    }

    fun setPageTheme(theme: PageTheme) {
        _readerState.update { state ->
            val ready = state as? ReaderUiState.Ready ?: return@update state
            ready.copy(pageTheme = theme)
        }
        viewModelScope.launch {
            preferences.setDefaultPageTheme(theme)
        }
        persistPositionNow()
    }

    fun openSheet(sheet: ActiveSheet) {
        _activeSheet.value = sheet
    }

    fun dismissSheet() {
        _activeSheet.value = ActiveSheet.NONE
    }

    fun closeDocumentToHome() {
        persistPositionNow()
        viewModelScope.launch {
            closeCurrentDocument()
            _readerState.value = ReaderUiState.Idle
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAmbianceMode(mode: AmbianceMode) {
        viewModelScope.launch { preferences.setAmbianceMode(mode) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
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
        viewModelScope.launch {
            saveCurrentState()
        }
    }

    private suspend fun saveCurrentState() {
        val ready = _readerState.value as? ReaderUiState.Ready ?: return
        preferences.savePosition(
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
                lastOpenedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private fun closeCurrentDocument() {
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
