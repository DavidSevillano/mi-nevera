package com.burixer85.minevera.image.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.image.data.LocalImageStore
import com.burixer85.minevera.image.domain.ImageSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImagePickerState(
    val query: String = "",
    val photos: List<String> = emptyList(),
    val loading: Boolean = false,
    val nothingFound: Boolean = false,
)

/** Photos from the internet for a product: searched by its name when the picker opens, or by what the user types. */
@HiltViewModel
class ImagePickerViewModel @Inject constructor(
    private val imageSearch: ImageSearch,
    private val images: LocalImageStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ImagePickerState())
    val state: StateFlow<ImagePickerState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun open(productName: String) {
        _state.value = ImagePickerState(query = productName.trim())
        search()
    }

    /** Only updates the text: searching waits for the keyboard's search key, to spare requests. */
    fun onQueryChange(query: String) = _state.update { it.copy(query = query) }

    fun search() {
        val query = _state.value.query
        searchJob?.cancel()
        if (query.isBlank()) {
            _state.update { it.copy(photos = emptyList(), loading = false, nothingFound = false) }
            return
        }
        _state.update { it.copy(loading = true, nothingFound = false) }
        searchJob = viewModelScope.launch {
            val photos = imageSearch.search(query)
            _state.update { it.copy(photos = photos, loading = false, nothingFound = photos.isEmpty()) }
        }
    }

    fun newPhoto(): LocalImageStore.NewPhoto = images.newPhoto()

    fun discard(address: String) = images.discard(address)

    /** Copies a gallery picture into the app and hands back its address; nothing happens if it cannot be read. */
    fun import(uri: Uri, onDone: (String) -> Unit) {
        viewModelScope.launch { images.import(uri)?.let(onDone) }
    }
}
