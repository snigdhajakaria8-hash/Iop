package com.example.ui.converter

import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.GlassButtonStyle
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassScrollableSliderBar
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.LocalAppStrings

@Composable
fun UnitConverterScreen(
    uiState: UnitConverterUiState,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onSelectCategory: (UnitCategory) -> Unit,
    onInputChanged: (String) -> Unit,
    onSelectFromUnit: (MeasureUnit) -> Unit,
    onSelectToUnit: (MeasureUnit) -> Unit,
    onSwapUnits: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val categoryUnits = remember(uiState.category) { UnitCatalog.unitsFor(uiState.category) }

    val categories = remember { UnitCategory.entries }
    val categoryIndex = categories.indexOf(uiState.category).coerceAtLeast(0)
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = categoryIndex,
        pageCount = { categories.size }
    )

    LaunchedEffect(uiState.category) {
        val target = categories.indexOf(uiState.category).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
            )
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val cat = categories[page]
                if (cat != uiState.category) {
                    onSelectCategory(cat)
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassTopBar(
            title = strings.unitConverter,
            onLeadingClick = onBack
        )

        LiquidGlassScrollableSliderBar(
            options = remember { categories.map { it.label } },
            selectedIndex = pagerState.currentPage,
            onSelect = { idx ->
                onSelectCategory(categories[idx])
                scope.launch {
                    pagerState.animateScrollToPage(
                        page = idx,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
                    )
                }
            },
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("unit_category_slider")
        )

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevated = true,
                        contentPadding = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (uiState.inputValue.isEmpty()) {
                                    Text(
                                        text = "0",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                                        color = palette.textMuted
                                    )
                                }
                                BasicTextField(
                                    value = uiState.inputValue,
                                    onValueChange = onInputChanged,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    cursorBrush = SolidColor(palette.textPrimary),
                                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                                        color = palette.textPrimary,
                                        fontSize = 28.sp
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unit_input_field")
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            UnitDropdownPill(
                                selected = uiState.fromUnit,
                                options = categoryUnits,
                                onSelect = onSelectFromUnit
                            )
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevated = true,
                        contentPadding = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.convertedFormatted,
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("unit_output_value")
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            UnitDropdownPill(
                                selected = uiState.toUnit,
                                options = categoryUnits,
                                onSelect = onSelectToUnit
                            )
                        }
                    }
                }

                LiquidGlassButton(
                    onClick = onSwapUnits,
                    style = GlassButtonStyle.OPERATOR,
                    shape = CircleShape,
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .zIndex(2f)
                        .size(48.dp)
                        .testTag("unit_swap_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = stringResource(R.string.cd_swap),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = strings.popularUnits,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.popularConversions.forEach { entry ->
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectToUnit(entry.unit) },
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.glassFillTop),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "${entry.unit.name} (${entry.unit.symbol})",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = entry.formattedValue,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun UnitDropdownPill(
    selected: MeasureUnit,
    options: List<MeasureUnit>,
    onSelect: (MeasureUnit) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(palette.glassFillBottom)
                .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selected.name} (${selected.symbol})",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Select unit",
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { unit ->
                DropdownMenuItem(
                    text = { Text("${unit.name} (${unit.symbol})") },
                    onClick = {
                        onSelect(unit)
                        expanded = false
                    }
                )
            }
        }
    }
}
