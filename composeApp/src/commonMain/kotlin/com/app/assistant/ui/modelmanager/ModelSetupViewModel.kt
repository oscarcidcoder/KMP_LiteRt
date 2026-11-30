package com.app.assistant.ui.modelmanager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.assistant.application.usecase.PrepareLocalModelUseCase
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ModelSetupUiState(
    val isChecking: Boolean = true,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val isReady: Boolean = false,
    val errorMessage: String? = null
)

class ModelSetupViewModel(
    private val modelStorage: ModelStoragePort,
    private val prepareLocalModel: PrepareLocalModelUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelSetupUiState())
    val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    private val modelUrl = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm"
    private val expectedSha256 = "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0"

    init {
        checkInitialStatus()
    }

    private fun checkInitialStatus() {
        viewModelScope.launch {
            val ready = modelStorage.isModelReady()
            if (ready) {
                prepareLocalModel(modelUrl, expectedSha256).collect {
                    _uiState.update { it.copy(isChecking = false, isReady = true, progress = 1f) }
                }
            } else {
                _uiState.update { it.copy(isChecking = false, isReady = false) }
            }
        }
    }

    fun startDownload() {
        if (_uiState.value.isDownloading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true, errorMessage = null, progress = 0f) }

            prepareLocalModel(modelUrl, expectedSha256)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            errorMessage = error.message ?: "Error al descargar el modelo"
                        )
                    }
                }
                .collect { progress ->
                    _uiState.update {
                        it.copy(
                            progress = progress,
                            isDownloading = progress < 1.0f,
                            isReady = progress >= 1.0f
                        )
                    }
                }
        }
    }
}
