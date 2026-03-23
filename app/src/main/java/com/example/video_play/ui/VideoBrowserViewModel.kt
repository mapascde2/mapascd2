package com.example.video_play.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.video_play.data.BrowserItem
import com.example.video_play.data.VideoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PREFS = "video_play"
private const val KEY_BASE_URL = "base_url"
const val DEFAULT_MEDIA_SERVER_URL = "http://192.168.10.197:8000"

data class BrowserUiState(
    val baseUrl: String,
    val currentUrl: String,
    val items: List<BrowserItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

class VideoBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS, Application.MODE_PRIVATE)

    private val initialBase = prefs.getString(KEY_BASE_URL, DEFAULT_MEDIA_SERVER_URL)
        ?.trim()
        ?.trimEnd('/')
        ?: DEFAULT_MEDIA_SERVER_URL

    // 🎾 OPTIMIZACIÓN: Cache de listados para evitar re-fetchear
    private val directoryCache = mutableMapOf<String, List<BrowserItem>>()

    private val _state = MutableStateFlow(
        BrowserUiState(
            baseUrl = initialBase,
            currentUrl = normalizeToDirectory(initialBase),
        ),
    )
    val state: StateFlow<BrowserUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun setBaseUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
        prefs.edit().putString(KEY_BASE_URL, normalized).apply()
        // 🎾 OPTIMIZACIÓN: Limpiar cache al cambiar servidor
        directoryCache.clear()
        _state.update {
            it.copy(
                baseUrl = normalized,
                currentUrl = normalizeToDirectory(normalized),
                error = null,
            )
        }
        refresh()
    }

    fun openDirectory(item: BrowserItem) {
        if (!item.isDirectory) return
        _state.update { it.copy(currentUrl = item.url, error = null) }
        refresh()
    }

    fun goUp() {
        val cur = _state.value.currentUrl.trimEnd('/')
        val base = _state.value.baseUrl.trimEnd('/')
        if (cur.length <= base.length) return
        val parent = cur.substringBeforeLast("/")
        if (parent.length < base.length) return
        if (!parent.startsWith(base)) return
        val next = if (parent == base) normalizeToDirectory(base) else "$parent/"
        _state.update { it.copy(currentUrl = next, error = null) }
        refresh()
    }

    fun canGoUp(): Boolean {
        val cur = _state.value.currentUrl.trimEnd('/')
        val base = _state.value.baseUrl.trimEnd('/')
        return cur.length > base.length
    }

    fun refresh() {
        viewModelScope.launch {
            val currentUrl = _state.value.currentUrl
            
            // 🎾 OPTIMIZACIÓN: Usar cache si existe
            val cached = directoryCache[currentUrl]
            if (cached != null) {
                _state.update { it.copy(items = cached, isLoading = false, error = null) }
                return@launch
            }
            
            _state.update { it.copy(isLoading = true, error = null) }
            val result = VideoRepository.fetchListing(currentUrl)
            result.fold(
                onSuccess = { list ->
                    directoryCache[currentUrl] = list
                    _state.update { it.copy(items = list, isLoading = false, error = null) }
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: e::class.java.simpleName,
                        )
                    }
                },
            )
        }
    }

    private fun normalizeToDirectory(base: String): String {
        val b = base.trim().trimEnd('/')
        return "$b/"
    }
