package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AppAssistantAiService
import com.example.data.remote.GeminiChatMessage
import com.example.data.remote.GeminiChatRepository
import com.example.data.remote.GeminiChatRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "GeminiChatViewModel"

sealed interface GeminiHistoryUiState {
    data object Loading : GeminiHistoryUiState
    data class Success(val messages: List<GeminiChatMessage>) : GeminiHistoryUiState
    data class Error(val message: String) : GeminiHistoryUiState
}

sealed interface GeminiSendUiState {
    data object Idle : GeminiSendUiState
    data object Loading : GeminiSendUiState
    data class Streaming(val partialText: String) : GeminiSendUiState
    data class Error(val message: String) : GeminiSendUiState
}

class GeminiChatViewModel(
    private val repository: GeminiChatRepository,
    private val aiService: AppAssistantAiService = AppAssistantAiService(),
) : ViewModel() {

    val historyState: StateFlow<GeminiHistoryUiState> = repository.observeMessages()
        .map<List<GeminiChatMessage>, GeminiHistoryUiState> { GeminiHistoryUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(
                GeminiHistoryUiState.Error(
                    rootError.message ?: "Gagal memuat riwayat percakapan Gemini.",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = GeminiHistoryUiState.Loading,
        )

    private val _sendState = MutableStateFlow<GeminiSendUiState>(GeminiSendUiState.Idle)
    val sendState: StateFlow<GeminiSendUiState> = _sendState.asStateFlow()

    private val _isClearing = MutableStateFlow(false)
    val isClearing: StateFlow<Boolean> = _isClearing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.syncSignedInUserProfile()
        }
    }

    fun askQuestion(rawQuestion: String, topic: String? = null) {
        val question = rawQuestion.trim()
        if (question.isEmpty()) return
        if (_sendState.value is GeminiSendUiState.Loading ||
            _sendState.value is GeminiSendUiState.Streaming
        ) {
            return
        }

        viewModelScope.launch {
            _sendState.value = GeminiSendUiState.Loading
            try {
                val priorMessages = (historyState.value as? GeminiHistoryUiState.Success)
                    ?.messages
                    .orEmpty()

                val saveUserResult = repository.addMessage(
                    role = GeminiChatRole.USER,
                    text = question,
                    topic = topic,
                )
                saveUserResult.onFailure { err ->
                    _sendState.value = GeminiSendUiState.Error(
                        err.localizedMessage ?: "Gagal menyimpan pertanyaan ke Cloud.",
                    )
                    return@launch
                }

                val reply = aiService.askAboutAppStream(
                    question = question,
                    historyMessages = priorMessages,
                    onStreamingChunk = { partial ->
                        _sendState.value = GeminiSendUiState.Streaming(partial)
                    },
                )

                val saveAssistantResult = repository.addMessage(
                    role = GeminiChatRole.ASSISTANT,
                    text = reply.text,
                    topic = topic,
                    modelUsed = reply.modelUsed,
                )
                saveAssistantResult.onFailure { err ->
                    _sendState.value = GeminiSendUiState.Error(
                        err.localizedMessage ?: "Jawaban diterima, tetapi gagal menyimpan ke riwayat.",
                    )
                    return@launch
                }

                _sendState.value = GeminiSendUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Q&A timed out after fallback attempt", e)
                _sendState.value = GeminiSendUiState.Error(
                    "Permintaan ke Google Gemini timeout. Silakan coba lagi.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Q&A failed", e)
                _sendState.value = GeminiSendUiState.Error(
                    e.localizedMessage ?: "Gagal menghubungi Google Gemini.",
                )
            }
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            _isClearing.value = true
            try {
                repository.clearConversation().onFailure { err ->
                    _sendState.value = GeminiSendUiState.Error(
                        err.localizedMessage ?: "Gagal menghapus riwayat percakapan.",
                    )
                }
            } finally {
                _isClearing.value = false
            }
        }
    }

    fun dismissSendError() {
        if (_sendState.value is GeminiSendUiState.Error) {
            _sendState.value = GeminiSendUiState.Idle
        }
    }
}
