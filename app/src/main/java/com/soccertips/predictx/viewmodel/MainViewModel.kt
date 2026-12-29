package com.soccertips.predictx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soccertips.predictx.repository.PreloadNetworkState
import com.soccertips.predictx.repository.PreloadRepository
import com.soccertips.predictx.util.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preloadRepository: PreloadRepository,
    private val networkUtils: NetworkUtils
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState>(UiState.Initial)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var offlineDebounceJob: Job? = null

    init {
        viewModelScope.launch {
            networkUtils.observeConnectivity().collect { isOnline ->
                if (isOnline) {
                    offlineDebounceJob?.cancel()
                    offlineDebounceJob = null
                    _uiState.value = UiState.Success

                    // Automatically recover if startup preloading skipped while device was offline/dozing
                    if (preloadRepository.networkState.value is PreloadNetworkState.Unavailable) {
                        preloadRepository.preloadCategoryData()
                    }
                } else {
                    // Debounce offline state briefly to avoid false banners during Wi-Fi <-> cellular handoffs
                    offlineDebounceJob?.cancel()
                    offlineDebounceJob = viewModelScope.launch {
                        delay(1_200L)
                        if (!networkUtils.isNetworkAvailable()) {
                            _uiState.value = UiState.NetworkError
                        }
                    }
                }
            }
        }
    }

    fun retryNetworkOperation() {
        viewModelScope.launch {
            if (networkUtils.isNetworkAvailable()) {
                _uiState.value = UiState.Success
                preloadRepository.preloadCategoryData()
            } else {
                _uiState.value = UiState.NetworkError
            }
        }
    }

    sealed class UiState {
        object Initial : UiState()
        object Loading : UiState()
        object NetworkError : UiState()
        object Success : UiState()
    }
}