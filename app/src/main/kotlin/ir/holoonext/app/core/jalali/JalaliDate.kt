package ir.holoonext.app.core.jalali

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure-Kotlin lossless Jalali (Solar Hijri / Shamsi) calendar date.
 * Uses the standard 33-year Birashk/Iranian leap-year algorithm,
 * accurate across 1980–2050+ with zero external dependencies.
 */
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<JalaliDate> {

    init {
        require(month in 1..12) { "Invalid Jalali month: $month" }
        val maxDay = lengthOfMonth(year, month)
        require(day in 1..maxDay) { "Invalid Jalali day: $year/$month/$day (max $maxDay)" }
    }

    val monthName: String get() = MONTH_NAMES[month - 1]

    val isLeapYear: Boolean get() = isJalaliLeapYear(year)

    fun toLocalDate(): LocalDate {
        val jy = year - 979
        val jm = month - 1
        val jd = day - 1

        var jDayNo = 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4
        for (i in 0 until jm) {
            jDayNo += JALALI_DAYS_IN_MONTH[i]
        }
        jDayNo += jd

        var gDayNo = jDayNo + 79
        var gy = 1600 + 400 * (gDayNo / 146097)
        gDayNo %= 146097

        var leap = true
        if (gDayNo >= 36525) {
            gDayNo--
            gy += 100 * (gDayNo / 36524)
            gDayNo %= 36524
            if (gDayNo >= 365) gDayNo++ else leap = false
        }

        gy += 4 * (gDayNo / 1461)
        gDayNo %= 1461
        if (gDayNo >= 366) {
            leap = false
            gDayNo--
            gy += gDayNo / 365
            gDayNo %= 365
        }

        var gm = 0
        while (gm < 12) {
            val dim = GREGORIAN_DAYS_IN_MONTH[gm] + if (gm == 1 && leap) 1 else 0
            if (gDayNo < dim) break
            gDayNo -= dim
            gm++
        }
        return LocalDate.of(gy, gm + 1, gDayNo + 1)
    }

    fun toEpochDay(): Long = toLocalDate().toEpochDay()

    /**
     * Adds [months] months, clamping day to [anchorDay] or the target month's length.
     * Handles Esfand 29/30 and 31-day -> 30-day transitions cleanly for loan schedules.
     */
    fun plusMonthsClamped(months: Int, anchorDay: Int = day): JalaliDate {
        val totalMonths = (year * 12) + (month - 1) + months
        val targetYear = Math.floorDiv(totalMonths, 12)
        val targetMonth = Math.floorMod(totalMonths, 12) + 1
        val targetDay = anchorDay.coerceIn(1, lengthOfMonth(targetYear, targetMonth))
        return JalaliDate(targetYear, targetMonth, targetDay)
    }

    fun startOfMonth(): JalaliDate = JalaliDate(year, month, 1)

    fun endOfMonth(): JalaliDate = JalaliDate(year, month, lengthOfMonth(year, month))

    fun startOfYear(): JalaliDate = JalaliDate(year, 1, 1)

    fun endOfYear(): JalaliDate = JalaliDate(year, 12, lengthOfMonth(year, 12))

    fun dayOfWeekPersian(): String = when (toLocalDate().dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یکشنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنجشنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    fun formatNumeric(persianDigits: Boolean = true): String {
        val raw = "%04d/%02d/%02d".format(year, month, day)
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    fun formatShort(persianDigits: Boolean = true): String {
        val raw = "$day $monthName"
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    fun formatLong(persianDigits: Boolean = true): String {
        val raw = "$day $monthName $year"
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    fun formatMonthYear(persianDigits: Boolean = true): String {
        val raw = "$monthName $year"
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    fun formatFullWithWeekday(persianDigits: Boolean = true): String {
        val raw = "${dayOfWeekPersian()}، $day $monthName $year"
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    fun formatRelative(today: LocalDate = LocalDate.now(), persianDigits: Boolean = true): String {
        val diff = ChronoUnit.DAYS.between(today, toLocalDate())
        val raw = when {
            diff == 0L -> "امروز"
            diff == -1L -> "دیروز"
            diff == 1L -> "فردا"
            diff in 2L..30L -> "$diff روز دیگر"
            diff in -30L..-2L -> "${-diff} روز پیش"
            else -> formatLong(persianDigits = false)
        }
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    fun formatDueRelative(today: LocalDate = LocalDate.now(), persianDigits: Boolean = true): String {
        val diff = ChronoUnit.DAYS.between(today, toLocalDate())
        val raw = when {
            diff == 0L -> "سررسید امروز"
            diff == 1L -> "سررسید فردا"
            diff > 1L -> "$diff روز مانده"
            else -> "${-diff} روز تأخیر"
        }
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)

    companion object {
        val MONTH_NAMES = listOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
        )

        val WEEKDAY_HEADERS = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

        private val GREGORIAN_DAYS_IN_MONTH = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        private val JALALI_DAYS_IN_MONTH = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)

        fun isGregorianLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        /**
         * 33-year cycle approximation used across Iran (matches 1375..1470 exactly including 1399, 1403, 1408).
         */
        fun isJalaliLeapYear(year: Int): Boolean {
            val breaks = intArrayOf(-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178)
            var jp = breaks[0]
            var jump = 0
            for (i in 1 until breaks.size) {
                val jm = breaks[i]
                jump = jm - jp
                if (year < jm) break
                jp = jm
            }
            var n = year - jp
            if (jump - n < 6) {
                n = n - jump + ((jump + 4) / 33) * 33
            }
            var leapJ = (((n + 1) % 33) - 1) % 4
            if (leapJ == -1) leapJ = 4
            return leapJ == 0
        }

        fun lengthOfMonth(year: Int, month: Int): Int {
            require(month in 1..12) { "Invalid Jalali month: $month" }
            return when {
                month <= 6 -> 31
                month <= 11 -> 30
                isJalaliLeapYear(year) -> 30
                else -> 29
            }
        }

        /** Column index in a Saturday-first Persian calendar grid (Saturday=0 .. Friday=6). */
        fun persianWeekdayIndex(date: LocalDate): Int = when (date.dayOfWeek) {
            DayOfWeek.SATURDAY -> 0
            DayOfWeek.SUNDAY -> 1
            DayOfWeek.MONDAY -> 2
            DayOfWeek.TUESDAY -> 3
            DayOfWeek.WEDNESDAY -> 4
            DayOfWeek.THURSDAY -> 5
            DayOfWeek.FRIDAY -> 6
        }

        fun fromLocalDate(date: LocalDate): JalaliDate {
            val gy = date.year - 1600
            val gm = date.monthValue - 1
            val gd = date.dayOfMonth - 1

            var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
            for (i in 0 until gm) {
                gDayNo += GREGORIAN_DAYS_IN_MONTH[i]
            }
            if (gm > 1 && isGregorianLeapYear(date.year)) {
                gDayNo++
            }
            gDayNo += gd

            var jDayNo = gDayNo - 79
            val jNp = jDayNo / 12053
            jDayNo %= 12053

            var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
            jDayNo %= 1461
            if (jDayNo >= 366) {
                jy += (jDayNo - 1) / 365
                jDayNo = (jDayNo - 1) % 365
            }

            var jm = 0
            while (jm < 11 && jDayNo >= JALALI_DAYS_IN_MONTH[jm]) {
                jDayNo -= JALALI_DAYS_IN_MONTH[jm]
                jm++
            }
            return JalaliDate(jy, jm + 1, jDayNo + 1)
        }

        fun fromEpochDay(epochDay: Long): JalaliDate = fromLocalDate(LocalDate.ofEpochDay(epochDay))

        fun today(): JalaliDate = fromLocalDate(LocalDate.now())

        fun parseOrNull(text: String): JalaliDate? {
            val normalized = normalizeDigitsToLatin(text.trim()).replace("-", "/")
            val parts = normalized.split("/")
            if (parts.size != 3) return null
            val rawY = parts[0].toIntOrNull() ?: return null
            val y = when {
                rawY in 0..99 -> 1400 + rawY
                rawY in 1300..1500 -> rawY
                else -> return null
            }
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return runCatching { JalaliDate(y, m, d) }.getOrNull()
        }

        fun toPersianDigits(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input) {
                sb.append(
                    when (ch) {
                        in '0'..'9' -> ('۰'.code + (ch - '0')).toChar()
                        in '٠'..'٩' -> ('۰'.code + (ch - '٠')).toChar()
                        else -> ch
                    }
                )
            }
            return sb.toString()
        }

        fun normalizeDigitsToLatin(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input) {
                sb.append(
                    when (ch) {
                        in '۰'..'۹' -> ('0'.code + (ch - '۰')).toChar()
                        in '٠'..'٩' -> ('0'.code + (ch - '٠')).toChar()
                        else -> ch
                    }
                )
            }
            return sb.toString()
        }
    }
}

enum class PeriodType(val labelFa: String) {
    DAY("روزانه"),
    WEEK("هفتگی"),
    MONTH("ماهانه"),
    YEAR("سالانه"),
    ALL("همه زمان‌ها"),
    CUSTOM("دلخواه"),
}

data class EpochDayRange(
    val startEpochDay: Long,
    val endEpochDay: Long,
    val label: String,
) {
    companion object {
        fun forJalaliMonth(year: Int, month: Int): EpochDayRange {
            val start = JalaliDate(year, month, 1)
            val end = start.endOfMonth()
            return EpochDayRange(start.toEpochDay(), end.toEpochDay(), start.formatMonthYear())
        }

        fun forJalaliYear(year: Int): EpochDayRange {
            val start = JalaliDate(year, 1, 1)
            val end = start.endOfYear()
            return EpochDayRange(
                start.toEpochDay(),
                end.toEpochDay(),
                "سال ${JalaliDate.toPersianDigits(year.toString())}"
            )
        }

        fun forDay(day: JalaliDate): EpochDayRange =
            EpochDayRange(day.toEpochDay(), day.toEpochDay(), day.formatLong())

        fun forWeekContaining(day: JalaliDate): EpochDayRange {
            val local = day.toLocalDate()
            val offset = JalaliDate.persianWeekdayIndex(local).toLong()
            val start = local.minusDays(offset)
            val end = start.plusDays(6)
            return EpochDayRange(
                start.toEpochDay(),
                end.toEpochDay(),
                "${JalaliDate.fromLocalDate(start).formatShort()} تا ${JalaliDate.fromLocalDate(end).formatShort()}"
            )
        }

        fun allTime(): EpochDayRange =
            EpochDayRange(0L, LocalDate.of(2100, 1, 1).toEpochDay(), "همه زمان‌ها")
    }
}
