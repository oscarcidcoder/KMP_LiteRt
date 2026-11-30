package com.app.assistant.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.assistant.application.usecase.ObserveConversationUseCase
import com.app.assistant.application.usecase.SendMessageUseCase
import com.app.assistant.domain.model.Message
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val error: String? = null
)

class ChatViewModel(
    private val conversationId: String,
    observeConversationUseCase: ObserveConversationUseCase,
    private val sendMessageUseCase: SendMessageUseCase
) : ViewModel() {

    private val _inputText = MutableStateFlow("")
    private val _isGenerating = MutableStateFlow(false)
    private val _streamingContent = MutableStateFlow<String?>(null)
    private val _error = MutableStateFlow<String?>(null)

    private var generationJob: Job? = null

    val uiState: StateFlow<ChatUiState> = combine(
        observeConversationUseCase(conversationId),
        _inputText,
        _isGenerating,
        _streamingContent,
        _error
    ) { persistedMessages, input, generating, streamingText, errorMsg ->

        val combinedMessages = if (generating && streamingText != null) {
            persistedMessages + Message(
                id = STREAMING_MESSAGE_ID,
                content = streamingText,
                role = Message.Role.ASSISTANT,
                timestamp = Long.MAX_VALUE
            )
        } else {
            persistedMessages
        }

        ChatUiState(
            messages = combinedMessages,
            inputText = input,
            isGenerating = generating,
            error = errorMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState()
    )

    fun onInputChanged(text: String) {
        _inputText.value = text
    }

    fun sendMessage() {
        val text = _inputText.value.trim()
        if (text.isEmpty() || _isGenerating.value) return

        _inputText.value = ""
        _error.value = null
        _isGenerating.value = true
        _streamingContent.value = ""

        generationJob = viewModelScope.launch {
            sendMessageUseCase(conversationId, text)
                .catch { throwable ->
                    _streamingContent.value = null
                    _isGenerating.value = false
                    _error.value = throwable.message ?: "Error al generar respuesta con Gemma 4B"
                }
                .onCompletion {
                    _streamingContent.value = null
                    _isGenerating.value = false
                }
                .collect { chunk ->
                    _streamingContent.update { current -> (current ?: "") + chunk }
                }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        _streamingContent.value = null
        _isGenerating.value = false
    }

    companion object {
        private const val STREAMING_MESSAGE_ID = "ephemeral-streaming-assistant-msg"
    }
}
