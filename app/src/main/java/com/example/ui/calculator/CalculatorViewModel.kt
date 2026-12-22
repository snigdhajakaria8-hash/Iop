package com.example.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CalculationEntity
import com.example.data.repository.CalculatorRepository
import com.example.domain.EvalResult
import com.example.domain.ExpressionEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val expression: String = "",
    val displayValue: String = "0",
    val secondaryExpression: String = "",
    val isScientific: Boolean = false,
    val isDegreeMode: Boolean = true,
    val isInverseMode: Boolean = false,
    val lastAnswer: String? = null,
    val decimalPrecision: Int = 10,
    val justEvaluated: Boolean = false,
    val errorMessage: String? = null
)

class CalculatorViewModel(
    private val repository: CalculatorRepository,
    private val onCalculationSaved: ((CalculationEntity) -> Unit)? = null,
    private val onCalculationDeleted: ((CalculationEntity) -> Unit)? = null,
    private val onHistoryCleared: (() -> Unit)? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val history: StateFlow<List<CalculationEntity>> = repository.historyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun updatePrecision(precision: Int) {
        _uiState.update { state ->
            val updated = state.copy(decimalPrecision = precision.coerceIn(2, 10))
            if (updated.expression.isNotEmpty()) updateLivePreview(updated) else updated
        }
    }

    fun setScientificMode(scientific: Boolean) {
        _uiState.update { it.copy(isScientific = scientific) }
    }

    fun toggleAngleMode() {
        _uiState.update { state ->
            val newDeg = !state.isDegreeMode
            val refreshedDisplay = if (state.expression.isNotEmpty()) {
                when (val res = ExpressionEvaluator.evaluate(state.expression, newDeg, state.decimalPrecision)) {
                    is EvalResult.Success -> res.formatted
                    is EvalResult.Error -> state.displayValue
                }
            } else {
                state.displayValue
            }
            state.copy(isDegreeMode = newDeg, displayValue = refreshedDisplay)
        }
    }

    fun toggleInverseMode() {
        _uiState.update { it.copy(isInverseMode = !it.isInverseMode) }
    }

    fun insertAns() {
        val ans = _uiState.value.lastAnswer ?: return
        onConstant(ans.replace(",", ""))
    }

    fun onDigit(digit: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) "" else state.expression
            val nextExpr = baseExpr + digit
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onDecimal() {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) "0" else state.expression
            val lastToken = baseExpr.takeLastWhile { it.isDigit() || it == '.' }
            if (lastToken.contains('.')) return@update state
            val toAppend = if (baseExpr.isEmpty() || !baseExpr.last().isDigit()) "0." else "."
            val nextExpr = baseExpr + toAppend
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onOperator(op: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) {
                state.displayValue.replace(",", "")
            } else {
                state.expression
            }
            if (baseExpr.isEmpty()) {
                if (op == "−") {
                    return@update state.copy(expression = "−", displayValue = "−", justEvaluated = false)
                }
                return@update state
            }
            val operators = setOf('+', '−', '×', '÷', '^', '-', '*', '/')
            val nextExpr = if (baseExpr.last() in operators) {
                baseExpr.dropLast(1) + op
            } else {
                baseExpr + op
            }
            state.copy(
                expression = nextExpr,
                secondaryExpression = formatDisplayExpression(nextExpr),
                justEvaluated = false,
                errorMessage = null
            )
        }
    }

    fun onFunction(funcPrefix: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) "" else state.expression
            val nextExpr = baseExpr + funcPrefix
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onConstant(symbol: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) "" else state.expression
            val nextExpr = baseExpr + symbol
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onParenthesis(paren: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) "" else state.expression
            val nextExpr = baseExpr + paren
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onPostfix(symbol: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) state.displayValue.replace(",", "") else state.expression
            if (baseExpr.isEmpty()) return@update state
            val nextExpr = baseExpr + symbol
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onToggleSign() {
        _uiState.update { state ->
            val expr = if (state.justEvaluated) state.displayValue.replace(",", "") else state.expression
            if (expr.isEmpty()) return@update state
            val nextExpr = if (expr.startsWith("−") || expr.startsWith("-")) {
                expr.drop(1)
            } else {
                "−($expr)"
            }
            updateLivePreview(state.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onClear() {
        _uiState.update {
            CalculatorUiState(
                isScientific = it.isScientific,
                isDegreeMode = it.isDegreeMode,
                isInverseMode = it.isInverseMode,
                lastAnswer = it.lastAnswer,
                decimalPrecision = it.decimalPrecision
            )
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.justEvaluated || state.expression.isEmpty()) {
                return@update CalculatorUiState(
                    isScientific = state.isScientific,
                    isDegreeMode = state.isDegreeMode,
                    isInverseMode = state.isInverseMode,
                    lastAnswer = state.lastAnswer,
                    decimalPrecision = state.decimalPrecision
                )
            }
            val funcSuffixes = listOf(
                "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
                "sin(", "cos(", "tan(", "log(", "ln(", "abs(", "³√", "10^", "e^"
            )
            val matchedFunc = funcSuffixes.firstOrNull { state.expression.endsWith(it) }
            val nextExpr = if (matchedFunc != null) {
                state.expression.dropLast(matchedFunc.length)
            } else {
                state.expression.dropLast(1)
            }
            if (nextExpr.isEmpty()) {
                CalculatorUiState(
                    isScientific = state.isScientific,
                    isDegreeMode = state.isDegreeMode,
                    isInverseMode = state.isInverseMode,
                    lastAnswer = state.lastAnswer,
                    decimalPrecision = state.decimalPrecision
                )
            } else {
                updateLivePreview(state.copy(expression = nextExpr, errorMessage = null))
            }
        }
    }

    fun onEquals() {
        val current = _uiState.value
        if (current.expression.isBlank()) return

        val openCount = current.expression.count { it == '(' }
        val closeCount = current.expression.count { it == ')' }
        val balancedExpr = if (openCount > closeCount) {
            current.expression + ")".repeat(openCount - closeCount)
        } else {
            current.expression
        }

        when (val result = ExpressionEvaluator.evaluate(balancedExpr, current.isDegreeMode, current.decimalPrecision)) {
            is EvalResult.Success -> {
                val prettyExpr = formatDisplayExpression(balancedExpr)
                _uiState.update {
                    it.copy(
                        expression = balancedExpr,
                        secondaryExpression = "$prettyExpr =",
                        displayValue = result.formatted,
                        lastAnswer = result.formatted,
                        justEvaluated = true,
                        errorMessage = null
                    )
                }
                viewModelScope.launch {
                    val saved = repository.saveCalculation(
                        expression = prettyExpr,
                        result = result.formatted,
                        isScientific = current.isScientific
                    )
                    onCalculationSaved?.invoke(saved)
                }
            }
            is EvalResult.Error -> {
                _uiState.update {
                    it.copy(
                        displayValue = result.message,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun loadFromHistory(item: CalculationEntity) {
        val rawResult = item.result.replace(",", "")
        _uiState.update {
            it.copy(
                expression = rawResult,
                secondaryExpression = "${item.expression} =",
                displayValue = item.result,
                isScientific = item.isScientific,
                justEvaluated = true,
                errorMessage = null
            )
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            val target = repository.getById(id)
            repository.deleteCalculation(id)
            if (target != null) {
                onCalculationDeleted?.invoke(target)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            onHistoryCleared?.invoke()
        }
    }

    private fun updateLivePreview(state: CalculatorUiState): CalculatorUiState {
        val expr = state.expression
        val pretty = formatDisplayExpression(expr)
        val openCount = expr.count { it == '(' }
        val closeCount = expr.count { it == ')' }
        val balanced = if (openCount > closeCount) expr + ")".repeat(openCount - closeCount) else expr

        val preview = when (val res = ExpressionEvaluator.evaluate(balanced, state.isDegreeMode, state.decimalPrecision)) {
            is EvalResult.Success -> res.formatted
            is EvalResult.Error -> {
                val trailing = expr.takeLastWhile { it.isDigit() || it == '.' }
                trailing.ifEmpty { state.displayValue }
            }
        }
        return state.copy(
            secondaryExpression = pretty,
            displayValue = preview
        )
    }

    private fun formatDisplayExpression(expr: String): String {
        return expr
            .replace("*", " × ")
            .replace("×", " × ")
            .replace("/", " ÷ ")
            .replace("÷", " ÷ ")
            .replace("+", " + ")
            .replace("−", " − ")
            .replace("  ", " ")
            .trim()
    }

    class Factory(
        private val repository: CalculatorRepository,
        private val onCalculationSaved: ((CalculationEntity) -> Unit)? = null,
        private val onCalculationDeleted: ((CalculationEntity) -> Unit)? = null,
        private val onHistoryCleared: (() -> Unit)? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalculatorViewModel(
                repository = repository,
                onCalculationSaved = onCalculationSaved,
                onCalculationDeleted = onCalculationDeleted,
                onHistoryCleared = onHistoryCleared
            ) as T
        }
    }
}
