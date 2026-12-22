package com.example.data.repository

import java.util.Currency
import java.util.Locale

data class WorldCountryCurrency(
    val countryCode: String,
    val countryName: String,
    val currencyCode: String,
    val currencyName: String,
    val flagEmoji: String
)

object WorldCurrencies {

    fun countryCodeToFlag(isoCountryCode: String): String {
        val cc = isoCountryCode.uppercase(Locale.US)
        if (cc == "EU") return "🇪🇺"
        if (cc.length != 2 || !cc[0].isLetter() || !cc[1].isLetter()) return "🌐"
        val first = Character.codePointAt(cc, 0) - 'A'.code + 0x1F1E6
        val second = Character.codePointAt(cc, 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    // Maps every ISO-4217 world currency code to its representative ISO-3166 country code for flags
    private val currencyToCountryCode: Map<String, String> = mapOf(
        "AED" to "AE", "AFN" to "AF", "ALL" to "AL", "AMD" to "AM", "ANG" to "CW",
        "AOA" to "AO", "ARS" to "AR", "AUD" to "AU", "AWG" to "AW", "AZN" to "AZ",
        "BAM" to "BA", "BBD" to "BB", "BDT" to "BD", "BGN" to "BG", "BHD" to "BH",
        "BIF" to "BI", "BMD" to "BM", "BND" to "BN", "BOB" to "BO", "BRL" to "BR",
        "BSD" to "BS", "BTN" to "BT", "BWP" to "BW", "BYN" to "BY", "BZD" to "BZ",
        "CAD" to "CA", "CDF" to "CD", "CHF" to "CH", "CLF" to "CL", "CLP" to "CL",
        "CNH" to "CN", "CNY" to "CN", "COP" to "CO", "CRC" to "CR", "CUC" to "CU",
        "CUP" to "CU", "CVE" to "CV", "CZK" to "CZ", "DJF" to "DJ", "DKK" to "DK",
        "DOP" to "DO", "DZD" to "DZ", "EGP" to "EG", "ERN" to "ER", "ETB" to "ET",
        "EUR" to "EU", "FJD" to "FJ", "FKP" to "FK", "FOK" to "FO", "GBP" to "GB",
        "GEL" to "GE", "GGP" to "GG", "GHS" to "GH", "GIP" to "GI", "GMD" to "GM",
        "GNF" to "GN", "GTQ" to "GT", "GYD" to "GY", "HKD" to "HK", "HNL" to "HN",
        "HRK" to "HR", "HTG" to "HT", "HUF" to "HU", "IDR" to "ID", "ILS" to "IL",
        "IMP" to "IM", "INR" to "IN", "IQD" to "IQ", "IRR" to "IR", "ISK" to "IS",
        "JEP" to "JE", "JMD" to "JM", "JOD" to "JO", "JPY" to "JP", "KES" to "KE",
        "KGS" to "KG", "KHR" to "KH", "KID" to "KI", "KMF" to "KM", "KPW" to "KP",
        "KRW" to "KR", "KWD" to "KW", "KYD" to "KY", "KZT" to "KZ", "LAK" to "LA",
        "LBP" to "LB", "LKR" to "LK", "LRD" to "LR", "LSL" to "LS", "LYD" to "LY",
        "MAD" to "MA", "MDL" to "MD", "MGA" to "MG", "MKD" to "MK", "MMK" to "MM",
        "MNT" to "MN", "MOP" to "MO", "MRU" to "MR", "MUR" to "MU", "MVR" to "MV",
        "MWK" to "MW", "MXN" to "MX", "MYR" to "MY", "MZN" to "MZ", "NAD" to "NA",
        "NGN" to "NG", "NIO" to "NI", "NOK" to "NO", "NPR" to "NP", "NZD" to "NZ",
        "OMR" to "OM", "PAB" to "PA", "PEN" to "PE", "PGK" to "PG", "PHP" to "PH",
        "PKR" to "PK", "PLN" to "PL", "PYG" to "PY", "QAR" to "QA", "RON" to "RO",
        "RSD" to "RS", "RUB" to "RU", "RWF" to "RW", "SAR" to "SA", "SBD" to "SB",
        "SCR" to "SC", "SDG" to "SD", "SEK" to "SE", "SGD" to "SG", "SHP" to "SH",
        "SLE" to "SL", "SLL" to "SL", "SOS" to "SO", "SRD" to "SR", "SSP" to "SS",
        "STN" to "ST", "SVC" to "SV", "SYP" to "SY", "SZL" to "SZ", "THB" to "TH",
        "TJS" to "TJ", "TMT" to "TM", "TND" to "TN", "TOP" to "TO", "TRY" to "TR",
        "TTD" to "TT", "TVD" to "TV", "TWD" to "TW", "TZS" to "TZ", "UAH" to "UA",
        "UGX" to "UG", "USD" to "US", "UYU" to "UY", "UZS" to "UZ", "VES" to "VE",
        "VND" to "VN", "VUV" to "VU", "WST" to "WS", "XAF" to "CM", "XCD" to "LC",
        "XCG" to "CW", "XDR" to "UN", "XOF" to "SN", "XPF" to "PF", "YER" to "YE",
        "ZAR" to "ZA", "ZMW" to "ZM", "ZWL" to "ZW", "ZWG" to "ZW"
    )

    private val customCurrencyNames: Map<String, String> = mapOf(
        "FOK" to "Faroese Króna",
        "GGP" to "Guernsey Pound",
        "IMP" to "Manx Pound",
        "JEP" to "Jersey Pound",
        "KID" to "Kiribati Dollar",
        "SLE" to "Sierra Leonean Leone",
        "TVD" to "Tuvaluan Dollar",
        "XCG" to "Caribbean Guilder",
        "XDR" to "IMF Special Drawing Rights",
        "ZWG" to "Zimbabwe Gold"
    )

    fun flagForCurrency(currencyCode: String): String {
        val code = currencyCode.uppercase(Locale.US)
        if (code == "XDR") return "🌐"
        val countryCode = currencyToCountryCode[code]
        return if (countryCode != null) countryCodeToFlag(countryCode) else "🌐"
    }

    fun currencyName(currencyCode: String, apiNames: Map<String, String> = emptyMap()): String {
        val code = currencyCode.uppercase(Locale.US)
        apiNames[code]?.let { return it }
        customCurrencyNames[code]?.let { return it }
        return runCatching { Currency.getInstance(code).displayName }.getOrNull() ?: code
    }

    // All world countries & territories mapped to their official ISO-4217 currency & flag
    val allCountries: List<WorldCountryCurrency> by lazy {
        val explicitOverrides = mapOf(
            "PS" to "ILS", "AQ" to "USD", "XK" to "EUR", "TW" to "TWD",
            "GS" to "GBP", "EH" to "MAD", "PN" to "NZD", "CK" to "NZD",
            "NU" to "NZD", "TK" to "NZD", "FO" to "FOK", "GG" to "GGP",
            "IM" to "IMP", "JE" to "JEP", "KI" to "KID", "TV" to "TVD",
            "ZW" to "ZWG", "SL" to "SLE", "CW" to "XCG", "SX" to "XCG"
        )

        Locale.getISOCountries()
            .mapNotNull { countryCode ->
                val locale = Locale.Builder().setRegion(countryCode).build()
                val countryName = locale.getDisplayCountry(Locale.ENGLISH).trim()
                if (countryName.isEmpty()) return@mapNotNull null

                val currencyCode = explicitOverrides[countryCode]
                    ?: runCatching { Currency.getInstance(locale)?.currencyCode }.getOrNull()
                    ?: return@mapNotNull null

                WorldCountryCurrency(
                    countryCode = countryCode,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    currencyName = currencyName(currencyCode),
                    flagEmoji = countryCodeToFlag(countryCode)
                )
            }
            .sortedBy { it.countryName }
    }

    private val countriesByCurrency: Map<String, String> by lazy {
        allCountries
            .groupBy { it.currencyCode }
            .mapValues { (_, list) -> list.joinToString(", ") { it.countryName } }
    }

    fun countriesLabelForCurrency(currencyCode: String): String {
        return countriesByCurrency[currencyCode.uppercase(Locale.US)] ?: ""
    }
}
