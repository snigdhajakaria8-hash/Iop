package com.example.ui.theme

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ai.AiApiKeyDialog
import com.example.util.LocalAppStrings

private val STARTER_THEME_IDEAS = listOf(
    "Cyberpunk neon rain",
    "Sunset ocean glass",
    "Emerald forest night",
    "Rose gold crystal",
    "Arctic ice minimal",
    "Volcanic obsidian glow"
)

@Composable
fun ThemeGeneratorScreen(
    uiState: ThemeGeneratorUiState,
    savedThemes: List<CustomGlassTheme>,
    activeCustomThemeId: String?,
    isOnline: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onPromptChanged: (String) -> Unit,
    onGenerateTheme: (String?) -> Unit,
    onApplyTheme: (CustomGlassTheme) -> Unit,
    onDiscardPreview: () -> Unit,
    onSelectSavedTheme: (String) -> Unit,
    onDeleteSavedTheme: (String) -> Unit,
    onResetToDefault: () -> Unit,
    onRefreshApiKey: () -> Unit,
    onDismissError: () -> Unit,
    onSaveApiKey: (apiKey: String, modelOverride: String, onSaved: () -> Unit) -> Unit,
    onRemoveApiKey: () -> Unit,
    onClearApiKeyError: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var showApiKeyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshApiKey()
    }

    LaunchedEffect(uiState.appliedToastNonce) {
        if (uiState.appliedToastNonce > 0) {
            Toast.makeText(context, "Theme applied to calculator", Toast.LENGTH_SHORT).show()
        }
    }

    val activeCustomTheme = remember(savedThemes, activeCustomThemeId) {
        savedThemes.firstOrNull { it.id == activeCustomThemeId }
    }
    val previewTarget = uiState.previewTheme ?: activeCustomTheme
    val previewPalette = remember(previewTarget, palette) {
        previewTarget?.toLiquidGlassPalette() ?: palette
    }
    val previewTitle = when {
        uiState.previewTheme != null -> uiState.previewTheme.name
        activeCustomTheme != null -> activeCustomTheme.name
        palette.isDark -> "Default Dark Glass"
        else -> "Default Light Glass"
    }
    val previewBadge = when {
        uiState.previewTheme != null -> "Preview"
        activeCustomTheme != null -> "Active"
        else -> "Default"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassTopBar(
            title = strings.aiThemeGenerator,
            onLeadingClick = onBack,
            trailingContent = {
                IconButton(
                    onClick = {
                        onClearApiKeyError()
                        showApiKeyDialog = true
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.glassFillBottom)
                        .border(
                            1.dp,
                            if (uiState.hasAnyApiKey) EmeraldGlow.copy(alpha = 0.55f)
                            else palette.glassBorderTop.copy(alpha = 0.45f),
                            CircleShape
                        )
                        .testTag("theme_api_key_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = "Configure Gemini API Key",
                        tint = if (uiState.hasAnyApiKey) EmeraldGlow else palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Shared API key / offline status bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.glassFillBottom)
                    .border(1.dp, palette.glassBorderTop.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .clickable {
                        onClearApiKeyError()
                        showApiKeyDialog = true
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (!isOnline) Icons.Rounded.WifiOff else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = when {
                        !isOnline -> CoralAlert
                        uiState.hasAnyApiKey -> EmeraldGlow
                        else -> palette.textSecondary
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        !isOnline -> "Offline — connect to generate AI themes"
                        uiState.hasCustomApiKey -> "Device API key ready • Shared with Personal AI"
                        uiState.hasBuildConfigKey -> "App API key ready • Shared with Personal AI"
                        else -> "Tap here to add your Gemini API key"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.hasAnyApiKey && uiState.maskedApiKey.isNotBlank()) {
                    Text(
                        text = uiState.maskedApiKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            // Prompt Studio Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevated = true,
                contentPadding = 16.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.orbCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Create Your Theme Idea",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }

                    OutlinedTextField(
                        value = uiState.promptInput,
                        onValueChange = onPromptChanged,
                        placeholder = {
                            Text(
                                text = "e.g. Purple galaxy with neon cyan buttons",
                                color = palette.textMuted
                            )
                        },
                        trailingIcon = {
                            if (uiState.promptInput.isNotEmpty() && !uiState.isGenerating) {
                                IconButton(
                                    onClick = { onPromptChanged("") },
                                    modifier = Modifier.testTag("theme_prompt_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear idea",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = false,
                        maxLines = 3,
                        enabled = !uiState.isGenerating,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                focusManager.clearFocus()
                                onGenerateTheme(null)
                            }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.pillActiveTop,
                            unfocusedBorderColor = palette.glassBorderTop.copy(alpha = 0.4f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            cursorColor = palette.pillActiveTop,
                            focusedContainerColor = palette.glassFillBottom,
                            unfocusedContainerColor = palette.glassFillBottom
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_prompt_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        STARTER_THEME_IDEAS.forEach { idea ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.glassFillBottom)
                                    .border(
                                        1.dp,
                                        palette.glassBorderTop.copy(alpha = 0.35f),
                                        RoundedCornerShape(50)
                                    )
                                    .clickable(enabled = !uiState.isGenerating) {
                                        onPromptChanged(idea)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = idea,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !uiState.errorMessage.isNullOrBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CoralAlert.copy(alpha = 0.16f))
                                .border(1.dp, CoralAlert.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = uiState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_error_text")
                            )
                            IconButton(
                                onClick = onDismissError,
                                modifier = Modifier.testTag("theme_error_dismiss_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss error",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    LiquidGlassButton(
                        onClick = {
                            focusManager.clearFocus()
                            onGenerateTheme(null)
                        },
                        style = GlassButtonStyle.EQUALS,
                        shape = RoundedCornerShape(50),
                        soundEnabled = soundEnabled,
                        hapticsEnabled = hapticsEnabled,
                        enabled = !uiState.isGenerating && isOnline && uiState.promptInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("theme_generate_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.isGenerating) {
                                CircularProgressIndicator(
                                    color = contrastTextColor(palette.equalsTop),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Designing Theme…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = contrastTextColor(palette.equalsTop)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = contrastTextColor(palette.equalsTop),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Generate Theme with AI",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = contrastTextColor(palette.equalsTop)
                                )
                            }
                        }
                    }
                }
            }

            // Live Mini Calculator Preview
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = 14.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (previewPalette.isDark) "Dark Liquid Glass" else "Light Liquid Glass",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(previewPalette.pillActiveTop, previewPalette.pillActiveBottom)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = previewBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = contrastTextColor(previewPalette.pillActiveTop)
                            )
                        }
                    }

                    MiniCalculatorPreview(previewPalette = previewPalette)

                    // Palette Swatch Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SwatchDot("Base", previewPalette.bgMid, palette.textMuted)
                        SwatchDot("Glow", previewPalette.orbCyan, palette.textMuted)
                        SwatchDot("Aurora", previewPalette.orbViolet, palette.textMuted)
                        SwatchDot("Ops", previewPalette.operatorTop, palette.textMuted)
                        SwatchDot("Equals", previewPalette.equalsTop, palette.textMuted)
                    }

                    if (uiState.previewTheme != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassButton(
                                onClick = { onApplyTheme(uiState.previewTheme) },
                                style = GlassButtonStyle.OPERATOR,
                                shape = RoundedCornerShape(50),
                                soundEnabled = soundEnabled,
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("theme_apply_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = contrastTextColor(palette.operatorTop),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Apply Theme",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = contrastTextColor(palette.operatorTop)
                                    )
                                }
                            }

                            TextButton(
                                onClick = onDiscardPreview,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_discard_button")
                            ) {
                                Text(text = "Discard", color = palette.textSecondary)
                            }
                        }
                    }
                }
            }

            // Saved AI Themes Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Saved AI Themes (${savedThemes.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }

                if (activeCustomThemeId != null) {
                    TextButton(
                        onClick = onResetToDefault,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_reset_default_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Reset Default", color = palette.textSecondary)
                    }
                }
            }

            if (savedThemes.isEmpty()) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "Your generated themes will appear here so you can switch styles anytime with one tap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                savedThemes.forEach { theme ->
                    val isActive = theme.id == activeCustomThemeId
                    SavedThemeRow(
                        theme = theme,
                        isActive = isActive,
                        onSelect = { onSelectSavedTheme(theme.id) },
                        onDelete = { onDeleteSavedTheme(theme.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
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
            onSave = { rawKey, modelOverride ->
                onSaveApiKey(rawKey, modelOverride) {
                    showApiKeyDialog = false
                }
            },
            onRemove = {
                onRemoveApiKey()
                showApiKeyDialog = false
            },
            onDismiss = { showApiKeyDialog = false }
        )
    }
}

@Composable
private fun MiniCalculatorPreview(previewPalette: LiquidGlassPalette) {
    val opText = contrastTextColor(previewPalette.operatorTop)
    val eqText = contrastTextColor(previewPalette.equalsTop)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(previewPalette.bgTop, previewPalette.bgMid, previewPalette.bgBottom)
                )
            )
            .border(1.2.dp, previewPalette.glassBorderTop.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(previewPalette.orbCyan.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.18f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.2f, size.height * 0.18f),
                radius = size.width * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(previewPalette.orbViolet.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.8f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.8f),
                radius = size.width * 0.55f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mini display panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(previewPalette.glassFillTop)
                    .border(0.8.dp, previewPalette.glassBorderTop.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "128 + 256",
                    fontSize = 11.sp,
                    color = previewPalette.textMuted
                )
                Text(
                    text = "384",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = previewPalette.textPrimary
                )
            }

            // Mini 3-row keypad preview
            val rows = listOf(
                listOf("7" to 0, "8" to 0, "9" to 0, "÷" to 1),
                listOf("4" to 0, "5" to 0, "6" to 0, "×" to 1),
                listOf("1" to 0, "2" to 0, "3" to 0, "=" to 2)
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { (label, kind) ->
                        val bgBrush = when (kind) {
                            1 -> Brush.verticalGradient(
                                listOf(
                                    previewPalette.operatorTop.copy(alpha = 0.16f),
                                    previewPalette.operatorBottom.copy(alpha = 0.06f)
                                )
                            )
                            2 -> Brush.verticalGradient(
                                listOf(
                                    previewPalette.equalsTop.copy(alpha = 0.20f),
                                    previewPalette.equalsBottom.copy(alpha = 0.08f)
                                )
                            )
                            else -> Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (previewPalette.isDark) 0.05f else 0.08f)
                                )
                            )
                        }
                        val fg = when (kind) {
                            1 -> if (previewPalette.isDark) Color.White else previewPalette.operatorBottom.copy(alpha = 1f)
                            2 -> if (previewPalette.isDark) Color.White else previewPalette.equalsBottom.copy(alpha = 1f)
                            else -> previewPalette.textPrimary
                        }
                        val keyBorder = when (kind) {
                            1 -> previewPalette.operatorTop.copy(alpha = 0.78f)
                            2 -> previewPalette.equalsTop.copy(alpha = 0.85f)
                            else -> previewPalette.glassBorderTop.copy(alpha = 0.55f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgBrush)
                                .border(0.8.dp, keyBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (kind > 0) FontWeight.Bold else FontWeight.Medium,
                                color = fg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwatchDot(label: String, color: Color, labelColor: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 1f))
                .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
    }
}

@Composable
private fun SavedThemeRow(
    theme: CustomGlassTheme,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val preview = remember(theme) { theme.toLiquidGlassPalette() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (isActive) palette.glassElevatedTop else palette.glassFillBottom)
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) palette.pillActiveTop else palette.glassBorderTop.copy(alpha = 0.3f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onSelect)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            .testTag("saved_theme_item_${theme.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mini swatch trio
        Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
            listOf(preview.bgMid, preview.operatorTop.copy(alpha = 1f), preview.equalsTop.copy(alpha = 1f))
                .forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                    )
                }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.pillActiveTop)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = contrastTextColor(palette.pillActiveTop)
                        )
                    }
                }
            }
            if (theme.prompt.isNotBlank()) {
                Text(
                    text = theme.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_theme_button_${theme.id}")
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete ${theme.name}",
                tint = CoralAlert,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
