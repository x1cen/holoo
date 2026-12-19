package ir.holoonext.app.core.loan

import ir.holoonext.app.core.jalali.JalaliDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class LoanRefundSchedule(val labelFa: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
}

data class ScheduledInstallment(
    val index: Int,
    val dueEpochDay: Long,
    val amountRials: Long,
)

/**
 * Pure Kotlin loan schedule generator & exact late-fine calculator.
 * Fixes TWO Holoo 5.4 bugs:
 * 1. PaymentAccount.java used `getDayOfYear()` subtraction (broke across Esfand->Farvardin / Dec->Jan).
 * 2. DBPaymentDataService.java used `strftime('%d', ...)` (broke across month boundaries).
 */
object LoanCalculator {

    fun generateSchedule(
        principalAmountRials: Long,
        installmentAmountRials: Long,
        installmentCount: Int,
        refundType: LoanRefundSchedule,
        refundInterval: Int,
        jalaliDueDay: Int,
        startEpochDay: Long,
    ): List<ScheduledInstallment> {
        require(installmentAmountRials > 0L) { "مبلغ قسط باید بزرگ‌تر از صفر باشد" }
        require(installmentCount > 0) { "تعداد اقساط باید بزرگ‌تر از صفر باشد" }
        val interval = refundInterval.coerceAtLeast(1)

        val remainder = if (principalAmountRials > 0L) principalAmountRials % installmentAmountRials else 0L
        val effectiveCount = if (remainder > 0L && principalAmountRials > installmentAmountRials * installmentCount) {
            installmentCount + 1
        } else {
            installmentCount
        }

        val startLocal = LocalDate.ofEpochDay(startEpochDay)
        val startJalali = JalaliDate.fromLocalDate(startLocal)

        return (0 until effectiveCount).map { idx ->
            val dueEpoch = when (refundType) {
                LoanRefundSchedule.DAILY -> startLocal.plusDays((idx * interval).toLong()).toEpochDay()
                LoanRefundSchedule.WEEKLY -> startLocal.plusDays((idx * interval * 7).toLong()).toEpochDay()
                LoanRefundSchedule.MONTHLY -> {
                    val anchor = jalaliDueDay.coerceIn(1, 31)
                    if (idx == 0) {
                        val clamped = anchor.coerceAtMost(JalaliDate.lengthOfMonth(startJalali.year, startJalali.month))
                        JalaliDate(startJalali.year, startJalali.month, clamped).toEpochDay()
                    } else {
                        startJalali.plusMonthsClamped(idx * interval, anchor).toEpochDay()
                    }
                }
            }
            val amount = if (idx == effectiveCount - 1 && remainder > 0L && effectiveCount > installmentCount) {
                remainder
            } else {
                installmentAmountRials
            }
            ScheduledInstallment(index = idx + 1, dueEpochDay = dueEpoch, amountRials = amount)
        }
    }

    /** Exact overdue day count using epoch-day difference (never breaks across month/year boundaries). */
    fun calculateOverdueDays(dueEpochDay: Long, paymentEpochDay: Long): Long =
        ChronoUnit.DAYS.between(
            LocalDate.ofEpochDay(dueEpochDay),
            LocalDate.ofEpochDay(paymentEpochDay),
        ).coerceAtLeast(0L)

    fun calculateFineRials(dueEpochDay: Long, paymentEpochDay: Long, dailyFineRials: Long): Long {
        if (dailyFineRials <= 0L) return 0L
        val days = calculateOverdueDays(dueEpochDay, paymentEpochDay)
        return runCatching { Math.multiplyExact(days, dailyFineRials) }.getOrDefault(Long.MAX_VALUE)
    }
}
