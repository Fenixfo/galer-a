package com.fenixfo.galeria.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fenixfo.galeria.data.MediaItem
import com.fenixfo.galeria.data.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface GalleryState {
    data object Loading : GalleryState
    data class Ready(val items: List<MediaItem>) : GalleryState
    data object Error : GalleryState
}

class GalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MediaRepository(application.contentResolver)
    private val _state = MutableStateFlow<GalleryState>(GalleryState.Loading)
    val state: StateFlow<GalleryState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = try {
                GalleryState.Ready(repository.loadMedia())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                GalleryState.Error
            }
        }
    }
}
