package com.example.e_money_reader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.e_money_reader.data.local.CardIssuer
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Immutable
data class TapColors(
    val bgPrimary: Color,
    val bgSurface: Color,
    val bgElevated: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentGreen: Color,
    val accentGreenBg: Color,
    val accentLavender: Color,
    val accentLavenderBg: Color,
    val accentRed: Color,
    val accentRedBg: Color,
    val primaryButtonBg: Color,
    val primaryButtonText: Color,
    val isDark: Boolean
)

val DarkTapColors = TapColors(
    bgPrimary = Color(0xFF0B0B0E),
    bgSurface = Color(0xFF18181D),
    bgElevated = Color(0xFF222229),
    borderSubtle = Color(0xFF262630),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF9CA3AF),
    textMuted = Color(0xFF6B7280),
    accentGreen = Color(0xFF22C55E),
    accentGreenBg = Color(0xFF142A1E),
    accentLavender = Color(0xFF9188F2),
    accentLavenderBg = Color(0xFF23203A),
    accentRed = Color(0xFFF87171),
    accentRedBg = Color(0xFF2A181B),
    primaryButtonBg = Color(0xFFFFFFFF),
    primaryButtonText = Color(0xFF0B0B0E),
    isDark = true
)

val LightTapColors = TapColors(
    bgPrimary = Color(0xFFF3F4F6),
    bgSurface = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFECEEF2),
    borderSubtle = Color(0xFFE5E7EB),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF6B7280),
    textMuted = Color(0xFF9CA3AF),
    accentGreen = Color(0xFF16A34A),
    accentGreenBg = Color(0xFFDCFCE7),
    accentLavender = Color(0xFF6366F1),
    accentLavenderBg = Color(0xFFEEF2FF),
    accentRed = Color(0xFFDC2626),
    accentRedBg = Color(0xFFFEE2E2),
    primaryButtonBg = Color(0xFF111827),
    primaryButtonText = Color(0xFFFFFFFF),
    isDark = false
)

val LocalTapColors = staticCompositionLocalOf { DarkTapColors }

val BlockColorSwatches: List<Pair<String, String>> = listOf(
    "#2C2C34" to "Graphite",
    "#9188F2" to "Lavender",
    "#22C55E" to "Emerald",
    "#F59E0B" to "Amber",
    "#EF4444" to "Coral",
    "#0D9488" to "Teal",
    "#FFFFFF" to "Pure White"
)

// Legacy dark-only constants preserved for untouched screens until Tasks 4-6 migrate them.
val TapBgPrimary = Color(0xFF0B0B0E)
val TapBgSurface = Color(0xFF18181D)
val TapBgElevated = Color(0xFF222229)
val TapBorderSubtle = Color(0xFF262630)
val TapTextPrimary = Color(0xFFFFFFFF)
val TapTextSecondary = Color(0xFF9CA3AF)
val TapTextMuted = Color(0xFF6B7280)
val TapAccentGreen = Color(0xFF22C55E)
val TapAccentGreenBg = Color(0xFF142A1E)
val TapAccentLavender = Color(0xFF9188F2)
val TapAccentLavenderBg = Color(0xFF23203A)
val TapAccentRed = Color(0xFFF87171)
val TapAccentRedBg = Color(0xFF2A181B)
val TapGoldChip = Color(0xFFEAB308)

private val TapDarkColorScheme = darkColorScheme(
    primary = DarkTapColors.primaryButtonBg,
    onPrimary = DarkTapColors.primaryButtonText,
    secondary = DarkTapColors.accentLavender,
    tertiary = DarkTapColors.accentGreen,
    background = DarkTapColors.bgPrimary,
    onBackground = DarkTapColors.textPrimary,
    surface = DarkTapColors.bgSurface,
    onSurface = DarkTapColors.textPrimary,
    surfaceVariant = DarkTapColors.bgElevated,
    outline = DarkTapColors.borderSubtle,
    error = DarkTapColors.accentRed
)

private val TapLightColorScheme = lightColorScheme(
    primary = LightTapColors.primaryButtonBg,
    onPrimary = LightTapColors.primaryButtonText,
    secondary = LightTapColors.accentLavender,
    tertiary = LightTapColors.accentGreen,
    background = LightTapColors.bgPrimary,
    onBackground = LightTapColors.textPrimary,
    surface = LightTapColors.bgSurface,
    onSurface = LightTapColors.textPrimary,
    surfaceVariant = LightTapColors.bgElevated,
    outline = LightTapColors.borderSubtle,
    error = LightTapColors.accentRed
)

@Composable
fun TapSaldoTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val tapColors = if (darkTheme) DarkTapColors else LightTapColors
    val materialScheme = if (darkTheme) TapDarkColorScheme else TapLightColorScheme

    CompositionLocalProvider(LocalTapColors provides tapColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}

fun parseHexColorOrNull(hex: String?): Color? {
    val clean = hex?.trim()?.removePrefix("#") ?: return null
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val value = clean.toLong(16)
        val argb = if (clean.length == 6) value or 0xFF000000L else value
        Color(argb.toInt())
    }.getOrNull()
}

fun issuerCardGradient(issuer: CardIssuer): Brush {
    val (start, end) = when (issuer) {
        CardIssuer.MANDIRI -> Color(0xFF1E3A8A) to Color(0xFF0D152B)
        CardIssuer.BCA_FLAZZ -> Color(0xFF0F766E) to Color(0xFF0D152B)
        CardIssuer.BNI_TAPCASH -> Color(0xFF9A3412) to Color(0xFF1C100C)
        CardIssuer.BRI_BRIZZI -> Color(0xFF1D4ED8) to Color(0xFF0F172A)
        CardIssuer.UNKNOWN -> Color(0xFF334155) to Color(0xFF0F172A)
    }
    return Brush.linearGradient(
        colors = listOf(start, end),
        start = Offset.Zero,
        end = Offset(600f, 600f)
    )
}

fun issuerDotColor(issuer: CardIssuer): Color = when (issuer) {
    CardIssuer.MANDIRI -> Color(0xFFF59E0B)
    CardIssuer.BCA_FLAZZ -> Color(0xFF2DD4BF)
    CardIssuer.BNI_TAPCASH -> Color(0xFFFB923C)
    CardIssuer.BRI_BRIZZI -> Color(0xFF38BDF8)
    CardIssuer.UNKNOWN -> Color(0xFFCBD5E1)
}

private val rupiahSymbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
}

fun formatRupiah(amount: Long): String {
    val formatter = DecimalFormat("#,###", rupiahSymbols)
    return if (amount < 0L) "-Rp ${formatter.format(abs(amount))}"
    else "Rp ${formatter.format(amount)}"
}

fun formatSignedRupiah(amount: Long): String {
    val formatter = DecimalFormat("#,###", rupiahSymbols)
    val absText = formatter.format(abs(amount))
    return when {
        amount > 0L -> "+Rp $absText"
        amount < 0L -> "-Rp $absText"
        else -> "Rp 0"
    }
}

fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (timestampMillis <= 0L) return "Never scanned"
    val diffSec = ((nowMillis - timestampMillis) / 1_000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3_600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3_600L}h ago"
        else -> "${diffSec / 86_400L}d ago"
    }
}

fun formatDateTimeShort(timestampMillis: Long): String {
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
    return fmt.format(Date(timestampMillis))
}

fun formatTimeOnly(timestampMillis: Long): String {
    val fmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
    return fmt.format(Date(timestampMillis))
}

fun formatDayGroupHeader(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val txCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }

    val sameYear = nowCal.get(Calendar.YEAR) == txCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - txCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        else -> SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date(timestampMillis))
    }
}
