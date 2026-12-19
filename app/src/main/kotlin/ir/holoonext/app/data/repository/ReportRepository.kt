package ir.holoonext.app.data.repository

import ir.holoonext.app.core.jalali.EpochDayRange
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.BudgetEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CheckEntity
import ir.holoonext.app.data.local.entity.CheckStatus
import ir.holoonext.app.data.local.entity.CheckType
import ir.holoonext.app.data.local.entity.LoanEntity
import ir.holoonext.app.data.local.entity.LoanInstallmentEntity
import ir.holoonext.app.data.local.entity.LoanType
import ir.holoonext.app.data.local.entity.PersonEntity
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionSourceType
import ir.holoonext.app.data.local.entity.TransactionType
import java.time.LocalDate

data class AccountBalance(
    val account: AccountEntity,
    val balanceRials: Long,
)

data class UpcomingCommitment(
    val id: Long,
    val title: String,
    val subtitle: String,
    val amountRials: Long,
    val dueEpochDay: Long,
    val isOutflow: Boolean,
    val isCheck: Boolean,
    val isOverdue: Boolean,
    val accountId: Long?,
)

data class CoverageWarning(
    val accountTitle: String,
    val currentBalanceRials: Long,
    val upcomingOutflowRials: Long,
    val deficitRials: Long,
)

data class CategoryBreakdownItem(
    val categoryId: Long?,
    val title: String,
    val colorHex: String,
    val amountRials: Long,
    val shareFraction: Float,
)

data class MonthlyCashflowPoint(
    val label: String,
    val year: Int,
    val month: Int,
    val incomeRials: Long,
    val expenseRials: Long,
)

data class BudgetProgress(
    val budget: BudgetEntity,
    val categoryTitle: String,
    val colorHex: String,
    val spentRials: Long,
    val ratio: Float,
    val isWarning: Boolean,
    val isExceeded: Boolean,
)

data class PersonBalance(
    val person: PersonEntity,
    val netRials: Long, // >0: they owe user; <0: user owes them
    val txCount: Int,
)

/**
 * Pure aggregation functions computed reactively from Room Flows.
 * Opening balances & internal transfers are excluded from Income/Expense totals.
 */
object ReportAnalytics {

    fun computeAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
    ): List<AccountBalance> {
        val deltaMap = mutableMapOf<Long, Long>()
        for (tx in transactions) {
            val delta = when (tx.type) {
                TransactionType.INCOME, TransactionType.TRANSFER_IN -> tx.amountRials
                TransactionType.EXPENSE, TransactionType.TRANSFER_OUT -> -tx.amountRials
            }
            deltaMap[tx.accountId] = (deltaMap[tx.accountId] ?: 0L) + delta
        }
        return accounts.map { acc ->
            AccountBalance(acc, acc.openingBalanceRials + (deltaMap[acc.id] ?: 0L))
        }
    }

    fun isReportableIncome(tx: TransactionEntity): Boolean =
        tx.type == TransactionType.INCOME &&
            tx.sourceType != TransactionSourceType.OPENING &&
            tx.sourceType != TransactionSourceType.TRANSFER

    fun isReportableExpense(tx: TransactionEntity): Boolean =
        tx.type == TransactionType.EXPENSE &&
            tx.sourceType != TransactionSourceType.TRANSFER

    fun computePeriodTotals(
        transactions: List<TransactionEntity>,
        range: EpochDayRange,
    ): Pair<Long, Long> {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.dateEpochDay !in range.startEpochDay..range.endEpochDay) continue
            if (isReportableIncome(tx)) income += tx.amountRials
            if (isReportableExpense(tx)) expense += tx.amountRials
        }
        return income to expense
    }

    fun computeUpcomingCommitments(
        checks: List<CheckEntity>,
        loans: List<LoanEntity>,
        installments: List<LoanInstallmentEntity>,
        todayEpoch: Long = LocalDate.now().toEpochDay(),
        horizonDays: Long = 14L,
    ): List<UpcomingCommitment> {
        val loanById = loans.associateBy { it.id }
        val maxDay = todayEpoch + horizonDays
        val list = mutableListOf<UpcomingCommitment>()

        checks.filter { it.status == CheckStatus.PENDING && it.dueEpochDay <= maxDay }
            .forEach { c ->
                list.add(
                    UpcomingCommitment(
                        id = c.id,
                        title = "${c.checkType.labelFa}: ${c.payeeName}",
                        subtitle = c.serialNumber.ifBlank { "چک ثبت‌شده" },
                        amountRials = c.amountRials,
                        dueEpochDay = c.dueEpochDay,
                        isOutflow = c.checkType == CheckType.PAYABLE,
                        isCheck = true,
                        isOverdue = c.dueEpochDay < todayEpoch,
                        accountId = c.accountId,
                    )
                )
            }

        installments.filter { !it.isPaid && it.dueEpochDay <= maxDay }
            .forEach { inst ->
                val loan = loanById[inst.loanId] ?: return@forEach
                list.add(
                    UpcomingCommitment(
                        id = inst.id,
                        title = "قسط ${JalaliDate.toPersianDigits(inst.installmentIndex.toString())} — ${loan.title}",
                        subtitle = loan.loanType.labelFa,
                        amountRials = inst.amountRials,
                        dueEpochDay = inst.dueEpochDay,
                        isOutflow = loan.loanType == LoanType.PERSONAL_EXPENSE,
                        isCheck = false,
                        isOverdue = inst.dueEpochDay < todayEpoch,
                        accountId = inst.accountId,
                    )
                )
            }

        return list.sortedBy { it.dueEpochDay }
    }

    fun computeCoverageWarnings(
        balances: List<AccountBalance>,
        checks: List<CheckEntity>,
        todayEpoch: Long = LocalDate.now().toEpochDay(),
        horizonDays: Long = 14L,
    ): List<CoverageWarning> {
        val upcomingByAcc = checks
            .filter {
                it.status == CheckStatus.PENDING &&
                    it.checkType == CheckType.PAYABLE &&
                    it.dueEpochDay <= todayEpoch + horizonDays
            }
            .groupBy { it.accountId }
            .mapValues { (_, list) -> list.sumOf { it.amountRials } }

        return balances.mapNotNull { ab ->
            val outflow = upcomingByAcc[ab.account.id] ?: 0L
            if (outflow > 0L && ab.balanceRials < outflow) {
                CoverageWarning(
                    accountTitle = ab.account.title,
                    currentBalanceRials = ab.balanceRials,
                    upcomingOutflowRials = outflow,
                    deficitRials = outflow - ab.balanceRials,
                )
            } else null
        }
    }

    fun computeSafeToSpendDaily(
        monthIncomeRials: Long,
        monthSpentRials: Long,
        upcomingOutflowRials: Long,
        totalBudgetRials: Long,
        today: JalaliDate = JalaliDate.today(),
    ): Long {
        val ceiling = if (totalBudgetRials > 0L) totalBudgetRials else monthIncomeRials
        if (ceiling <= 0L) return 0L
        val remainingDays = (JalaliDate.lengthOfMonth(today.year, today.month) - today.day + 1).coerceAtLeast(1)
        val freePool = ceiling - monthSpentRials - upcomingOutflowRials
        return if (freePool > 0L) freePool / remainingDays else 0L
    }

    fun computeCategoryBreakdown(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        range: EpochDayRange,
        isExpense: Boolean,
    ): List<CategoryBreakdownItem> {
        val catById = categories.associateBy { it.id }
        // Roll child categories into their parent for clean top-level charts
        val totals = mutableMapOf<Long?, Long>()
        for (tx in transactions) {
            if (tx.dateEpochDay !in range.startEpochDay..range.endEpochDay) continue
            val match = if (isExpense) isReportableExpense(tx) else isReportableIncome(tx)
            if (!match) continue
            val cat = tx.categoryId?.let { catById[it] }
            val groupId = cat?.parentId ?: cat?.id
            totals[groupId] = (totals[groupId] ?: 0L) + tx.amountRials
        }
        val grandTotal = totals.values.sum().coerceAtLeast(1L)
        return totals.entries
            .sortedByDescending { it.value }
            .map { (gid, amt) ->
                val cat = gid?.let { catById[it] }
                CategoryBreakdownItem(
                    categoryId = gid,
                    title = cat?.title ?: "دسته‌بندی‌نشده",
                    colorHex = cat?.colorHex ?: "#64748B",
                    amountRials = amt,
                    shareFraction = (amt.toFloat() / grandTotal.toFloat()).coerceIn(0f, 1f),
                )
            }
    }

    fun computeMonthlyCashflow(
        transactions: List<TransactionEntity>,
        anchorJalali: JalaliDate = JalaliDate.today(),
        monthCount: Int = 6,
    ): List<MonthlyCashflowPoint> {
        return (monthCount - 1 downTo 0).map { back ->
            val m = anchorJalali.plusMonthsClamped(-back, 1)
            val range = EpochDayRange.forJalaliMonth(m.year, m.month)
            val (inc, exp) = computePeriodTotals(transactions, range)
            MonthlyCashflowPoint(
                label = m.monthName,
                year = m.year,
                month = m.month,
                incomeRials = inc,
                expenseRials = exp,
            )
        }
    }

    fun computeBudgetProgress(
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        year: Int,
        month: Int,
    ): List<BudgetProgress> {
        val catById = categories.associateBy { it.id }
        val range = EpochDayRange.forJalaliMonth(year, month)
        val filtered = budgets.filter { it.jalaliYear == year && it.jalaliMonth == month }
        return filtered.map { b ->
            val childIds = categories.filter { it.parentId == b.categoryId }.map { it.id }.toSet()
            val spent = transactions.filter { tx ->
                tx.dateEpochDay in range.startEpochDay..range.endEpochDay &&
                    isReportableExpense(tx) &&
                    (tx.categoryId == b.categoryId || tx.categoryId in childIds)
            }.sumOf { it.amountRials }
            val ratio = if (b.limitRials > 0L) spent.toFloat() / b.limitRials.toFloat() else 0f
            val cat = catById[b.categoryId]
            BudgetProgress(
                budget = b,
                categoryTitle = cat?.title ?: "دسته",
                colorHex = cat?.colorHex ?: "#0F766E",
                spentRials = spent,
                ratio = ratio,
                isWarning = ratio * 100f >= b.alertPercent && ratio < 1f,
                isExceeded = ratio >= 1f,
            )
        }.sortedByDescending { it.ratio }
    }

    fun computePersonBalances(
        people: List<PersonEntity>,
        transactions: List<TransactionEntity>,
    ): List<PersonBalance> {
        return people.map { person ->
            val related = transactions.filter { it.personId == person.id }
            var net = 0L
            for (tx in related) {
                if (tx.sourceType == TransactionSourceType.DEBT_SETTLE) {
                    // Receiving money reduces what they owe; paying reduces what we owe
                    net += if (tx.type == TransactionType.INCOME) -tx.amountRials else tx.amountRials
                } else {
                    // Expense paid for person -> they owe us (+); Income received from person -> we owe (-)
                    net += if (tx.type == TransactionType.EXPENSE) tx.amountRials else -tx.amountRials
                }
            }
            PersonBalance(person, net, related.size)
        }.sortedByDescending { kotlin.math.abs(it.netRials) }
    }
}
