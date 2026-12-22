package com.example.ui.tools

import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ExpressionEvaluator
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassButtonStyle
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSegmentedControl
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.TealGlass
import com.example.util.LocalAppStrings
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.pow

private enum class PercentMode(val label: String) {
    OF("X% of Y"),
    RATIO("X is ?% of Y"),
    CHANGE("% Change")
}

@Composable
fun PercentageBmiScreen(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (page != selectedTab) {
                    selectedTab = page
                }
            }
    }

    // Percentage Calculator State (starts empty — zero dummy values)
    var percentMode by remember { mutableStateOf(PercentMode.OF) }
    var firstPctInput by remember { mutableStateOf("") }
    var secondPctInput by remember { mutableStateOf("") }

    val firstVal = firstPctInput.toDoubleOrNull()
    val secondVal = secondPctInput.toDoubleOrNull()
    val computedPercentPair: Pair<String, String>? = remember(percentMode, firstVal, secondVal) {
        if (firstVal == null || secondVal == null) {
            null
        } else {
            when (percentMode) {
                PercentMode.OF -> {
                    val res = (firstVal / 100.0) * secondVal
                    "${ExpressionEvaluator.formatNumber(firstVal)}% of ${ExpressionEvaluator.formatNumber(secondVal)} =" to
                        ExpressionEvaluator.formatNumber(res)
                }
                PercentMode.RATIO -> {
                    if (secondVal == 0.0) {
                        "Cannot divide by 0" to "—"
                    } else {
                        val res = (firstVal / secondVal) * 100.0
                        "${ExpressionEvaluator.formatNumber(firstVal)} of ${ExpressionEvaluator.formatNumber(secondVal)} =" to
                            "${ExpressionEvaluator.formatNumber(res)}%"
                    }
                }
                PercentMode.CHANGE -> {
                    if (firstVal == 0.0) {
                        "Base cannot be 0" to "—"
                    } else {
                        val res = ((secondVal - firstVal) / firstVal) * 100.0
                        val prefix = if (res >= 0) "+" else ""
                        "${ExpressionEvaluator.formatNumber(firstVal)} → ${ExpressionEvaluator.formatNumber(secondVal)} =" to
                            "$prefix${ExpressionEvaluator.formatNumber(res)}%"
                    }
                }
            }
        }
    }

    // BMI Calculator State (starts empty — supports Metric and Imperial)
    var isMetric by remember { mutableStateOf(true) }
    var weightInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var heightInchesInput by remember { mutableStateOf("") }

    val bmiResult: Pair<Double, Pair<Double, Double>>? = remember(isMetric, weightInput, heightInput, heightInchesInput) {
        val w = weightInput.toDoubleOrNull()
        val h1 = heightInput.toDoubleOrNull()
        if (w == null || h1 == null || w <= 0.0 || h1 <= 0.0) {
            null
        } else {
            val weightKg = if (isMetric) w else w * 0.45359237
            val heightM = if (isMetric) {
                h1 / 100.0
            } else {
                val inchesExtra = heightInchesInput.toDoubleOrNull() ?: 0.0
                ((h1 * 12.0) + inchesExtra) * 0.0254
            }
            if (heightM <= 0.0) null
            else {
                val bmi = weightKg / heightM.pow(2)
                val minHealthy = 18.5 * heightM.pow(2)
                val maxHealthy = 24.9 * heightM.pow(2)
                val displayMin = if (isMetric) minHealthy else minHealthy / 0.45359237
                val displayMax = if (isMetric) maxHealthy else maxHealthy / 0.45359237
                bmi to (displayMin to displayMax)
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
            title = strings.percentageBmi,
            onLeadingClick = onBack
        )

        LiquidGlassSegmentedControl(
            options = listOf(strings.percentage, strings.bmi),
            selectedIndex = selectedTab,
            scrollPositionProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            onSelect = { idx ->
                selectedTab = idx
                scope.launch {
                    pagerState.animateScrollToPage(
                        page = idx,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f)
                    )
                }
            },
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("percentage_bmi_slider")
        )

        Spacer(modifier = Modifier.height(6.dp))

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            pageSpacing = 16.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            if (page == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Percentage Glass Card
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevated = true,
                        contentPadding = 16.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            LiquidGlassSegmentedControl(
                                options = remember { PercentMode.entries.map { it.label } },
                                selectedIndex = PercentMode.entries.indexOf(percentMode),
                                onSelect = { idx -> percentMode = PercentMode.entries[idx] },
                                soundEnabled = soundEnabled,
                                hapticsEnabled = hapticsEnabled,
                                height = 34.dp,
                                modifier = Modifier.fillMaxWidth()
                            )

                    Spacer(modifier = Modifier.height(12.dp))

                    val (firstLabel, secondLabel) = when (percentMode) {
                        PercentMode.OF -> "Percent (%)" to "Value"
                        PercentMode.RATIO -> "Part (X)" to "Total (Y)"
                        PercentMode.CHANGE -> "From (X)" to "To (Y)"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = firstLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            GlassNumberBox(
                                value = firstPctInput,
                                placeholder = "0",
                                onValueChange = {
                                    val clean = it.filter { c -> c.isDigit() || c == '.' || c == '-' }
                                    if (clean.count { c -> c == '.' } <= 1) firstPctInput = clean
                                },
                                suffix = if (percentMode == PercentMode.OF) "%" else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("percentage_rate_input")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = secondLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            GlassNumberBox(
                                value = secondPctInput,
                                placeholder = "0",
                                onValueChange = {
                                    val clean = it.filter { c -> c.isDigit() || c == '.' || c == '-' }
                                    if (clean.count { c -> c == '.' } <= 1) secondPctInput = clean
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("percentage_base_input")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        accentGradient = EmeraldGlow.copy(alpha = 0.72f) to TealGlass.copy(alpha = 0.82f),
                        borderColorOverride = Color.White.copy(alpha = 0.65f),
                        contentPadding = 16.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = computedPercentPair?.first ?: "Enter both values above",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (computedPercentPair != null) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = computedPercentPair?.second ?: "—",
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                                    color = Color.White,
                                    modifier = Modifier.testTag("percentage_result_text")
                                )
                            }
                        }
                    }
                    }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // BMI Calculator Glass Card
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevated = true,
                        contentPadding = 16.dp
                    ) {
                        val score = bmiResult?.first
                        val (categoryLabel, categoryColor) = when {
                            score == null -> "Enter data" to palette.textMuted
                            score < 18.5 -> "Underweight" to Color(0xFF38BDF8)
                            score < 25.0 -> "Normal" to EmeraldGlow
                            score < 30.0 -> "Overweight" to AmberNotice
                            else -> "Obese" to CoralAlert
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BMI Calculator",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                LiquidGlassSegmentedControl(
                                    options = listOf("Metric", "Imperial"),
                                    selectedIndex = if (isMetric) 0 else 1,
                                    onSelect = { idx ->
                                        isMetric = idx == 0
                                        weightInput = ""
                                        heightInput = ""
                                        heightInchesInput = ""
                                    },
                                    soundEnabled = soundEnabled,
                                    hapticsEnabled = hapticsEnabled,
                                    height = 32.dp,
                                    modifier = Modifier.width(156.dp)
                                )
                            }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (isMetric) "${strings.weight} (kg)" else "${strings.weight} (lbs)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                GlassNumberBox(
                                    value = weightInput,
                                    placeholder = if (isMetric) "kg" else "lbs",
                                    onValueChange = {
                                        val clean = it.filter { c -> c.isDigit() || c == '.' }
                                        if (clean.count { c -> c == '.' } <= 1) weightInput = clean
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bmi_weight_input")
                                )
                            }

                            if (isMetric) {
                                Column {
                                    Text(
                                        text = "${strings.height} (cm)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    GlassNumberBox(
                                        value = heightInput,
                                        placeholder = "cm",
                                        onValueChange = {
                                            val clean = it.filter { c -> c.isDigit() || c == '.' }
                                            if (clean.count { c -> c == '.' } <= 1) heightInput = clean
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("bmi_height_input")
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Feet",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        GlassNumberBox(
                                            value = heightInput,
                                            placeholder = "ft",
                                            onValueChange = {
                                                heightInput = it.filter { c -> c.isDigit() }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Inches",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        GlassNumberBox(
                                            value = heightInchesInput,
                                            placeholder = "in",
                                            onValueChange = {
                                                val clean = it.filter { c -> c.isDigit() || c == '.' }
                                                if (clean.count { c -> c == '.' } <= 1) heightInchesInput = clean
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        LiquidGlassCard(
                            modifier = Modifier.width(128.dp),
                            shape = RoundedCornerShape(22.dp),
                            accentGradient = categoryColor.copy(alpha = 0.35f) to TealGlass.copy(alpha = 0.55f),
                            borderColorOverride = categoryColor.copy(alpha = 0.85f),
                            contentPadding = 14.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.2f))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = strings.bmi,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = score?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                                    color = Color.White,
                                    modifier = Modifier.testTag("bmi_score_text")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = categoryLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (score != null && score in 18.5..24.9) Color(0xFF4ADE80) else Color.White
                                )
                            }
                        }
                    }

                    // BMI Spectrum Bar & Healthy Weight Range
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF38BDF8),
                                        EmeraldGlow,
                                        AmberNotice,
                                        CoralAlert
                                    )
                                )
                            )
                    ) {
                        if (score != null) {
                            val fraction = ((score.toFloat() - 12f) / 28f).coerceIn(0.02f, 0.98f)
                            Row(modifier = Modifier.fillMaxSize()) {
                                Spacer(modifier = Modifier.weight(fraction))
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.weight((1f - fraction).coerceAtLeast(0.01f)))
                            }
                        }
                    }

                    bmiResult?.second?.let { (minW, maxW) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        val unitLabel = if (isMetric) "kg" else "lbs"
                        Text(
                            text = String.format(Locale.US, "Healthy range: %.1f – %.1f %s", minW, maxW, unitLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun GlassNumberBox(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.glassFillBottom)
            .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textMuted
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(palette.textPrimary),
                textStyle = MaterialTheme.typography.titleLarge.copy(color = palette.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (suffix != null) {
            Text(
                text = suffix,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textSecondary
            )
        }
    }
}
