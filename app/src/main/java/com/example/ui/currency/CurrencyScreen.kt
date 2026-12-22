package com.example.ui.currency

import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.repository.CurrencyInfo
import com.example.data.repository.RatePoint
import com.example.data.repository.WorldCurrencies
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassButtonStyle
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSegmentedControl
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.LocalAppStrings
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyScreen(
    uiState: CurrencyUiState,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onAmountChanged: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onPickerSearchChanged: (String) -> Unit,
    onSelectTrendDays: (Int) -> Unit,
    onSelectBaseCurrency: (String) -> Unit,
    onSelectTargetCurrency: (String) -> Unit,
    onSwapCurrencies: () -> Unit,
    onRefresh: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    var pickingForBase by remember { mutableStateOf<Boolean?>(null) }
    var pickerMode by remember { mutableIntStateOf(0) } // 0 = Currencies, 1 = Countries
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = uiState.selectedTab.coerceIn(0, 2),
        pageCount = { 3 }
    )

    LaunchedEffect(uiState.selectedTab) {
        val target = uiState.selectedTab.coerceIn(0, 2)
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
                if (page != uiState.selectedTab) {
                    onSelectTab(page)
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
            title = strings.currencyChecker,
            onLeadingClick = onBack,
            trailingContent = {
                IconButton(
                    onClick = { onSelectTab(if (uiState.selectedTab == 0) 1 else 0) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.glassFillBottom)
                        .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = stringResource(R.string.cd_rates_chart),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        LiquidGlassSegmentedControl(
            options = listOf(strings.converterTab, strings.ratesTab, "Countries"),
            selectedIndex = uiState.selectedTab,
            scrollPositionProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            onSelect = { idx ->
                onSelectTab(idx)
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
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (uiState.isLoading && uiState.rates.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Fetching live world exchange rates...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        } else if (uiState.errorMessage != null && uiState.rates.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), contentPadding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Offline — No Cached Rates",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Connect to the internet to fetch live exchange rates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LiquidGlassButton(
                            onClick = onRefresh,
                            style = GlassButtonStyle.OPERATOR,
                            shape = RoundedCornerShape(50),
                            soundEnabled = soundEnabled,
                            hapticsEnabled = hapticsEnabled,
                            modifier = Modifier.height(48.dp).width(160.dp)
                        ) {
                            Text(strings.retry, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> ConverterContent(
                        uiState = uiState,
                        soundEnabled = soundEnabled,
                        hapticsEnabled = hapticsEnabled,
                        onAmountChanged = onAmountChanged,
                        onSelectTrendDays = onSelectTrendDays,
                        onPickBase = { pickingForBase = true },
                        onPickTarget = { pickingForBase = false },
                        onSwap = onSwapCurrencies,
                        onRefresh = onRefresh
                    )
                    1 -> RatesListContent(
                        uiState = uiState,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onSelectRate = { code ->
                            onSelectTargetCurrency(code)
                            onSelectTab(0)
                        }
                    )
                    else -> CountriesDirectoryContent(
                        uiState = uiState,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onSelectCountryCurrency = { currencyCode ->
                            if (uiState.rates.containsKey(currencyCode) || currencyCode == uiState.baseCode) {
                                onSelectTargetCurrency(currencyCode)
                                onSelectTab(0)
                            }
                        }
                    )
                }
            }
        }
    }

    if (pickingForBase != null) {
        val isBase = pickingForBase == true
        val filteredCurrencies = remember(uiState.currencies, uiState.pickerSearchQuery) {
            val q = uiState.pickerSearchQuery.trim().lowercase(Locale.US)
            if (q.isEmpty()) uiState.currencies
            else uiState.currencies.filter {
                it.code.lowercase(Locale.US).contains(q) ||
                    it.name.lowercase(Locale.US).contains(q) ||
                    it.countriesSearchText.lowercase(Locale.US).contains(q)
            }
        }
        val filteredCountries = remember(uiState.pickerSearchQuery, uiState.rates) {
            val q = uiState.pickerSearchQuery.trim().lowercase(Locale.US)
            WorldCurrencies.allCountries.filter { c ->
                (uiState.rates.containsKey(c.currencyCode) || c.currencyCode == uiState.baseCode) &&
                    (q.isEmpty() ||
                        c.countryName.lowercase(Locale.US).contains(q) ||
                        c.currencyCode.lowercase(Locale.US).contains(q) ||
                        c.currencyName.lowercase(Locale.US).contains(q))
            }
        }

        ModalBottomSheet(
            onDismissRequest = {
                pickingForBase = null
                onPickerSearchChanged("")
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.bgMid
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (isBase) "Select Source Currency / Country" else "Select Target Currency / Country",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                LiquidGlassSegmentedControl(
                    options = listOf("Currencies (${uiState.currencies.size})", "All Countries (${WorldCurrencies.allCountries.size})"),
                    selectedIndex = pickerMode,
                    onSelect = { pickerMode = it },
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = 12.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.pickerSearchQuery.isEmpty()) {
                                Text(
                                    text = "Search country or currency (e.g. Brazil, EUR, AED)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textMuted
                                )
                            }
                            BasicTextField(
                                value = uiState.pickerSearchQuery,
                                onValueChange = onPickerSearchChanged,
                                singleLine = true,
                                cursorBrush = SolidColor(palette.textPrimary),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (pickerMode == 0) {
                        items(filteredCurrencies, key = { it.code }) { currency ->
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        if (isBase) onSelectBaseCurrency(currency.code)
                                        else onSelectTargetCurrency(currency.code)
                                        pickingForBase = null
                                    },
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(currency.flagEmoji, fontSize = 26.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currency.code,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = currency.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val rate = uiState.rates[currency.code]
                                    if (rate != null) {
                                        Text(
                                            text = String.format(Locale.US, "%.4f", rate),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredCountries, key = { it.countryCode }) { country ->
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        if (isBase) onSelectBaseCurrency(country.currencyCode)
                                        else onSelectTargetCurrency(country.currencyCode)
                                        pickingForBase = null
                                    },
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(country.flagEmoji, fontSize = 26.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = country.countryName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${country.currencyCode} • ${country.currencyName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val rate = uiState.rates[country.currencyCode]
                                    if (rate != null) {
                                        Text(
                                            text = String.format(Locale.US, "%.4f", rate),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConverterContent(
    uiState: CurrencyUiState,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onAmountChanged: (String) -> Unit,
    onSelectTrendDays: (Int) -> Unit,
    onPickBase: () -> Unit,
    onPickTarget: () -> Unit,
    onSwap: () -> Unit,
    onRefresh: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val baseInfo = uiState.currencies.firstOrNull { it.code == uiState.baseCode }
        ?: CurrencyInfo(uiState.baseCode, WorldCurrencies.currencyName(uiState.baseCode), WorldCurrencies.flagForCurrency(uiState.baseCode))
    val targetInfo = uiState.currencies.firstOrNull { it.code == uiState.targetCode }
        ?: CurrencyInfo(uiState.targetCode, WorldCurrencies.currencyName(uiState.targetCode), WorldCurrencies.flagForCurrency(uiState.targetCode))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    contentPadding = 16.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        CurrencySelectorRow(info = baseInfo, onClick = onPickBase)
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.glassFillBottom)
                                .border(1.dp, palette.glassBorderTop.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.amountInput.isEmpty()) {
                                Text(
                                    text = "1 (enter amount)",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                                    color = palette.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            BasicTextField(
                                value = uiState.amountInput,
                                onValueChange = onAmountChanged,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(palette.textPrimary),
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                    fontSize = 28.sp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("currency_amount_input")
                            )
                        }
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    contentPadding = 16.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        CurrencySelectorRow(info = targetInfo, onClick = onPickTarget)
                        Spacer(modifier = Modifier.height(14.dp))
                        val convertedStr = uiState.convertedAmount?.let {
                            String.format(Locale.US, "%,.4f", it).trimEnd('0').trimEnd('.')
                        } ?: "0.00"
                        Text(
                            text = convertedStr,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 30.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.textPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("currency_converted_output")
                        )
                    }
                }
            }

            LiquidGlassButton(
                onClick = onSwap,
                style = GlassButtonStyle.OPERATOR,
                shape = CircleShape,
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .zIndex(2f)
                    .offset(y = 2.dp)
                    .size(48.dp)
                    .testTag("currency_swap_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.cd_swap),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val rateText = uiState.currentRate?.let {
                String.format(Locale.US, "1 %s = %.4f %s", uiState.baseCode, it, uiState.targetCode)
            } ?: ""
            Text(
                text = rateText,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )

            uiState.trendChangePercent?.let { delta ->
                val isPositive = delta >= 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background((if (isPositive) EmeraldGlow else CoralAlert).copy(alpha = 0.24f))
                        .border(
                            1.dp,
                            (if (isPositive) EmeraldGlow else CoralAlert).copy(alpha = 0.7f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%+.2f%% (%dD)", delta, uiState.trendDays),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPositive) EmeraldGlow else CoralAlert
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            contentPadding = 14.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 14, 30).forEach { days ->
                            val selected = uiState.trendDays == days
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) palette.pillActiveTop else palette.glassFillBottom)
                                    .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .clickable { onSelectTrendDays(days) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${days}D",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else palette.textSecondary
                                )
                            }
                        }
                    }
                    if (uiState.historicalPoints.isNotEmpty()) {
                        val min = uiState.historicalPoints.minOf { it.value }
                        val max = uiState.historicalPoints.maxOf { it.value }
                        Text(
                            text = String.format(Locale.US, "%.4f – %.4f", min, max),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                when {
                    uiState.isHistoryLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = palette.chartLine,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                    uiState.historicalPoints.size >= 2 -> {
                        LiveTrendChart(
                            points = uiState.historicalPoints,
                            lineColor = palette.chartLine,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Historical chart available for major ECB currency pairs.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (uiState.isLive) EmeraldGlow else AmberNotice)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (uiState.isLive) {
                    "${strings.liveRates} (${uiState.currencies.size} currencies) • ${uiState.updatedLabel}"
                } else {
                    "${strings.cachedRates} • ${uiState.updatedLabel}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh rates",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CurrencySelectorRow(
    info: CurrencyInfo,
    onClick: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.glassFillTop),
            contentAlignment = Alignment.Center
        ) {
            Text(text = info.flagEmoji, fontSize = 24.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = info.code,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = info.name,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Choose currency",
            tint = palette.textSecondary
        )
    }
}

@Composable
private fun LiveTrendChart(
    points: List<RatePoint>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minVal = points.minOf { it.value }
        val maxVal = points.maxOf { it.value }
        val span = (maxVal - minVal).takeIf { it > 1e-9 } ?: 1.0

        val padY = 12.dp.toPx()
        val usableH = (h - padY * 2).coerceAtLeast(1f)
        val stepX = w / (points.size - 1).coerceAtLeast(1)

        val coords = points.mapIndexed { idx, pt ->
            val x = idx * stepX
            val normalized = ((pt.value - minVal) / span).toFloat()
            val y = h - padY - normalized * usableH
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                lineTo(coords[i].x, coords[i].y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.32f),
                    lineColor.copy(alpha = 0.0f)
                )
            )
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 2.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        coords.forEach { pt ->
            drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = pt)
            drawCircle(color = lineColor, radius = 2.2.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun RatesListContent(
    uiState: CurrencyUiState,
    onSearchQueryChanged: (String) -> Unit,
    onSelectRate: (String) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val filtered = remember(uiState.currencies, uiState.searchQuery, uiState.baseCode) {
        val q = uiState.searchQuery.trim().lowercase(Locale.US)
        uiState.currencies.filter {
            it.code != uiState.baseCode &&
                (q.isEmpty() ||
                    it.code.lowercase(Locale.US).contains(q) ||
                    it.name.lowercase(Locale.US).contains(q) ||
                    it.countriesSearchText.lowercase(Locale.US).contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        SearchGlassBar(
            query = uiState.searchQuery,
            placeholder = "Search all currencies or countries...",
            onQueryChange = onSearchQueryChanged
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.code }) { item ->
                val rate = uiState.rates[item.code]
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectRate(item.code) },
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.flagEmoji, fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.code,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = rate?.let { String.format(Locale.US, "1 %s = %.4f", uiState.baseCode, it) } ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountriesDirectoryContent(
    uiState: CurrencyUiState,
    onSearchQueryChanged: (String) -> Unit,
    onSelectCountryCurrency: (String) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val filteredCountries = remember(uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) WorldCurrencies.allCountries
        else WorldCurrencies.allCountries.filter {
            it.countryName.lowercase(Locale.US).contains(q) ||
                it.currencyCode.lowercase(Locale.US).contains(q) ||
                it.currencyName.lowercase(Locale.US).contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        SearchGlassBar(
            query = uiState.searchQuery,
            placeholder = "Search all ${WorldCurrencies.allCountries.size} world countries & flags...",
            onQueryChange = onSearchQueryChanged
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filteredCountries, key = { it.countryCode }) { country ->
                val rate = uiState.rates[country.currencyCode]
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectCountryCurrency(country.currencyCode) },
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(country.flagEmoji, fontSize = 28.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = country.countryName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${country.currencyCode} • ${country.currencyName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (rate != null) {
                            Text(
                                text = String.format(Locale.US, "%.4f", rate),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchGlassBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(palette.textPrimary),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
