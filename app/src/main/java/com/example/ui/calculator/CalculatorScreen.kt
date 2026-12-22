package com.example.ui.calculator

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GlassAppLogo
import com.example.ui.theme.GlassButtonStyle
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSegmentedControl
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.bouncyPress
import com.example.util.LocalAppStrings

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onOpenMenu: () -> Unit,
    onOpenHistory: () -> Unit,
    onModeChanged: (Boolean) -> Unit,
    onToggleAngleMode: () -> Unit,
    onToggleInverseMode: () -> Unit,
    onInsertAns: () -> Unit,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onParenthesis: (String) -> Unit,
    onPostfix: (String) -> Unit,
    onToggleSign: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val pagerState = rememberPagerState(
        initialPage = if (uiState.isScientific) 1 else 0,
        pageCount = { 2 }
    )
    val currentIsScientific by rememberUpdatedState(uiState.isScientific)
    val currentOnModeChanged by rememberUpdatedState(onModeChanged)
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isScientific) {
        val target = if (uiState.isScientific) 1 else 0
        if (pagerState.currentPage != target) {
            isProgrammaticScroll = true
            try {
                pagerState.animateScrollToPage(
                    page = target,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                )
            } finally {
                isProgrammaticScroll = false
            }
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, scrolling) ->
                if (!scrolling && !isProgrammaticScroll) {
                    val isSciPage = page == 1
                    if (isSciPage != currentIsScientific) {
                        currentOnModeChanged(isSciPage)
                    }
                }
            }
    }

    // Keep display and keypad heights locked across modes (~0.5 cm taller LED display)
    val displayWeight = 0.29f
    val keypadWeight = 0.71f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .widthIn(max = 560.dp)
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Home Top Bar featuring App Logo + Title + Menu & History actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val menuInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = {
                    if (uiState.isScientific) onModeChanged(false) else onOpenMenu()
                },
                interactionSource = menuInteraction,
                modifier = Modifier
                    .bouncyPress(menuInteraction)
                    .clip(CircleShape)
                    .background(palette.glassFillBottom)
                    .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), CircleShape)
            ) {
                Crossfade(
                    targetState = uiState.isScientific,
                    animationSpec = tween(durationMillis = 160),
                    label = "top_left_mode_icon"
                ) { isSci ->
                    Icon(
                        imageVector = if (!isSci) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(
                            if (!isSci) R.string.cd_open_menu else R.string.cd_back
                        ),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("home_app_logo")
            ) {
                GlassAppLogo(size = 34.dp)
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val historyInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onOpenHistory,
                interactionSource = historyInteraction,
                modifier = Modifier
                    .bouncyPress(historyInteraction)
                    .testTag("history_shortcut_button")
                    .clip(CircleShape)
                    .background(palette.glassFillBottom)
                    .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = strings.history,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        LiquidGlassSegmentedControl(
            options = listOf(strings.standard, strings.scientific),
            selectedIndex = if (uiState.isScientific) 1 else 0,
            scrollPositionProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            onSelect = { idx ->
                onModeChanged(idx == 1)
            },
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("calculator_mode_toggle")
        )

        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .weight(displayWeight),
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            contentPadding = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = uiState.isScientific,
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150))
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val angleInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .bouncyPress(angleInteraction, pressDepthDp = 3.5f)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.glassFillTop)
                                        .border(1.dp, palette.glassBorderTop.copy(alpha = 0.55f), RoundedCornerShape(50))
                                        .clickable(interactionSource = angleInteraction, indication = null) { onToggleAngleMode() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("angle_mode_pill")
                                ) {
                                    Text(
                                        text = if (uiState.isDegreeMode) "DEG" else "RAD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                }
                                val invInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .bouncyPress(invInteraction, pressDepthDp = 3.5f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (uiState.isInverseMode) palette.pillActiveTop else palette.glassFillTop)
                                        .border(1.dp, palette.glassBorderTop.copy(alpha = 0.55f), RoundedCornerShape(50))
                                        .clickable(interactionSource = invInteraction, indication = null) { onToggleInverseMode() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("inverse_mode_pill")
                                ) {
                                    Text(
                                        text = "INV",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (uiState.isInverseMode) Color.White else palette.textPrimary
                                    )
                                }
                            }
                        }
                        if (uiState.lastAnswer != null) {
                            val ansInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .bouncyPress(ansInteraction, pressDepthDp = 3.5f)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.glassFillTop)
                                    .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .clickable(interactionSource = ansInteraction, indication = null) { onInsertAns() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("ans_pill")
                            ) {
                                Text(
                                    text = "ANS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val copyInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(uiState.displayValue))
                                Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
                            },
                            interactionSource = copyInteraction,
                            modifier = Modifier
                                .bouncyPress(copyInteraction, pressDepthDp = 3.5f)
                                .testTag("copy_display_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.copiedToast,
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        val backInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = onBackspace,
                            interactionSource = backInteraction,
                            modifier = Modifier
                                .bouncyPress(backInteraction, pressDepthDp = 3.5f)
                                .testTag("backspace_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = stringResource(R.string.cd_backspace),
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = uiState.secondaryExpression.ifEmpty { " " },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val resultLen = uiState.displayValue.length
                    val dynamicFontSize = when {
                        resultLen > 14 -> 28.sp
                        resultLen > 11 -> 34.sp
                        resultLen > 8 -> 42.sp
                        else -> 52.sp
                    }
                    Text(
                        text = uiState.displayValue,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = dynamicFontSize,
                            lineHeight = dynamicFontSize * 1.1f
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calculator_display")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            pageSpacing = 16.dp,
            key = { page -> page },
            modifier = Modifier
                .fillMaxWidth()
                .weight(keypadWeight)
        ) { page ->
            if (page == 1) {
                ScientificKeypad(
                    isInverseMode = uiState.isInverseMode,
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    onDigit = onDigit,
                    onDecimal = onDecimal,
                    onOperator = onOperator,
                    onFunction = onFunction,
                    onConstant = onConstant,
                    onParenthesis = onParenthesis,
                    onPostfix = onPostfix,
                    onToggleSign = onToggleSign,
                    onClear = onClear,
                    onBackspace = onBackspace,
                    onEquals = onEquals
                )
            } else {
                StandardKeypad(
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    onDigit = onDigit,
                    onDecimal = onDecimal,
                    onOperator = onOperator,
                    onPostfix = onPostfix,
                    onToggleSign = onToggleSign,
                    onClear = onClear,
                    onBackspace = onBackspace,
                    onEquals = onEquals
                )
            }
        }
    }
}

@Composable
private fun StandardKeypad(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onPostfix: (String) -> Unit,
    onToggleSign: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit
) {
    val gap = 11.dp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("AC", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, onClick = onClear)
            CalcKeyIcon(Icons.AutoMirrored.Rounded.Backspace, GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, onClick = onBackspace, tag = "backspace")
            CalcKey("%", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onPostfix("%") }
            CalcKey("÷", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 28.sp) { onOperator("÷") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("7", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("7") }
            CalcKey("8", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("8") }
            CalcKey("9", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("9") }
            CalcKey("×", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 28.sp) { onOperator("×") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("4", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("4") }
            CalcKey("5", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("5") }
            CalcKey("6", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("6") }
            CalcKey("−", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 28.sp) { onOperator("−") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("1", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("1") }
            CalcKey("2", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("2") }
            CalcKey("3", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled) { onDigit("3") }
            CalcKey("+", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 28.sp) { onOperator("+") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("+/-", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, onClick = onToggleSign)
            CalcKey("0", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, cornerRadius = 40.dp) { onDigit("0") }
            CalcKey(".", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, onClick = onDecimal)
            CalcKey("=", GlassButtonStyle.EQUALS, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 28.sp, onClick = onEquals)
        }
    }
}

@Composable
private fun ScientificKeypad(
    isInverseMode: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onParenthesis: (String) -> Unit,
    onPostfix: (String) -> Unit,
    onToggleSign: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit
) {
    val gap = 6.dp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            if (isInverseMode) {
                CalcKey("sin⁻¹", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 13.sp, cornerRadius = 18.dp) { onFunction("sin⁻¹(") }
                CalcKey("cos⁻¹", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 13.sp, cornerRadius = 18.dp) { onFunction("cos⁻¹(") }
                CalcKey("tan⁻¹", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 13.sp, cornerRadius = 18.dp) { onFunction("tan⁻¹(") }
                CalcKey("10ˣ", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 14.sp, cornerRadius = 18.dp) { onFunction("10^") }
            } else {
                CalcKey("sin", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("sin(") }
                CalcKey("cos", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("cos(") }
                CalcKey("tan", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("tan(") }
                CalcKey("log", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("log(") }
            }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            if (isInverseMode) {
                CalcKey("eˣ", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("e^") }
                CalcKey("|x|", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("abs(") }
                CalcKey("e", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 17.sp, cornerRadius = 18.dp) { onConstant("e") }
                CalcKey("π", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onConstant("π") }
            } else {
                CalcKey("ln", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 15.sp, cornerRadius = 18.dp) { onFunction("ln(") }
                CalcKey("(", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onParenthesis("(") }
                CalcKey(")", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onParenthesis(")") }
                CalcKey("π", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onConstant("π") }
            }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            if (isInverseMode) {
                CalcKey("³√", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 17.sp, cornerRadius = 18.dp) { onFunction("³√") }
                CalcKey("x³", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 16.sp, cornerRadius = 18.dp) { onPostfix("³") }
                CalcKey("xʸ", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 16.sp, cornerRadius = 18.dp) { onOperator("^") }
                CalcKey("!", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onPostfix("!") }
            } else {
                CalcKey("√", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onFunction("√") }
                CalcKey("x²", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 16.sp, cornerRadius = 18.dp) { onPostfix("²") }
                CalcKey("xʸ", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 16.sp, cornerRadius = 18.dp) { onOperator("^") }
                CalcKey("!", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp) { onPostfix("!") }
            }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("AC", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 16.sp, cornerRadius = 18.dp, onClick = onClear)
            CalcKeyIcon(Icons.AutoMirrored.Rounded.Backspace, GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, cornerRadius = 18.dp, onClick = onBackspace, tag = "backspace")
            CalcKey("%", GlassButtonStyle.FUNCTION, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 17.sp, cornerRadius = 18.dp) { onPostfix("%") }
            CalcKey("÷", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onOperator("÷") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("7", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("7") }
            CalcKey("8", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("8") }
            CalcKey("9", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("9") }
            CalcKey("×", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onOperator("×") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("4", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("4") }
            CalcKey("5", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("5") }
            CalcKey("6", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("6") }
            CalcKey("−", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onOperator("−") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("1", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("1") }
            CalcKey("2", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("2") }
            CalcKey("3", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onDigit("3") }
            CalcKey("+", GlassButtonStyle.OPERATOR, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp) { onOperator("+") }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("+/-", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 18.sp, cornerRadius = 18.dp, onClick = onToggleSign)
            CalcKey("0", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 24.dp) { onDigit("0") }
            CalcKey(".", GlassButtonStyle.DIGIT, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp, onClick = onDecimal)
            CalcKey("=", GlassButtonStyle.EQUALS, Modifier.weight(1f), soundEnabled, hapticsEnabled, fontSize = 22.sp, cornerRadius = 18.dp, onClick = onEquals)
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    style: GlassButtonStyle,
    modifier: Modifier = Modifier,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    fontSize: TextUnit = 25.sp,
    cornerRadius: Dp = 28.dp,
    onClick: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val textColor = when (style) {
        GlassButtonStyle.OPERATOR -> if (palette.isDark) Color.White else palette.operatorBottom.copy(alpha = 1f)
        GlassButtonStyle.EQUALS -> if (palette.isDark) Color.White else palette.equalsBottom.copy(alpha = 1f)
        GlassButtonStyle.EMERALD -> if (palette.isDark) Color.White else palette.emeraldBottom.copy(alpha = 1f)
        else -> palette.textPrimary
    }

    LiquidGlassButton(
        onClick = onClick,
        style = style,
        shape = RoundedCornerShape(cornerRadius),
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        transparent = true,
        modifier = modifier
            .fillMaxSize()
            .testTag("key_${label.lowercase()}")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = fontSize,
                fontWeight = FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CalcKeyIcon(
    icon: ImageVector,
    style: GlassButtonStyle,
    modifier: Modifier = Modifier,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    cornerRadius: Dp = 28.dp,
    tag: String,
    onClick: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val iconTint = when (style) {
        GlassButtonStyle.OPERATOR -> if (palette.isDark) Color.White else palette.operatorBottom.copy(alpha = 1f)
        GlassButtonStyle.EQUALS -> if (palette.isDark) Color.White else palette.equalsBottom.copy(alpha = 1f)
        GlassButtonStyle.EMERALD -> if (palette.isDark) Color.White else palette.emeraldBottom.copy(alpha = 1f)
        else -> palette.textPrimary
    }

    LiquidGlassButton(
        onClick = onClick,
        style = style,
        shape = RoundedCornerShape(cornerRadius),
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        transparent = true,
        modifier = modifier
            .fillMaxSize()
            .testTag("key_$tag")
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tag,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}
