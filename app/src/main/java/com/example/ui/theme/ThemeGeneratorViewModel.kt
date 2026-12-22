package com.example.ui.theme

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.settings.SettingsRepository
import com.example.ui.ai.AiApiKeyStore
import com.example.ui.ai.GeminiDirectApiClient
import com.example.ui.ai.StoredAiKeyConfig
import com.example.ui.ai.maskApiKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "ThemeGeneratorVM"
private const val KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"
private const val DEFAULT_THEME_MODEL = "gemini-3.5-flash-lite"
private const val THEME_TIMEOUT_MS = 28_000L

private const val THEME_SYSTEM_INSTRUCTION = """
You are a master mobile UI color designer for Ventar Calculator, a frosted Liquid Glass calculator app.
Given the user's theme idea (in any language, e.g., English or Bengali), design a cohesive, visually stunning, high-contrast glassmorphism color palette.
Return ONLY a valid JSON object matching this exact schema (all colors must be 6-digit hex strings like "#0B1F5E"):
{
  "name": "Short creative 2-3 word theme name",
  "isDark": true,
  "bgTop": "#HEX",
  "bgMid": "#HEX",
  "bgBottom": "#HEX",
  "orbBlue": "#HEX",
  "orbCyan": "#HEX",
  "orbViolet": "#HEX",
  "operatorTop": "#HEX",
  "operatorBottom": "#HEX",
  "equalsTop": "#HEX",
  "equalsBottom": "#HEX",
  "pillActiveTop": "#HEX",
  "pillActiveBottom": "#HEX",
  "chartLine": "#HEX"
}
Rules:
- For dark themes (isDark: true), bgTop/bgMid/bgBottom must be rich deep colors so white text pops clearly.
- For light themes (isDark: false), bgTop/bgMid/bgBottom must be soft airy pastels so dark navy text pops clearly.
- orbBlue, orbCyan, orbViolet are glowing ambient aurora blobs that harmonize with the user's idea.
- operatorTop/operatorBottom and equalsTop/equalsBottom should be vibrant, rich gradient pairs with clear contrast for white button symbols.
- Keep it harmonious, tasteful, and premium—never muddy or garish.
"""

data class ThemeGeneratorUiState(
    val promptInput: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val previewTheme: CustomGlassTheme? = null,
    val appliedToastNonce: Int = 0,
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

private fun resolveBuildConfigGeminiKey(): String? {
    val raw = BuildConfig.GEMINI_API_KEY.trim()
    return if (raw.isNotEmpty() && raw != KEY_PLACEHOLDER) raw else null
}

class ThemeGeneratorViewModel(
    private val apiKeyStore: AiApiKeyStore,
    private val settingsRepository: SettingsRepository,
    private val directApiClient: GeminiDirectApiClient = GeminiDirectApiClient()
) : ViewModel() {

    private val buildConfigKey: String? = resolveBuildConfigGeminiKey()
    private var cachedBuildConfigModel: String? = null
    private var cachedKeyConfig: StoredAiKeyConfig = apiKeyStore.loadConfig()

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<ThemeGeneratorUiState> = _uiState.asStateFlow()

    private fun buildInitialState(): ThemeGeneratorUiState {
        val activeMask = if (cachedKeyConfig.hasCustomKey) {
            cachedKeyConfig.maskedKey
        } else {
            maskApiKey(buildConfigKey)
        }
        return ThemeGeneratorUiState(
            hasCustomApiKey = cachedKeyConfig.hasCustomKey,
            hasBuildConfigKey = buildConfigKey != null,
            maskedApiKey = activeMask,
            customModelOverride = cachedKeyConfig.modelOverride,
            resolvedMidFastModel = cachedKeyConfig.resolvedMidFastModel,
            resolvedTurboFastModel = cachedKeyConfig.resolvedTurboFastModel
        )
    }

    fun refreshKeyConfig() {
        cachedKeyConfig = apiKeyStore.loadConfig()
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
                resolvedMidFastModel = cachedKeyConfig.resolvedMidFastModel ?: cachedBuildConfigModel,
                resolvedTurboFastModel = cachedKeyConfig.resolvedTurboFastModel ?: cachedBuildConfigModel
            )
        }
    }

    fun onPromptChanged(value: String) {
        _uiState.update { it.copy(promptInput = value.take(240), errorMessage = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun discardPreview() {
        _uiState.update { it.copy(previewTheme = null, errorMessage = null) }
    }

    fun clearApiKeyError() {
        _uiState.update { it.copy(apiKeyError = null) }
    }

    fun saveApiKey(rawApiKey: String, modelOverride: String, onSaved: () -> Unit = {}) {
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
                apiKeyStore.saveConfig(
                    rawApiKey = cleanedKey,
                    modelOverride = modelOverride,
                    resolvedMidFastModel = validated.midFastModel,
                    resolvedTurboFastModel = validated.turboFastModel
                )
                cachedKeyConfig = apiKeyStore.loadConfig()
                _uiState.update {
                    it.copy(
                        hasCustomApiKey = cachedKeyConfig.hasCustomKey,
                        maskedApiKey = cachedKeyConfig.maskedKey,
                        customModelOverride = cachedKeyConfig.modelOverride,
                        resolvedMidFastModel = cachedKeyConfig.resolvedMidFastModel,
                        resolvedTurboFastModel = cachedKeyConfig.resolvedTurboFastModel,
                        isSavingApiKey = false,
                        apiKeyError = null,
                        errorMessage = null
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
        apiKeyStore.clearConfig()
        cachedKeyConfig = StoredAiKeyConfig(null, "", null, null)
        _uiState.update {
            it.copy(
                hasCustomApiKey = false,
                maskedApiKey = maskApiKey(buildConfigKey),
                customModelOverride = "",
                resolvedMidFastModel = cachedBuildConfigModel,
                resolvedTurboFastModel = cachedBuildConfigModel,
                apiKeyError = null
            )
        }
    }

    private suspend fun resolveActiveCredentials(): Pair<String, String>? {
        cachedKeyConfig = apiKeyStore.loadConfig()
        if (cachedKeyConfig.hasCustomKey) {
            val key = requireNotNull(cachedKeyConfig.apiKey)
            val model = cachedKeyConfig.modelOverride.ifBlank {
                cachedKeyConfig.resolvedMidFastModel
                    ?: cachedKeyConfig.resolvedTurboFastModel
                    ?: DEFAULT_THEME_MODEL
            }
            return key to model
        }
        val bundledKey = buildConfigKey ?: return null
        val cachedModel = cachedBuildConfigModel
        if (cachedModel != null) return bundledKey to cachedModel

        val validated = directApiClient.validateApiKey(bundledKey, "")
        cachedBuildConfigModel = validated.midFastModel
        _uiState.update {
            it.copy(
                resolvedMidFastModel = validated.midFastModel,
                resolvedTurboFastModel = validated.turboFastModel
            )
        }
        return bundledKey to validated.midFastModel
    }

    fun generateTheme(overridePrompt: String? = null) {
        val idea = (overridePrompt ?: _uiState.value.promptInput).trim()
        if (idea.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Describe your theme idea first.") }
            return
        }
        if (_uiState.value.isGenerating) return

        _uiState.update {
            it.copy(
                promptInput = idea,
                isGenerating = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val credentials = resolveActiveCredentials()
                if (credentials == null) {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            errorMessage = "No Gemini API key configured yet. Tap the key icon above or set it in Personal AI."
                        )
                    }
                    return@launch
                }

                val (apiKey, modelName) = credentials
                val rawJson = withTimeout(THEME_TIMEOUT_MS) {
                    directApiClient.generateJsonContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = THEME_SYSTEM_INSTRUCTION,
                        prompt = "Create a Liquid Glass calculator app theme inspired by: \"$idea\"",
                        temperature = 0.9,
                        maxOutputTokens = 700
                    )
                }

                val parsedTheme = parseThemeJsonFromAi(rawJson, idea)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        previewTheme = parsedTheme,
                        errorMessage = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Theme generation timed out", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = "Theme generation timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Theme generation failed", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Could not generate theme. Please try again."
                    )
                }
            }
        }
    }

    fun applyTheme(theme: CustomGlassTheme) {
        viewModelScope.launch {
            settingsRepository.saveCustomTheme(theme, setActive = true)
            _uiState.update {
                it.copy(
                    previewTheme = null,
                    appliedToastNonce = it.appliedToastNonce + 1
                )
            }
        }
    }

    fun selectSavedTheme(themeId: String) {
        viewModelScope.launch {
            settingsRepository.setActiveCustomThemeId(themeId)
            _uiState.update { it.copy(appliedToastNonce = it.appliedToastNonce + 1) }
        }
    }

    fun deleteSavedTheme(themeId: String) {
        viewModelScope.launch {
            settingsRepository.deleteCustomTheme(themeId)
        }
    }

    fun resetToDefaultTheme() {
        viewModelScope.launch {
            settingsRepository.setActiveCustomThemeId(null)
            _uiState.update { it.copy(previewTheme = null) }
        }
    }

    class Factory(
        private val apiKeyStore: AiApiKeyStore,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ThemeGeneratorViewModel(
                apiKeyStore = apiKeyStore,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}
