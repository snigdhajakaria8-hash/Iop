package com.example.ui.currency

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CurrencyInfo
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.RatePoint
import com.example.data.repository.formatTimeLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CurrencyUiState(
    val selectedTab: Int = 0, // 0 = Converter, 1 = Rates
    val baseCode: String = "USD",
    val targetCode: String = "EUR",
    val amountInput: String = "",
    val rates: Map<String, Double> = emptyMap(),
    val currencies: List<CurrencyInfo> = emptyList(),
    val historicalPoints: List<RatePoint> = emptyList(),
    val trendDays: Int = 14,
    val isLoading: Boolean = true,
    val isHistoryLoading: Boolean = false,
    val isLive: Boolean = false,
    val updatedLabel: String = "",
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val pickerSearchQuery: String = ""
) {
    val currentRate: Double?
        get() = if (baseCode == targetCode) 1.0 else rates[targetCode]

    val effectiveAmount: Double?
        get() = if (amountInput.isEmpty()) 1.0 else amountInput.toDoubleOrNull()

    val convertedAmount: Double?
        get() {
            val amount = effectiveAmount ?: return null
            val rate = currentRate ?: return null
            return amount * rate
        }

    val trendChangePercent: Double?
        get() {
            if (historicalPoints.size < 2) return null
            val first = historicalPoints.first().value
            val last = historicalPoints.last().value
            if (first == 0.0) return null
            return ((last - first) / first) * 100.0
        }
}

class CurrencyViewModel(
    private val repository: CurrencyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CurrencyUiState())
    val uiState: StateFlow<CurrencyUiState> = _uiState.asStateFlow()

    init {
        refreshRates()
    }

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onAmountChanged(input: String) {
        val filtered = input.filter { it.isDigit() || it == '.' }
        if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
            _uiState.update { it.copy(amountInput = filtered) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onPickerSearchChanged(query: String) {
        _uiState.update { it.copy(pickerSearchQuery = query) }
    }

    fun selectTrendDays(days: Int) {
        if (days == _uiState.value.trendDays) return
        _uiState.update { it.copy(trendDays = days) }
        loadHistory(_uiState.value.baseCode, _uiState.value.targetCode, days)
    }

    fun selectBaseCurrency(code: String) {
        if (code == _uiState.value.baseCode) return
        _uiState.update { it.copy(baseCode = code, pickerSearchQuery = "") }
        refreshRates()
    }

    fun selectTargetCurrency(code: String) {
        _uiState.update { it.copy(targetCode = code, pickerSearchQuery = "") }
        loadHistory(_uiState.value.baseCode, code, _uiState.value.trendDays)
    }

    fun swapCurrencies() {
        val current = _uiState.value
        val newBase = current.targetCode
        val newTarget = current.baseCode
        _uiState.update { it.copy(baseCode = newBase, targetCode = newTarget) }
        refreshRates()
    }

    fun refreshRates() {
        val base = _uiState.value.baseCode
        val target = _uiState.value.targetCode
        val days = _uiState.value.trendDays
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.fetchRates(base)
            result.onSuccess { snapshot ->
                val resolvedTarget = if (snapshot.rates.containsKey(target) || target == base) {
                    target
                } else {
                    snapshot.currencies.firstOrNull { it.code != base }?.code ?: base
                }
                _uiState.update {
                    it.copy(
                        rates = snapshot.rates,
                        currencies = snapshot.currencies,
                        targetCode = resolvedTarget,
                        isLoading = false,
                        isLive = snapshot.isLive,
                        updatedLabel = formatTimeLabel(snapshot.fetchedAtMillis),
                        errorMessage = null
                    )
                }
                loadHistory(base, resolvedTarget, days)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLive = false,
                        errorMessage = err.localizedMessage ?: "Unable to fetch live rates"
                    )
                }
            }
        }
    }

    private fun loadHistory(base: String, target: String, days: Int) {
        if (base == target) {
            _uiState.update { it.copy(historicalPoints = emptyList(), isHistoryLoading = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isHistoryLoading = true) }
            val points = repository.fetchHistoricalSeries(base, target, days = days)
            _uiState.update { it.copy(historicalPoints = points, isHistoryLoading = false) }
        }
    }

    class Factory(private val repository: CurrencyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CurrencyViewModel(repository) as T
        }
    }
}
