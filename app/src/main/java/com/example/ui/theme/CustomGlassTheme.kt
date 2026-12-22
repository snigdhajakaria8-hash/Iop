package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.pow

@Immutable
data class CustomGlassTheme(
    val id: String,
    val name: String,
    val prompt: String,
    val isDark: Boolean,
    val bgTop: Long,
    val bgMid: Long,
    val bgBottom: Long,
    val orbBlue: Long,
    val orbCyan: Long,
    val orbViolet: Long,
    val operatorTop: Long,
    val operatorBottom: Long,
    val equalsTop: Long,
    val equalsBottom: Long,
    val pillActiveTop: Long,
    val pillActiveBottom: Long,
    val chartLine: Long,
    val createdAtMillis: Long
)

private fun relativeLuminance(colorLong: Long): Double {
    val r = ((colorLong shr 16) and 0xFF) / 255.0
    val g = ((colorLong shr 8) and 0xFF) / 255.0
    val b = (colorLong and 0xFF) / 255.0
    fun linear(c: Double): Double = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
}

fun contrastTextColor(background: Color): Color {
    val argb = (
        ((background.alpha * 255).toInt() shl 24) or
            ((background.red * 255).toInt() shl 16) or
            ((background.green * 255).toInt() shl 8) or
            (background.blue * 255).toInt()
        ).toLong() and 0xFFFFFFFFL
    return if (relativeLuminance(argb) > 0.45) Color(0xFF0E1B3D) else Color.White
}

private fun forceOpaque(argb: Long): Long = (argb and 0x00FFFFFFL) or 0xFF000000L

private fun withAlpha(argb: Long, alpha: Float): Color {
    val c = Color(forceOpaque(argb))
    return c.copy(alpha = alpha.coerceIn(0f, 1f))
}

fun parseHexColor(raw: String?, fallback: Long): Long {
    val cleaned = raw?.trim()?.removePrefix("#")?.removePrefix("0x")?.removePrefix("0X").orEmpty()
    if (cleaned.length != 6 && cleaned.length != 8) return forceOpaque(fallback)
    val parsed = cleaned.toLongOrNull(16) ?: return forceOpaque(fallback)
    val rgb = if (cleaned.length == 8) parsed and 0x00FFFFFFL else parsed
    return rgb or 0xFF000000L
}

fun CustomGlassTheme.toLiquidGlassPalette(): LiquidGlassPalette {
    val bgTopColor = Color(forceOpaque(bgTop))
    val bgMidColor = Color(forceOpaque(bgMid))
    val bgBottomColor = Color(forceOpaque(bgBottom))
    val avgBgLum = (
        relativeLuminance(bgTop) + relativeLuminance(bgMid) + relativeLuminance(bgBottom)
        ) / 3.0
    // Guardrail: trust actual background luminance so text never becomes unreadable
    val effectiveIsDark = avgBgLum < 0.48

    val orbBlueColor = Color(forceOpaque(orbBlue))
    val orbCyanColor = Color(forceOpaque(orbCyan))
    val orbVioletColor = Color(forceOpaque(orbViolet))

    val glassFillTop = if (effectiveIsDark) {
        lerp(Color.White, orbCyanColor, 0.14f).copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.78f)
    }
    val glassFillBottom = if (effectiveIsDark) {
        lerp(Color.White, orbBlueColor, 0.35f).copy(alpha = 0.09f)
    } else {
        lerp(Color.White, orbBlueColor, 0.18f).copy(alpha = 0.48f)
    }
    val glassElevatedTop = if (effectiveIsDark) {
        lerp(Color.White, orbCyanColor, 0.12f).copy(alpha = 0.29f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }
    val glassElevatedBottom = if (effectiveIsDark) {
        lerp(Color.White, orbVioletColor, 0.28f).copy(alpha = 0.13f)
    } else {
        lerp(Color.White, orbCyanColor, 0.16f).copy(alpha = 0.58f)
    }

    val textPrimary = if (effectiveIsDark) {
        Color.White
    } else {
        lerp(Color(0xFF0E1B3D), bgTopColor, 0.08f)
    }
    val textSecondary = if (effectiveIsDark) {
        lerp(Color.White, orbCyanColor, 0.18f).copy(alpha = 0.88f)
    } else {
        lerp(Color(0xFF283A6B), orbBlueColor, 0.18f)
    }
    val textMuted = if (effectiveIsDark) {
        lerp(Color.White, orbBlueColor, 0.28f).copy(alpha = 0.68f)
    } else {
        lerp(Color(0xFF475569), orbBlueColor, 0.22f)
    }

    val dividerColor = if (effectiveIsDark) {
        Color.White.copy(alpha = 0.17f)
    } else {
        textPrimary.copy(alpha = 0.18f)
    }

    return LiquidGlassPalette(
        isDark = effectiveIsDark,
        bgTop = bgTopColor,
        bgMid = bgMidColor,
        bgBottom = bgBottomColor,
        orbBlue = orbBlueColor,
        orbCyan = orbCyanColor,
        orbViolet = orbVioletColor,
        glassFillTop = glassFillTop,
        glassFillBottom = glassFillBottom,
        glassElevatedTop = glassElevatedTop,
        glassElevatedBottom = glassElevatedBottom,
        glassBorderTop = if (effectiveIsDark) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.96f),
        glassBorderBottom = orbCyanColor.copy(alpha = if (effectiveIsDark) 0.28f else 0.42f),
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        operatorTop = withAlpha(operatorTop, 0.92f),
        operatorBottom = withAlpha(operatorBottom, 0.94f),
        equalsTop = withAlpha(equalsTop, 0.95f),
        equalsBottom = withAlpha(equalsBottom, 0.95f),
        emeraldTop = withAlpha(chartLine, 0.88f),
        emeraldBottom = lerp(Color(forceOpaque(chartLine)), orbCyanColor, 0.35f).copy(alpha = 0.90f),
        pillActiveTop = withAlpha(pillActiveTop, 0.93f),
        pillActiveBottom = withAlpha(pillActiveBottom, 0.94f),
        dividerColor = dividerColor,
        chartLine = Color(forceOpaque(chartLine))
    )
}

fun paletteToColorScheme(palette: LiquidGlassPalette): ColorScheme {
    return if (palette.isDark) {
        darkColorScheme(
            primary = palette.operatorTop.copy(alpha = 1f),
            onPrimary = contrastTextColor(palette.operatorTop),
            secondary = palette.orbCyan,
            onSecondary = contrastTextColor(palette.orbCyan),
            tertiary = palette.equalsTop.copy(alpha = 1f),
            onTertiary = contrastTextColor(palette.equalsTop),
            background = palette.bgTop,
            onBackground = palette.textPrimary,
            surface = palette.bgMid,
            onSurface = palette.textPrimary,
            surfaceVariant = lerp(palette.bgMid, palette.orbBlue, 0.22f),
            onSurfaceVariant = palette.textSecondary,
            error = CoralAlert,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.operatorTop.copy(alpha = 1f),
            onPrimary = contrastTextColor(palette.operatorTop),
            secondary = palette.orbCyan,
            onSecondary = contrastTextColor(palette.orbCyan),
            tertiary = palette.equalsTop.copy(alpha = 1f),
            onTertiary = contrastTextColor(palette.equalsTop),
            background = palette.bgTop,
            onBackground = palette.textPrimary,
            surface = lerp(Color.White, palette.bgMid, 0.35f),
            onSurface = palette.textPrimary,
            surfaceVariant = lerp(Color.White, palette.bgBottom, 0.55f),
            onSurfaceVariant = palette.textSecondary,
            error = CoralAlert,
            onError = Color.White
        )
    }
}

private fun stripCodeFences(raw: String): String {
    var cleaned = raw.trim()
    if (cleaned.startsWith("```")) {
        cleaned = cleaned.removePrefix("```json").removePrefix("```JSON").removePrefix("```")
        val endIdx = cleaned.lastIndexOf("```")
        if (endIdx >= 0) cleaned = cleaned.substring(0, endIdx)
    }
    cleaned = cleaned.trim()
    val start = cleaned.indexOf('{')
    val end = cleaned.lastIndexOf('}')
    if (start >= 0 && end > start) {
        return cleaned.substring(start, end + 1)
    }
    return cleaned
}

fun parseThemeJsonFromAi(rawText: String, prompt: String): CustomGlassTheme {
    val jsonStr = stripCodeFences(rawText)
    val obj = JSONObject(jsonStr)
    val isDark = obj.optBoolean("isDark", true)

    val fallbackBgTop = if (isDark) 0xFF060B24L else 0xFFEFF6FFL
    val fallbackBgMid = if (isDark) 0xFF10245EL else 0xFFDCEBFFL
    val fallbackBgBottom = if (isDark) 0xFF091236L else 0xFFCDE2FFL
    val fallbackOrbBlue = if (isDark) 0xFF2563EBL else 0xFF60A5FAL
    val fallbackOrbCyan = if (isDark) 0xFF06B6D4L else 0xFF38BDF8L
    val fallbackOrbViolet = if (isDark) 0xFF7C3AEDL else 0xFFA78BFAL
    val fallbackOpTop = 0xFF3B82F6L
    val fallbackOpBottom = 0xFF1D4ED8L
    val fallbackEqTop = 0xFF8B5CF6L
    val fallbackEqBottom = 0xFF6D28D9L
    val fallbackChart = if (isDark) 0xFF22E58BL else 0xFF059669L

    val rawName = obj.optString("name").trim().ifEmpty { "AI Glass Theme" }.take(32)
    val bgTop = parseHexColor(obj.optString("bgTop"), fallbackBgTop)
    val bgMid = parseHexColor(obj.optString("bgMid"), fallbackBgMid)
    val bgBottom = parseHexColor(obj.optString("bgBottom"), fallbackBgBottom)
    val avgLum = (relativeLuminance(bgTop) + relativeLuminance(bgMid) + relativeLuminance(bgBottom)) / 3.0

    return CustomGlassTheme(
        id = UUID.randomUUID().toString(),
        name = rawName,
        prompt = prompt.trim().take(120),
        isDark = avgLum < 0.48,
        bgTop = bgTop,
        bgMid = bgMid,
        bgBottom = bgBottom,
        orbBlue = parseHexColor(obj.optString("orbBlue"), fallbackOrbBlue),
        orbCyan = parseHexColor(obj.optString("orbCyan"), fallbackOrbCyan),
        orbViolet = parseHexColor(obj.optString("orbViolet"), fallbackOrbViolet),
        operatorTop = parseHexColor(obj.optString("operatorTop"), fallbackOpTop),
        operatorBottom = parseHexColor(obj.optString("operatorBottom"), fallbackOpBottom),
        equalsTop = parseHexColor(obj.optString("equalsTop"), fallbackEqTop),
        equalsBottom = parseHexColor(obj.optString("equalsBottom"), fallbackEqBottom),
        pillActiveTop = parseHexColor(obj.optString("pillActiveTop"), fallbackOpTop),
        pillActiveBottom = parseHexColor(obj.optString("pillActiveBottom"), fallbackOpBottom),
        chartLine = parseHexColor(obj.optString("chartLine"), fallbackChart),
        createdAtMillis = System.currentTimeMillis()
    )
}

private fun Long.toHexString6(): String = String.format("#%06X", this and 0xFFFFFFL)

fun serializeCustomThemes(themes: List<CustomGlassTheme>): String {
    val array = JSONArray()
    themes.forEach { t ->
        array.put(
            JSONObject()
                .put("id", t.id)
                .put("name", t.name)
                .put("prompt", t.prompt)
                .put("isDark", t.isDark)
                .put("bgTop", t.bgTop.toHexString6())
                .put("bgMid", t.bgMid.toHexString6())
                .put("bgBottom", t.bgBottom.toHexString6())
                .put("orbBlue", t.orbBlue.toHexString6())
                .put("orbCyan", t.orbCyan.toHexString6())
                .put("orbViolet", t.orbViolet.toHexString6())
                .put("operatorTop", t.operatorTop.toHexString6())
                .put("operatorBottom", t.operatorBottom.toHexString6())
                .put("equalsTop", t.equalsTop.toHexString6())
                .put("equalsBottom", t.equalsBottom.toHexString6())
                .put("pillActiveTop", t.pillActiveTop.toHexString6())
                .put("pillActiveBottom", t.pillActiveBottom.toHexString6())
                .put("chartLine", t.chartLine.toHexString6())
                .put("createdAtMillis", t.createdAtMillis)
        )
    }
    return array.toString()
}

fun deserializeCustomThemes(json: String): List<CustomGlassTheme> {
    if (json.isBlank() || json == "[]") return emptyList()
    return runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val isDark = obj.optBoolean("isDark", true)
                add(
                    CustomGlassTheme(
                        id = id,
                        name = obj.optString("name", "AI Theme").take(32),
                        prompt = obj.optString("prompt", ""),
                        isDark = isDark,
                        bgTop = parseHexColor(obj.optString("bgTop"), if (isDark) 0xFF040A24L else 0xFFEFF6FFL),
                        bgMid = parseHexColor(obj.optString("bgMid"), if (isDark) 0xFF0B1F5EL else 0xFFDCEBFFL),
                        bgBottom = parseHexColor(obj.optString("bgBottom"), if (isDark) 0xFF071136L else 0xFFCDE2FFL),
                        orbBlue = parseHexColor(obj.optString("orbBlue"), 0xFF2563EBL),
                        orbCyan = parseHexColor(obj.optString("orbCyan"), 0xFF06B6D4L),
                        orbViolet = parseHexColor(obj.optString("orbViolet"), 0xFF7C3AEDL),
                        operatorTop = parseHexColor(obj.optString("operatorTop"), 0xFF3B82F6L),
                        operatorBottom = parseHexColor(obj.optString("operatorBottom"), 0xFF1D4ED8L),
                        equalsTop = parseHexColor(obj.optString("equalsTop"), 0xFF8B5CF6L),
                        equalsBottom = parseHexColor(obj.optString("equalsBottom"), 0xFF6D28D9L),
                        pillActiveTop = parseHexColor(obj.optString("pillActiveTop"), 0xFF2563EBL),
                        pillActiveBottom = parseHexColor(obj.optString("pillActiveBottom"), 0xFF1D4ED8L),
                        chartLine = parseHexColor(obj.optString("chartLine"), 0xFF22E58BL),
                        createdAtMillis = obj.optLong("createdAtMillis", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
