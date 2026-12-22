package com.example.data.repository

import com.example.data.local.CurrencyCacheDao
import com.example.data.local.CurrencyCacheEntity
import com.example.data.network.FrankfurterApi
import com.example.data.network.NetworkModule
import com.example.data.network.OpenErApi
import com.squareup.moshi.Types
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CurrencyInfo(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val countriesSearchText: String = ""
)

data class RatePoint(
    val date: String,
    val value: Double
)

data class CurrencyRatesSnapshot(
    val base: String,
    val rates: Map<String, Double>,
    val currencies: List<CurrencyInfo>,
    val apiDate: String,
    val fetchedAtMillis: Long,
    val isLive: Boolean
)

class CurrencyRepository(
    private val cacheDao: CurrencyCacheDao,
    private val frankfurterApi: FrankfurterApi = NetworkModule.frankfurterApi,
    private val openErApi: OpenErApi = NetworkModule.openErApi
) {
    private val mapAdapter = NetworkModule.moshi.adapter<Map<String, Double>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Double::class.javaObjectType)
    )

    private var cachedCurrencyNames: Map<String, String> = emptyMap()

    suspend fun fetchRates(base: String): Result<CurrencyRatesSnapshot> {
        return try {
            val names = runCatching { frankfurterApi.getCurrencies() }.getOrNull()
            if (!names.isNullOrEmpty()) {
                cachedCurrencyNames = names
            }

            // Open ER API provides 160+ world currencies covering virtually all countries; Frankfurter is fallback
            val openEr = runCatching { openErApi.getLatestRates(base) }.getOrNull()
            val (resolvedBase, fullRates, apiDate) = if (openEr != null && openEr.result == "success" && openEr.rates.isNotEmpty()) {
                val map = openEr.rates.toMutableMap().apply { put(openEr.baseCode, 1.0) }
                Triple(openEr.baseCode, map, openEr.timeLastUpdateUtc ?: "")
            } else {
                val latest = frankfurterApi.getLatestRates(base)
                val map = latest.rates.toMutableMap().apply { put(latest.base, 1.0) }
                Triple(latest.base, map, latest.date)
            }

            val now = System.currentTimeMillis()
            cacheDao.upsert(
                CurrencyCacheEntity(
                    baseCode = resolvedBase,
                    ratesJson = mapAdapter.toJson(fullRates),
                    apiDate = apiDate,
                    fetchedAtMillis = now
                )
            )

            Result.success(
                CurrencyRatesSnapshot(
                    base = resolvedBase,
                    rates = fullRates,
                    currencies = buildCurrencyList(fullRates.keys, cachedCurrencyNames),
                    apiDate = apiDate,
                    fetchedAtMillis = now,
                    isLive = true
                )
            )
        } catch (e: Exception) {
            val cached = cacheDao.getByBase(base)
            if (cached != null) {
                val parsed = runCatching { mapAdapter.fromJson(cached.ratesJson) }.getOrNull()
                if (!parsed.isNullOrEmpty()) {
                    return Result.success(
                        CurrencyRatesSnapshot(
                            base = cached.baseCode,
                            rates = parsed,
                            currencies = buildCurrencyList(parsed.keys, cachedCurrencyNames),
                            apiDate = cached.apiDate,
                            fetchedAtMillis = cached.fetchedAtMillis,
                            isLive = false
                        )
                    )
                }
            }
            Result.failure(e)
        }
    }

    suspend fun fetchHistoricalSeries(base: String, target: String, days: Int = 14): List<RatePoint> {
        if (base == target) return emptyList()
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val endDate = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -days)
            val startDate = fmt.format(cal.time)
            val response = frankfurterApi.getTimeSeries("$startDate..$endDate", base, target)
            response.rates.entries
                .sortedBy { it.key }
                .mapNotNull { (date, map) ->
                    map[target]?.let { RatePoint(date = date, value = it) }
                }
        }.getOrDefault(emptyList())
    }

    private fun buildCurrencyList(
        codes: Set<String>,
        names: Map<String, String>
    ): List<CurrencyInfo> {
        val priority = listOf("USD", "EUR", "GBP", "JPY", "INR", "AED", "SAR", "CAD", "AUD", "CHF", "CNY", "SGD")
        return codes.sortedWith(
            compareBy<String> { code ->
                val idx = priority.indexOf(code)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it }
        ).map { code ->
            CurrencyInfo(
                code = code,
                name = WorldCurrencies.currencyName(code, names),
                flagEmoji = WorldCurrencies.flagForCurrency(code),
                countriesSearchText = WorldCurrencies.countriesLabelForCurrency(code)
            )
        }
    }
}

fun formatTimeLabel(millis: Long): String {
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(Date(millis))
}
