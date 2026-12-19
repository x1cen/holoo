package ir.holoonext.app.core

import ir.holoonext.app.core.jalali.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliDateTest {

    @Test
    fun roundTripAcrossSeventyYears() {
        var cur = LocalDate.of(1980, 1, 1)
        val end = LocalDate.of(2050, 12, 31)
        while (!cur.isAfter(end)) {
            val j = JalaliDate.fromLocalDate(cur)
            val back = j.toLocalDate()
            assertEquals("Round-trip failed for $cur -> $j -> $back", cur, back)
            cur = cur.plusDays(1)
        }
    }

    @Test
    fun knownGregorianAnchors() {
        assertEquals(JalaliDate(1403, 1, 1), JalaliDate.fromLocalDate(LocalDate.of(2024, 3, 20)))
        assertEquals(JalaliDate(1404, 1, 1), JalaliDate.fromLocalDate(LocalDate.of(2025, 3, 21)))
        assertEquals(JalaliDate(1405, 9, 28), JalaliDate.fromLocalDate(LocalDate.of(2026, 12, 19)))
    }

    @Test
    fun leapYearsAndMonthLengths() {
        assertTrue(JalaliDate.isJalaliLeapYear(1399))
        assertTrue(JalaliDate.isJalaliLeapYear(1403))
        assertFalse(JalaliDate.isJalaliLeapYear(1404))
        assertFalse(JalaliDate.isJalaliLeapYear(1405))
        assertTrue(JalaliDate.isJalaliLeapYear(1408))
        assertEquals(30, JalaliDate.lengthOfMonth(1403, 12))
        assertEquals(29, JalaliDate.lengthOfMonth(1404, 12))
        assertEquals(31, JalaliDate.lengthOfMonth(1404, 6))
        assertEquals(30, JalaliDate.lengthOfMonth(1404, 7))
    }

    @Test
    fun plusMonthsClampsAnchorDay() {
        val shahrivar31 = JalaliDate(1404, 6, 31)
        assertEquals(JalaliDate(1404, 7, 30), shahrivar31.plusMonthsClamped(1, 31))
        assertEquals(JalaliDate(1404, 12, 29), shahrivar31.plusMonthsClamped(6, 31))
        assertEquals(JalaliDate(1405, 1, 31), shahrivar31.plusMonthsClamped(7, 31))
        val leapEsfand = JalaliDate(1403, 12, 30)
        assertEquals(JalaliDate(1404, 12, 29), leapEsfand.plusMonthsClamped(12, 30))
    }

    @Test
    fun parseAndFormatPersianDigits() {
        val parsed = JalaliDate.parseOrNull("۱۴۰۵/۰۹/۲۸")
        assertNotNull(parsed)
        assertEquals("۱۴۰۵/۰۹/۲۸", parsed!!.formatNumeric(persianDigits = true))
        assertEquals("۲۸ آذر ۱۴۰۵", parsed.formatLong(persianDigits = true))
    }
}
