package com.example.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassButtonStyle
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlassPalette

@Composable
fun AiApiKeyDialog(
    hasCustomKey: Boolean,
    hasBuildConfigKey: Boolean,
    maskedKey: String,
    currentModelOverride: String,
    resolvedMidFastModel: String?,
    resolvedTurboFastModel: String?,
    isSaving: Boolean,
    errorMessage: String?,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onSave: (apiKey: String, modelOverride: String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    var apiKeyInput by remember { mutableStateOf("") }
    var modelOverrideInput by remember(currentModelOverride) { mutableStateOf(currentModelOverride) }
    var showKey by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_api_key_dialog"),
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            contentPadding = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = if (hasCustomKey) EmeraldGlow else palette.pillActiveTop,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Personal AI API Key",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }

                // Active status banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (hasCustomKey) EmeraldGlow.copy(alpha = 0.14f) else palette.glassFillBottom
                        )
                        .border(
                            1.dp,
                            if (hasCustomKey) EmeraldGlow.copy(alpha = 0.45f) else palette.glassBorderTop.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasAny = hasCustomKey || hasBuildConfigKey
                    Icon(
                        imageVector = if (hasAny) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (hasAny) EmeraldGlow else palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                hasCustomKey -> "Device API Key Active"
                                hasBuildConfigKey -> "Bundled API Key Active"
                                else -> "No API Key Configured"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (hasAny) {
                                buildString {
                                    append(maskedKey)
                                    if (!resolvedMidFastModel.isNullOrBlank()) {
                                        append(" • $resolvedMidFastModel")
                                    }
                                    if (!resolvedTurboFastModel.isNullOrBlank() && resolvedTurboFastModel != resolvedMidFastModel) {
                                        append(" / $resolvedTurboFastModel")
                                    }
                                }
                            } else {
                                "Add GEMINI_API_KEY in AI Studio Secrets or paste your Gemini API key below."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text(if (hasCustomKey) "Paste new key to replace" else "AIza...") },
                    singleLine = true,
                    enabled = !isSaving,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.testTag("ai_api_key_visibility_toggle")
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKey) "Hide API key" else "Show API key",
                                tint = palette.textSecondary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.pillActiveTop,
                        unfocusedBorderColor = palette.glassBorderTop.copy(alpha = 0.45f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.textPrimary,
                        unfocusedLabelColor = palette.textSecondary,
                        cursorColor = palette.pillActiveTop
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_api_key_input")
                )

                OutlinedTextField(
                    value = modelOverrideInput,
                    onValueChange = { modelOverrideInput = it },
                    label = { Text("Model ID (optional)") },
                    placeholder = { Text("Auto-select best Mid-Fast / Turbo-Fast") },
                    singleLine = true,
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.pillActiveTop,
                        unfocusedBorderColor = palette.glassBorderTop.copy(alpha = 0.45f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.textPrimary,
                        unfocusedLabelColor = palette.textSecondary,
                        cursorColor = palette.pillActiveTop
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_model_override_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert,
                        modifier = Modifier.testTag("ai_api_key_error")
                    )
                }

                Text(
                    text = "Stored encrypted on this device only. Never synced to the cloud.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )

                Spacer(modifier = Modifier.height(2.dp))

                LiquidGlassButton(
                    onClick = { onSave(apiKeyInput, modelOverrideInput) },
                    style = GlassButtonStyle.OPERATOR,
                    shape = RoundedCornerShape(50),
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    enabled = apiKeyInput.isNotBlank() && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_api_key_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verifying…",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = "Verify & Save Key",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (hasCustomKey) Arrangement.SpaceBetween else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasCustomKey) {
                        TextButton(
                            onClick = onRemove,
                            enabled = !isSaving,
                            modifier = Modifier.testTag("ai_api_key_remove_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = CoralAlert,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Remove Key", color = CoralAlert)
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("ai_api_key_cancel_button")
                    ) {
                        Text(text = "Close", color = palette.textSecondary)
                    }
                }
            }
        }
    }
}
