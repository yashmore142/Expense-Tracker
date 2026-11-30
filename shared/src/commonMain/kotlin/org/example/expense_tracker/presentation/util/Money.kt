package org.example.expense_tracker.presentation.util

import androidx.compose.runtime.compositionLocalOf
import org.example.expense_tracker.domain.model.Currency
import kotlin.math.abs

val LocalCurrency = compositionLocalOf { Currency.INR }

object Money {

    /**
     * Formats minor units, e.g. 123456 → "₹1,234.56", 500000 → "₹5,000".
     * INR uses Indian digit grouping (1,00,000).
     */
    fun format(minor: Long, currency: Currency, showSign: Boolean = false, compact: Boolean = false): String {
        val sign = when {
            minor < 0 -> "-"
            showSign && minor > 0 -> "+"
            else -> ""
        }
        val absolute = abs(minor)
        if (compact && absolute >= 100_000_00) return sign + currency.symbol + compactUnits(absolute, currency)

        val whole = absolute / 100
        val fraction = (absolute % 100).toInt()
        val grouped = group(whole.toString(), currency == Currency.INR)
        val decimals = if (fraction == 0) "" else "." + fraction.toString().padStart(2, '0')
        return "$sign${currency.symbol}$grouped$decimals"
    }

    /** Short format for chart axes: 1.2K, 3.4L, 5.6M */
    fun short(minor: Long, currency: Currency): String {
        val whole = abs(minor) / 100.0
        val text = when {
            currency == Currency.INR && whole >= 1_00_00_000 -> trim(whole / 1_00_00_000) + "Cr"
            currency == Currency.INR && whole >= 1_00_000 -> trim(whole / 1_00_000) + "L"
            whole >= 1_000_000 -> trim(whole / 1_000_000) + "M"
            whole >= 1_000 -> trim(whole / 1_000) + "K"
            else -> whole.toLong().toString()
        }
        return currency.symbol + text
    }

    private fun compactUnits(absMinor: Long, currency: Currency) = short(absMinor, currency).removePrefix(currency.symbol)

    private fun trim(value: Double): String {
        val rounded = (value * 10).toLong() / 10.0
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }

    private fun group(digits: String, indian: Boolean): String {
        if (digits.length <= 3) return digits
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val size = if (indian) 2 else 3
        val chunks = rest.reversed().chunked(size).map { it.reversed() }.reversed()
        return chunks.joinToString(",") + "," + last3
    }

    /** Keeps only digits and a single dot with at most 2 decimals. */
    fun sanitizeInput(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
        val dot = filtered.indexOf('.')
        val cleaned = if (dot == -1) filtered else
            filtered.substring(0, dot + 1) + filtered.substring(dot + 1).replace(".", "").take(2)
        val trimmed = cleaned.trimStart('0').let { if (it.isEmpty() || it.startsWith('.')) "0$it" else it }
        return if (cleaned.isEmpty()) "" else trimmed.take(12)
    }

    /** "12.5" → 1250 (minor units); invalid → 0 */
    fun parseToMinor(input: String): Long {
        if (input.isBlank()) return 0
        val parts = input.split('.')
        val whole = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return 0
        val fraction = parts.getOrNull(1)?.padEnd(2, '0')?.take(2)?.toLongOrNull() ?: 0
        return whole * 100 + fraction
    }

    /** 1250 → "12.5" for pre-filling an input. */
    fun toInput(minor: Long): String {
        if (minor <= 0) return ""
        val whole = minor / 100
        val fraction = minor % 100
        return when {
            fraction == 0L -> whole.toString()
            fraction % 10 == 0L -> "$whole.${fraction / 10}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }
}
