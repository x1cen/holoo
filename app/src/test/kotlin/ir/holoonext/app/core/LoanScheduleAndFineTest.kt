package ir.holoonext.app.core

import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.loan.LoanCalculator
import ir.holoonext.app.core.loan.LoanRefundSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LoanScheduleAndFineTest {

    @Test
    fun monthlyScheduleClampsAcrossEsfandAndAddsRemainder() {
        val start = JalaliDate(1404, 11, 30).toEpochDay()
        val schedule = LoanCalculator.generateSchedule(
            principalAmountRials = 10_500_000L,
            installmentAmountRials = 3_000_000L,
            installmentCount = 3,
            refundType = LoanRefundSchedule.MONTHLY,
            refundInterval = 1,
            jalaliDueDay = 30,
            startEpochDay = start,
        )
        // Remainder 1,500,000 creates 4th final installment
        assertEquals(4, schedule.size)
        assertEquals(1_500_000L, schedule.last().amountRials)
        assertEquals(JalaliDate(1404, 11, 30), JalaliDate.fromEpochDay(schedule[0].dueEpochDay))
        assertEquals(JalaliDate(1404, 12, 29), JalaliDate.fromEpochDay(schedule[1].dueEpochDay)) // non-leap clamped
        assertEquals(JalaliDate(1405, 1, 30), JalaliDate.fromEpochDay(schedule[2].dueEpochDay)) // restored to anchor 30
    }

    @Test
    fun dailyAndWeeklySchedulesRespectInterval() {
        val start = LocalDate.of(2026, 3, 1).toEpochDay()
        val daily = LoanCalculator.generateSchedule(300_000L, 100_000L, 3, LoanRefundSchedule.DAILY, 10, 1, start)
        assertEquals(start + 20, daily[2].dueEpochDay)

        val weekly = LoanCalculator.generateSchedule(300_000L, 100_000L, 3, LoanRefundSchedule.WEEKLY, 2, 1, start)
        assertEquals(start + 28, weekly[2].dueEpochDay)
    }

    @Test
    fun lateFineWorksAcrossGregorianAndJalaliYearBoundaries() {
        // Fixes Holoo 5.4's getDayOfYear() and strftime('%d') bugs!
        val dec30 = LocalDate.of(2026, 12, 30).toEpochDay()
        val jan03 = LocalDate.of(2027, 1, 3).toEpochDay()
        assertEquals(4L, LoanCalculator.calculateOverdueDays(dec30, jan03))
        assertEquals(400_000L, LoanCalculator.calculateFineRials(dec30, jan03, 100_000L))

        val esfand28 = JalaliDate(1404, 12, 28).toEpochDay()
        val farvardin05 = JalaliDate(1405, 1, 5).toEpochDay()
        assertEquals(6L, LoanCalculator.calculateOverdueDays(esfand28, farvardin05))
        assertEquals(300_000L, LoanCalculator.calculateFineRials(esfand28, farvardin05, 50_000L))

        // Early payment -> 0 fine
        assertEquals(0L, LoanCalculator.calculateFineRials(jan03, dec30, 100_000L))
    }
}
