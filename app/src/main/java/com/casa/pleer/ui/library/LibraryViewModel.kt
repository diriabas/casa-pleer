package com.casa.pleer.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.casa.pleer.data.MediaStoreMusicRepository
import com.casa.pleer.domain.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface LibraryState {
    data object Loading : LibraryState
    data object Empty : LibraryState
    data class Loaded(val tracks: List<Track>) : LibraryState
    data class Error(val message: String) : LibraryState
}

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MediaStoreMusicRepository(app)
    private val _state = MutableStateFlow<LibraryState>(LibraryState.Loading)
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.value = LibraryState.Loading
            _state.value = try {
                val tracks = repository.loadTracks()
                if (tracks.isEmpty()) LibraryState.Empty else LibraryState.Loaded(tracks)
            } catch (e: Exception) {
                LibraryState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
