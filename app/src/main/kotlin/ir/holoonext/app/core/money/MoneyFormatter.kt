package ir.holoonext.app.core.money

import ir.holoonext.app.core.jalali.JalaliDate
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class CurrencyUnit(val labelFa: String, val factorFromRial: Long) {
    TOMAN("تومان", 10L),
    RIAL("ریال", 1L),
}

/**
 * Lossless integer-Rial currency formatter & converter.
 * Internal DB storage is ALWAYS Long Rials — toggling between Toman and Rial
 * never mutates or rounds stored database values.
 */
object MoneyFormatter {
    private val englishSymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun rialsToDisplayAmount(rials: Long, unit: CurrencyUnit): Long =
        rials / unit.factorFromRial

    fun displayAmountToRials(amount: Long, unit: CurrencyUnit): Long =
        Math.multiplyExact(amount, unit.factorFromRial)

    fun formatAmount(
        rials: Long,
        unit: CurrencyUnit = CurrencyUnit.TOMAN,
        persianDigits: Boolean = true,
        showUnit: Boolean = true,
        showSign: Boolean = false,
        masked: Boolean = false,
    ): String {
        if (masked) {
            return if (showUnit) "•••••• ${unit.labelFa}" else "••••••"
        }
        val displayVal = rialsToDisplayAmount(rials, unit)
        val absVal = abs(displayVal)
        val grouped = DecimalFormat("#,###", englishSymbols).format(absVal)
        val digits = if (persianDigits) JalaliDate.toPersianDigits(grouped) else grouped
        val sign = when {
            displayVal < 0 -> "−"
            showSign && displayVal > 0 -> "+"
            else -> ""
        }
        return if (showUnit) "$sign$digits ${unit.labelFa}" else "$sign$digits"
    }

    fun formatPlainNumber(value: Long, persianDigits: Boolean = true): String {
        val grouped = DecimalFormat("#,###", englishSymbols).format(abs(value))
        val sign = if (value < 0) "−" else ""
        val out = "$sign$grouped"
        return if (persianDigits) JalaliDate.toPersianDigits(out) else out
    }

    fun formatCompact(
        rials: Long,
        unit: CurrencyUnit = CurrencyUnit.TOMAN,
        persianDigits: Boolean = true,
    ): String {
        val v = rialsToDisplayAmount(rials, unit)
        val absV = abs(v)
        val sign = if (v < 0) "−" else ""
        val text = when {
            absV >= 1_000_000_000L -> {
                val d = absV / 1_000_000_000.0
                "${trimDecimal(d)} م.م"
            }
            absV >= 1_000_000L -> {
                val d = absV / 1_000_000.0
                "${trimDecimal(d)} م"
            }
            absV >= 1_000L -> {
                val d = absV / 1_000.0
                "${trimDecimal(d)} ه"
            }
            else -> absV.toString()
        }
        val out = "$sign$text"
        return if (persianDigits) JalaliDate.toPersianDigits(out) else out
    }

    private fun trimDecimal(value: Double): String {
        val s = String.format(Locale.US, "%.1f", value)
        return s.removeSuffix(".0")
    }

    /** Shows the opposite currency live during entry to prevent missing/extra-zero typos. */
    fun dualPreview(inputDisplayAmount: Long, activeUnit: CurrencyUnit, persianDigits: Boolean = true): String {
        val rials = runCatching { displayAmountToRials(inputDisplayAmount, activeUnit) }.getOrNull() ?: return ""
        val altUnit = if (activeUnit == CurrencyUnit.TOMAN) CurrencyUnit.RIAL else CurrencyUnit.TOMAN
        return "معادل ${formatAmount(rials, altUnit, persianDigits, showUnit = true)}"
    }

    /** Converts an integer amount into clear Persian words (e.g. دوازده میلیون و پانصد هزار تومان). */
    fun toPersianWords(rials: Long, unit: CurrencyUnit = CurrencyUnit.TOMAN): String {
        val value = rialsToDisplayAmount(rials, unit)
        if (value == 0L) return "صفر ${unit.labelFa}"
        val prefix = if (value < 0) "منفی " else ""
        return "$prefix${numberToWordsInternal(abs(value))} ${unit.labelFa}"
    }

    private val ONES = arrayOf(
        "", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه",
        "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده"
    )
    private val TENS = arrayOf("", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود")
    private val HUNDREDS = arrayOf("", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد")
    private val SCALES = arrayOf("", "هزار", "میلیون", "میلیارد", "تریلیون")

    private fun numberToWordsInternal(num: Long): String {
        if (num == 0L) return "صفر"
        var n = num
        val parts = mutableListOf<String>()
        var scaleIdx = 0
        while (n > 0 && scaleIdx < SCALES.size) {
            val chunk = (n % 1000L).toInt()
            if (chunk > 0) {
                val words = threeDigitToWords(chunk)
                val scale = SCALES[scaleIdx]
                parts.add(if (scale.isEmpty()) words else "$words $scale")
            }
            n /= 1000L
            scaleIdx++
        }
        return parts.reversed().joinToString(" و ")
    }

    private fun threeDigitToWords(num: Int): String {
        val h = num / 100
        val rem = num % 100
        val parts = mutableListOf<String>()
        if (h > 0) parts.add(HUNDREDS[h])
        when {
            rem in 1..19 -> parts.add(ONES[rem])
            rem >= 20 -> {
                parts.add(TENS[rem / 10])
                if (rem % 10 > 0) parts.add(ONES[rem % 10])
            }
        }
        return parts.joinToString(" و ")
    }

    fun parseDigitsOnly(input: String): Long? {
        val clean = JalaliDate.normalizeDigitsToLatin(input)
            .filter { it in '0'..'9' }
        if (clean.isEmpty()) return null
        return clean.toLongOrNull()
    }
}
