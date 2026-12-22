package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "PersonalAiViewModel"
private const val MID_FAST_TIMEOUT_MS = 35_000L
private const val TURBO_FAST_TIMEOUT_MS = 18_000L
private const val TURBO_MAX_OUTPUT_TOKENS = 320
private const val TURBO_TEMPERATURE = 0.2
private const val TURBO_HISTORY_WINDOW = 4
private const val KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"

private const val DEFAULT_MID_FAST_MODEL = "gemini-3.5-flash-lite"
private const val DEFAULT_TURBO_FAST_MODEL = "gemini-3.5-flash-lite"

enum class AiSpeedMode {
    MID_FAST,
    TURBO_FAST
}

data class AiChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val modeLabel: String = "",
    val isStreaming: Boolean = false
)

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data object Loading : AiGenerationState
    data class Streaming(val text: String) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

data class PersonalAiUiState(
    val mode: AiSpeedMode = AiSpeedMode.MID_FAST,
    val messages: List<AiChatMessage> = emptyList(),
    val generationState: AiGenerationState = AiGenerationState.Idle,
    val hasCustomApiKey: Boolean = false,
    val hasBuildConfigKey: Boolean = false,
    val maskedApiKey: String = "",
    val customModelOverride: String = "",
    val resolvedMidFastModel: String? = null,
    val resolvedTurboFastModel: String? = null,
    val isSavingApiKey: Boolean = false,
    val apiKeyError: String? = null
) {
    val hasAnyApiKey: Boolean get() = hasCustomApiKey || hasBuildConfigKey
}

private fun resolveBuildConfigApiKey(): String? {
    val raw = BuildConfig.GEMINI_API_KEY.trim()
    return if (raw.isNotEmpty() && raw != KEY_PLACEHOLDER) raw else null
}

class PersonalAiViewModel(
    private val apiKeyStore: AiApiKeyStore? = null,
    private val directApiClient: GeminiDirectApiClient = GeminiDirectApiClient()
) : ViewModel() {

    private val midFastPromptText =
        "You are a helpful, friendly, and concise personal AI assistant built into Ventar Calculator. " +
            "Help with math, step-by-step calculations, currency/unit concepts, writing, coding, " +
            "summaries, and everyday questions. Reply in the same language the user writes in " +
            "(for example Bengali or English). Keep answers clear, accurate, and easy to read on a phone."

    private val turboFastPromptText =
        "You are an ultra-fast personal AI inside Ventar Calculator. " +
            "Give the direct answer immediately in 1–3 short sentences with zero filler or preamble. " +
            "Reply in the user's language (Bengali or English)."

    private val buildConfigKey: String? = resolveBuildConfigApiKey()
    private var cachedBuildConfigModels: Pair<String, String>? = null

    private var cachedKeyConfig: StoredAiKeyConfig = apiKeyStore?.loadConfig()
        ?: StoredAiKeyConfig(null, "", null, null)

    private val conversationHistory = mutableListOf<AiChatTurn>()
    private var nextId = 1L

    private val _uiState = MutableStateFlow(buildInitialUiState())
    val uiState: StateFlow<PersonalAiUiState> = _uiState.asStateFlow()

    private fun buildInitialUiState(): PersonalAiUiState {
        val activeMask = if (cachedKeyConfig.hasCustomKey) {
            cachedKeyConfig.maskedKey
        } else {
            maskApiKey(buildConfigKey)
        }
        return PersonalAiUiState(
            hasCustomApiKey = cachedKeyConfig.hasCustomKey,
            hasBuildConfigKey = buildConfigKey != null,
            maskedApiKey = activeMask,
            customModelOverride = cachedKeyConfig.modelOverride,
            resolvedMidFastModel = cachedKeyConfig.resolvedMidFastModel,
            resolvedTurboFastModel = cachedKeyConfig.resolvedTurboFastModel
        )
    }

    fun selectMode(mode: AiSpeedMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun clearChat() {
        conversationHistory.clear()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                generationState = AiGenerationState.Idle
            )
        }
    }

    fun dismissError() {
        _uiState.update {
            if (it.generationState is AiGenerationState.Error) {
                it.copy(generationState = AiGenerationState.Idle)
            } else {
                it
            }
        }
    }

    fun clearApiKeyError() {
        _uiState.update { it.copy(apiKeyError = null) }
    }

    fun refreshKeyConfig() {
        cachedKeyConfig = apiKeyStore?.loadConfig() ?: StoredAiKeyConfig(null, "", null, null)
        val activeMask = if (cachedKeyConfig.hasCustomKey) {
            cachedKeyConfig.maskedKey
        } else {
            maskApiKey(buildConfigKey)
        }
        _uiState.update {
            it.copy(
                hasCustomApiKey = cachedKeyConfig.hasCustomKey,
                hasBuildConfigKey = buildConfigKey != null,
                maskedApiKey = activeMask,
                customModelOverride = cachedKeyConfig.modelOverride,
                resolvedMidFastModel = cachedKeyConfig.resolvedMidFastModel ?: cachedBuildConfigModels?.first,
                resolvedTurboFastModel = cachedKeyConfig.resolvedTurboFastModel ?: cachedBuildConfigModels?.second
            )
        }
    }

    fun saveApiKey(rawApiKey: String, modelOverride: String, onSaved: () -> Unit = {}) {
        val store = apiKeyStore ?: return
        val cleanedKey = rawApiKey.trim()
        if (cleanedKey.isEmpty()) {
            _uiState.update { it.copy(apiKeyError = "Please enter your Gemini API key.") }
            return
        }
        if (_uiState.value.isSavingApiKey) return

        _uiState.update { it.copy(isSavingApiKey = true, apiKeyError = null) }
        viewModelScope.launch {
            try {
                val validated = directApiClient.validateApiKey(cleanedKey, modelOverride)
                store.saveConfig(
                    rawApiKey = cleanedKey,
                    modelOverride = modelOverride,
                    resolvedMidFastModel = validated.midFastModel,
                    resolvedTurboFastModel = validated.turboFastModel
                )
                cachedKeyConfig = store.loadConfig()
                _uiState.update {
                    it.copy(
                        hasCustomApiKey = cachedKeyConfig.hasCustomKey,
                        maskedApiKey = cachedKeyConfig.maskedKey,
                        customModelOverride = cachedKeyConfig.modelOverride,
                        resolvedMidFastModel = cachedKeyConfig.resolvedMidFastModel,
                        resolvedTurboFastModel = cachedKeyConfig.resolvedTurboFastModel,
                        isSavingApiKey = false,
                        apiKeyError = null,
                        generationState = if (it.generationState is AiGenerationState.Error) {
                            AiGenerationState.Idle
                        } else {
                            it.generationState
                        }
                    )
                }
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "API key verification failed", e)
                _uiState.update {
                    it.copy(
                        isSavingApiKey = false,
                        apiKeyError = e.localizedMessage ?: "Could not verify API key."
                    )
                }
            }
        }
    }

    fun removeApiKey() {
        apiKeyStore?.clearConfig()
        cachedKeyConfig = StoredAiKeyConfig(null, "", null, null)
        _uiState.update {
            it.copy(
                hasCustomApiKey = false,
                maskedApiKey = maskApiKey(buildConfigKey),
                customModelOverride = "",
                resolvedMidFastModel = cachedBuildConfigModels?.first,
                resolvedTurboFastModel = cachedBuildConfigModels?.second,
                apiKeyError = null
            )
        }
    }

    private fun appendStreamingChunk(
        aiMsgId: Long,
        label: String,
        partial: String,
        insertedBubble: Boolean
    ) {
        if (!insertedBubble) {
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + AiChatMessage(
                        id = aiMsgId,
                        isUser = false,
                        text = partial,
                        modeLabel = label,
                        isStreaming = true
                    ),
                    generationState = AiGenerationState.Streaming(partial)
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id == aiMsgId) {
                            msg.copy(text = partial, modeLabel = label, isStreaming = true)
                        } else {
                            msg
                        }
                    },
                    generationState = AiGenerationState.Streaming(partial)
                )
            }
        }
    }

    private suspend fun resolveActiveCredentials(config: StoredAiKeyConfig): Triple<String, String, String>? {
        if (config.hasCustomKey) {
            val key = requireNotNull(config.apiKey)
            val midFast = config.modelOverride.ifBlank {
                config.resolvedMidFastModel ?: DEFAULT_MID_FAST_MODEL
            }
            val turboFast = config.modelOverride.ifBlank {
                config.resolvedTurboFastModel ?: config.resolvedMidFastModel ?: DEFAULT_TURBO_FAST_MODEL
            }
            return Triple(key, midFast, turboFast)
        }

        val bundledKey = buildConfigKey ?: return null
        val cached = cachedBuildConfigModels
        if (cached != null) {
            return Triple(bundledKey, cached.first, cached.second)
        }

        val validated = directApiClient.validateApiKey(bundledKey, "")
        cachedBuildConfigModels = validated.midFastModel to validated.turboFastModel
        _uiState.update {
            it.copy(
                resolvedMidFastModel = validated.midFastModel,
                resolvedTurboFastModel = validated.turboFastModel
            )
        }
        return Triple(bundledKey, validated.midFastModel, validated.turboFastModel)
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        val currentState = _uiState.value
        if (currentState.generationState is AiGenerationState.Loading ||
            currentState.generationState is AiGenerationState.Streaming
        ) {
            return
        }

        val userMsgId = nextId++
        val aiMsgId = nextId++
        val selectedMode = currentState.mode
        val historySnapshot = conversationHistory.toList()
        val keyConfig = cachedKeyConfig

        _uiState.update { state ->
            state.copy(
                messages = state.messages + AiChatMessage(
                    id = userMsgId,
                    isUser = true,
                    text = prompt
                ),
                generationState = AiGenerationState.Loading
            )
        }

        viewModelScope.launch {
            try {
                val credentials = resolveActiveCredentials(keyConfig)
                if (credentials == null) {
                    _uiState.update { state ->
                        state.copy(
                            generationState = AiGenerationState.Error(
                                "No Gemini API key configured yet. Add GEMINI_API_KEY in AI Studio Secrets and rebuild, or tap the key icon above to enter your key."
                            )
                        )
                    }
                    return@launch
                }

                val (apiKey, midFastName, turboFastName) = credentials
                val isTurbo = selectedMode == AiSpeedMode.TURBO_FAST
                val label = if (isTurbo) "Turbo-Fast" else "Mid-Fast"
                val timeoutMs = if (isTurbo) TURBO_FAST_TIMEOUT_MS else MID_FAST_TIMEOUT_MS
                val historyToSend = if (isTurbo) {
                    historySnapshot.takeLast(TURBO_HISTORY_WINDOW)
                } else {
                    historySnapshot
                }

                val buffer = StringBuilder()
                var insertedBubble = false
                val replyText = withTimeout(timeoutMs) {
                    directApiClient.streamChat(
                        apiKey = apiKey,
                        modelName = if (isTurbo) turboFastName else midFastName,
                        thinkingLevel = "MINIMAL",
                        systemInstruction = if (isTurbo) turboFastPromptText else midFastPromptText,
                        history = historyToSend,
                        prompt = prompt,
                        maxOutputTokens = if (isTurbo) TURBO_MAX_OUTPUT_TOKENS else null,
                        temperature = if (isTurbo) TURBO_TEMPERATURE else null,
                        onChunk = { delta ->
                            buffer.append(delta)
                            appendStreamingChunk(aiMsgId, label, buffer.toString(), insertedBubble)
                            insertedBubble = true
                        }
                    )
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(AiChatTurn("user", prompt))
                    conversationHistory.add(AiChatTurn("model", replyText))
                    _uiState.update { state ->
                        val hasBubble = state.messages.any { it.id == aiMsgId }
                        val updatedMessages = if (hasBubble) {
                            state.messages.map { msg ->
                                if (msg.id == aiMsgId) {
                                    msg.copy(text = replyText, modeLabel = label, isStreaming = false)
                                } else {
                                    msg
                                }
                            }
                        } else {
                            state.messages + AiChatMessage(
                                id = aiMsgId,
                                isUser = false,
                                text = replyText,
                                modeLabel = label,
                                isStreaming = false
                            )
                        }
                        state.copy(
                            messages = updatedMessages,
                            generationState = AiGenerationState.Idle
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.filterNot { it.id == aiMsgId },
                            generationState = AiGenerationState.Error("AI returned an empty response.")
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.filterNot { it.id == aiMsgId && it.text.isBlank() },
                        generationState = AiGenerationState.Error("Request timed out. Please try again.")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini API generation failed", e)
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.filterNot { it.id == aiMsgId && it.text.isBlank() },
                        generationState = AiGenerationState.Error(
                            e.localizedMessage ?: "Could not reach Gemini API. Please try again."
                        )
                    )
                }
            }
        }
    }

    class Factory(private val apiKeyStore: AiApiKeyStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PersonalAiViewModel(apiKeyStore = apiKeyStore) as T
        }
    }
}
