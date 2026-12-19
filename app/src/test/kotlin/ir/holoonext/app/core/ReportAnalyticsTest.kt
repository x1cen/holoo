package ir.holoonext.app.core

import ir.holoonext.app.core.jalali.EpochDayRange
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CategoryType
import ir.holoonext.app.data.local.entity.CheckEntity
import ir.holoonext.app.data.local.entity.CheckStatus
import ir.holoonext.app.data.local.entity.CheckType
import ir.holoonext.app.data.local.entity.PersonEntity
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionSourceType
import ir.holoonext.app.data.local.entity.TransactionType
import ir.holoonext.app.data.repository.ReportAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportAnalyticsTest {

    @Test
    fun openingBalancesAndTransfersAffectAccountsButNotPeriodTotals() {
        val acc1 = AccountEntity(id = 1L, title = "ملت", openingBalanceRials = 10_000_000L)
        val acc2 = AccountEntity(id = 2L, title = "بلوبانک", openingBalanceRials = 0L)
        val day = JalaliDate(1405, 9, 28).toEpochDay()
        val txs = listOf(
            TransactionEntity(id = 1L, type = TransactionType.INCOME, sourceType = TransactionSourceType.OPENING, accountId = 2L, amountRials = 5_000_000L, dateEpochDay = day),
            TransactionEntity(id = 2L, type = TransactionType.TRANSFER_OUT, sourceType = TransactionSourceType.TRANSFER, accountId = 1L, amountRials = 3_000_000L, dateEpochDay = day),
            TransactionEntity(id = 3L, type = TransactionType.TRANSFER_IN, sourceType = TransactionSourceType.TRANSFER, accountId = 2L, amountRials = 3_000_000L, dateEpochDay = day),
            TransactionEntity(id = 4L, type = TransactionType.INCOME, sourceType = TransactionSourceType.MANUAL, accountId = 1L, amountRials = 20_000_000L, dateEpochDay = day),
            TransactionEntity(id = 5L, type = TransactionType.EXPENSE, sourceType = TransactionSourceType.MANUAL, accountId = 2L, amountRials = 2_000_000L, dateEpochDay = day),
        )

        val balances = ReportAnalytics.computeAccountBalances(listOf(acc1, acc2), txs).associate { it.account.id to it.balanceRials }
        assertEquals(27_000_000L, balances[1L])
        assertEquals(6_000_000L, balances[2L])

        val (income, expense) = ReportAnalytics.computePeriodTotals(txs, EpochDayRange.forJalaliMonth(1405, 9))
        assertEquals(20_000_000L, income)
        assertEquals(2_000_000L, expense)
    }

    @Test
    fun coverageWarningFiresWhenPayableChecksExceedBalance() {
        val acc = AccountEntity(id = 1L, title = "حساب جاری", openingBalanceRials = 4_000_000L)
        val balances = ReportAnalytics.computeAccountBalances(listOf(acc), emptyList())
        val today = JalaliDate(1405, 9, 28).toEpochDay()
        val checks = listOf(
            CheckEntity(
                id = 10L,
                checkType = CheckType.PAYABLE,
                accountId = 1L,
                payeeName = "فروشگاه",
                amountRials = 7_500_000L,
                issueEpochDay = today - 5,
                dueEpochDay = today + 3,
                status = CheckStatus.PENDING,
            ),
            // Outside 14-day horizon -> ignored
            CheckEntity(
                id = 11L,
                checkType = CheckType.PAYABLE,
                accountId = 1L,
                payeeName = "اجاره",
                amountRials = 50_000_000L,
                issueEpochDay = today - 5,
                dueEpochDay = today + 30,
                status = CheckStatus.PENDING,
            ),
        )
        val warnings = ReportAnalytics.computeCoverageWarnings(balances, checks, todayEpoch = today, horizonDays = 14L)
        assertEquals(1, warnings.size)
        assertEquals(3_500_000L, warnings[0].deficitRials)
    }

    @Test
    fun safeToSpendDailyUsesRemainingDaysInJalaliMonth() {
        // Azar 1405 has 30 days; on day 21 there are 10 days remaining inclusive (21..30)
        val day21 = JalaliDate(1405, 9, 21)
        val daily = ReportAnalytics.computeSafeToSpendDaily(
            monthIncomeRials = 30_000_000L,
            monthSpentRials = 10_000_000L,
            upcomingOutflowRials = 5_000_000L,
            totalBudgetRials = 0L,
            today = day21,
        )
        assertEquals(1_500_000L, daily)
        // Budget overrides income when configured
        val dailyWithBudget = ReportAnalytics.computeSafeToSpendDaily(
            monthIncomeRials = 30_000_000L,
            monthSpentRials = 10_000_000L,
            upcomingOutflowRials = 5_000_000L,
            totalBudgetRials = 25_000_000L,
            today = day21,
        )
        assertEquals(1_000_000L, dailyWithBudget)
    }

    @Test
    fun categoryBreakdownRollsChildrenIntoParent() {
        val parent = CategoryEntity(id = 1L, title = "غذا", parentId = null, type = CategoryType.EXPENSE, colorHex = "#E11D48")
        val child1 = CategoryEntity(id = 2L, title = "رستوران", parentId = 1L, type = CategoryType.EXPENSE)
        val child2 = CategoryEntity(id = 3L, title = "کافی‌شاپ", parentId = 1L, type = CategoryType.EXPENSE)
        val day = JalaliDate(1405, 9, 10).toEpochDay()
        val txs = listOf(
            TransactionEntity(id = 1L, type = TransactionType.EXPENSE, accountId = 1L, categoryId = 2L, amountRials = 300_000L, dateEpochDay = day),
            TransactionEntity(id = 2L, type = TransactionType.EXPENSE, accountId = 1L, categoryId = 3L, amountRials = 200_000L, dateEpochDay = day),
        )
        val breakdown = ReportAnalytics.computeCategoryBreakdown(
            txs,
            listOf(parent, child1, child2),
            EpochDayRange.forJalaliMonth(1405, 9),
            isExpense = true,
        )
        assertEquals(1, breakdown.size)
        assertEquals("غذا", breakdown[0].title)
        assertEquals(500_000L, breakdown[0].amountRials)
        assertTrue(breakdown[0].shareFraction >= 0.99f)
    }

    @Test
    fun personDebtZeroesOutAfterSettlement() {
        val person = PersonEntity(id = 7L, name = "علی رضایی")
        val day = JalaliDate(1405, 9, 15).toEpochDay()
        val beforeSettle = listOf(
            TransactionEntity(id = 1L, type = TransactionType.EXPENSE, accountId = 1L, personId = 7L, amountRials = 1_200_000L, dateEpochDay = day),
            TransactionEntity(id = 2L, type = TransactionType.INCOME, accountId = 1L, personId = 7L, amountRials = 200_000L, dateEpochDay = day),
        )
        val balBefore = ReportAnalytics.computePersonBalances(listOf(person), beforeSettle).single()
        assertEquals(1_000_000L, balBefore.netRials) // Ali owes user 1,000,000 Rials

        val afterSettle = beforeSettle + TransactionEntity(
            id = 3L,
            type = TransactionType.INCOME,
            sourceType = TransactionSourceType.DEBT_SETTLE,
            accountId = 1L,
            personId = 7L,
            amountRials = 1_000_000L,
            dateEpochDay = day + 1,
        )
        val balAfter = ReportAnalytics.computePersonBalances(listOf(person), afterSettle).single()
        assertEquals(0L, balAfter.netRials)
    }
}
