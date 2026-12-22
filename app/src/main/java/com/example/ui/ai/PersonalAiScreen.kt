package com.example.ui.ai

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassButtonStyle
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSegmentedControl
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.LocalAppStrings

@Composable
fun PersonalAiScreen(
    uiState: PersonalAiUiState,
    isOnline: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onSelectMode: (AiSpeedMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onSaveApiKey: (apiKey: String, modelOverride: String, onSaved: () -> Unit) -> Unit,
    onRemoveApiKey: () -> Unit,
    onClearApiKeyError: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showApiKeyDialog by remember { mutableStateOf(false) }

    val isBusy = uiState.generationState is AiGenerationState.Loading ||
        uiState.generationState is AiGenerationState.Streaming

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length, isImeVisible) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    fun submit(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || isBusy) return
        if (!isOnline) {
            Toast.makeText(context, "Offline — connect to internet to use AI", Toast.LENGTH_SHORT).show()
            return
        }
        onSendMessage(cleaned)
        inputText = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .widthIn(max = 620.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassTopBar(
            title = strings.personalAi,
            onLeadingClick = onBack,
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            onClearApiKeyError()
                            showApiKeyDialog = true
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (uiState.hasAnyApiKey) EmeraldGlow.copy(alpha = 0.20f) else palette.glassFillBottom
                            )
                            .border(
                                1.dp,
                                if (uiState.hasAnyApiKey) EmeraldGlow.copy(alpha = 0.65f) else palette.glassBorderTop.copy(alpha = 0.40f),
                                CircleShape
                            )
                            .testTag("ai_api_key_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = "API Key settings",
                            tint = if (uiState.hasAnyApiKey) EmeraldGlow else palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClearChat,
                        enabled = uiState.messages.isNotEmpty() && !isBusy,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.glassFillBottom)
                            .border(1.dp, palette.glassBorderTop.copy(alpha = 0.40f), CircleShape)
                            .testTag("ai_clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = strings.clearChat,
                            tint = if (uiState.messages.isNotEmpty() && !isBusy) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        LiquidGlassSegmentedControl(
            options = listOf(strings.midFast, strings.turboFast),
            selectedIndex = if (uiState.mode == AiSpeedMode.TURBO_FAST) 1 else 0,
            onSelect = { idx ->
                onSelectMode(if (idx == 1) AiSpeedMode.TURBO_FAST else AiSpeedMode.MID_FAST)
            },
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("ai_mode_selector")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (uiState.mode == AiSpeedMode.TURBO_FAST) Icons.Rounded.FlashOn else Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (isOnline) EmeraldGlow else CoralAlert,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = buildString {
                    if (!isOnline) {
                        append("Offline • Connect to internet for AI replies")
                    } else if (!uiState.hasAnyApiKey) {
                        append("Tap key icon to configure Gemini API key")
                    } else {
                        append(if (uiState.hasCustomApiKey) "Device Key" else "App Key")
                        append(" • ")
                        append(
                            if (uiState.mode == AiSpeedMode.TURBO_FAST) {
                                "Turbo-Fast • Instant short replies"
                            } else {
                                "Mid-Fast • Quick detailed replies"
                            }
                        )
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isOnline && uiState.hasAnyApiKey) palette.textSecondary else CoralAlert
            )
        }

        if (uiState.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true,
                    contentPadding = 22.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(palette.pillActiveTop, palette.pillActiveBottom)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.personalAi,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = strings.personalAi,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Switch between Mid-Fast (quick full replies) and Turbo-Fast (instant concise replies) anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        val suggestions = listOf(
                            "Explain 15% compound interest simply",
                            "Solve: 3x + 12 = 45 step by step",
                            "Write a short polite message in Bengali"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.forEachIndexed { idx, prompt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.glassFillBottom)
                                        .border(0.9.dp, palette.glassBorderTop.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                        .clickable { submit(prompt) }
                                        .padding(horizontal = 14.dp)
                                        .testTag("ai_suggestion_$idx"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = palette.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.text))
                            Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                if (uiState.generationState is AiGenerationState.Loading) {
                    item(key = "ai_loading_indicator") {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(palette.glassFillTop)
                                .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = palette.textPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (uiState.mode == AiSpeedMode.TURBO_FAST) "Turbo replying…" else "Thinking fast…",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        val errState = uiState.generationState as? AiGenerationState.Error
        if (errState != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CoralAlert.copy(alpha = 0.16f))
                    .border(1.dp, CoralAlert.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = CoralAlert,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = errState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralAlert,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismissError) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = CoralAlert,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.glassElevatedTop)
                .border(1.dp, palette.glassBorderTop.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = strings.askAnything,
                        color = palette.textMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.pillActiveTop
                ),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit(inputText) }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )

            Spacer(modifier = Modifier.width(6.dp))

            LiquidGlassButton(
                onClick = { submit(inputText) },
                style = GlassButtonStyle.OPERATOR,
                shape = CircleShape,
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
                enabled = inputText.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showApiKeyDialog) {
        AiApiKeyDialog(
            hasCustomKey = uiState.hasCustomApiKey,
            hasBuildConfigKey = uiState.hasBuildConfigKey,
            maskedKey = uiState.maskedApiKey,
            currentModelOverride = uiState.customModelOverride,
            resolvedMidFastModel = uiState.resolvedMidFastModel,
            resolvedTurboFastModel = uiState.resolvedTurboFastModel,
            isSaving = uiState.isSavingApiKey,
            errorMessage = uiState.apiKeyError,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            onSave = { key, modelOverride ->
                onSaveApiKey(key, modelOverride) {
                    showApiKeyDialog = false
                    Toast.makeText(context, "API key verified & saved on device", Toast.LENGTH_SHORT).show()
                }
            },
            onRemove = {
                onRemoveApiKey()
                showApiKeyDialog = false
                val msg = if (uiState.hasBuildConfigKey) {
                    "Device key removed — using app key"
                } else {
                    "API key removed"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                onClearApiKeyError()
                showApiKeyDialog = false
            }
        )
    }
}

@Composable
private fun ChatBubble(
    message: AiChatMessage,
    onCopy: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (message.isUser) 20.dp else 6.dp,
                        bottomEnd = if (message.isUser) 6.dp else 20.dp
                    )
                )
                .background(
                    if (message.isUser) {
                        Brush.linearGradient(listOf(palette.pillActiveTop, palette.pillActiveBottom))
                    } else {
                        Brush.linearGradient(listOf(palette.glassElevatedTop, palette.glassElevatedBottom))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (message.isUser) Color.White.copy(alpha = 0.55f) else palette.glassBorderTop.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (message.isUser) 20.dp else 6.dp,
                        bottomEnd = if (message.isUser) 6.dp else 20.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!message.isUser && message.modeLabel.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.modeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldGlow
                    )
                    if (!message.isStreaming) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.testTag("ai_copy_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy response",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isUser) Color.White else palette.textPrimary
            )
        }
    }
}
