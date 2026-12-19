package ir.holoonext.app.data.repository

import androidx.room.withTransaction
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.loan.LoanCalculator
import ir.holoonext.app.core.loan.LoanRefundSchedule
import ir.holoonext.app.core.sms.BankSmsParser
import ir.holoonext.app.core.sms.KeywordRule
import ir.holoonext.app.core.sms.ParsedBankSms
import ir.holoonext.app.core.sms.SmsAutoCategorizer
import ir.holoonext.app.core.sms.SmsDirection
import ir.holoonext.app.data.local.HolooDatabase
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AutoRuleEntity
import ir.holoonext.app.data.local.entity.BankEntity
import ir.holoonext.app.data.local.entity.BudgetEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CheckEntity
import ir.holoonext.app.data.local.entity.CheckStatus
import ir.holoonext.app.data.local.entity.CheckType
import ir.holoonext.app.data.local.entity.LoanEntity
import ir.holoonext.app.data.local.entity.LoanInstallmentEntity
import ir.holoonext.app.data.local.entity.LoanType
import ir.holoonext.app.data.local.entity.PersonEntity
import ir.holoonext.app.data.local.entity.RecurringFrequency
import ir.holoonext.app.data.local.entity.RecurringRuleEntity
import ir.holoonext.app.data.local.entity.SavingsGoalEntity
import ir.holoonext.app.data.local.entity.SmsAccountMapEntity
import ir.holoonext.app.data.local.entity.SmsQueueEntity
import ir.holoonext.app.data.local.entity.SmsQueueState
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionSourceType
import ir.holoonext.app.data.local.entity.TransactionSplitEntity
import ir.holoonext.app.data.local.entity.TransactionType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class DeletedTransactionSnapshot(
    val primary: TransactionEntity,
    val peer: TransactionEntity? = null,
    val smsQueueId: Long? = null,
)

class FinanceRepository(val db: HolooDatabase) {
    val banks: Flow<List<BankEntity>> = db.bankDao().observeAll()
    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeActive()
    val allAccounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val people: Flow<List<PersonEntity>> = db.personDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val checks: Flow<List<CheckEntity>> = db.checkDao().observeAll()
    val loans: Flow<List<LoanEntity>> = db.loanDao().observeAllLoans()
    val installments: Flow<List<LoanInstallmentEntity>> = db.loanDao().observeAllInstallments()
    val smsQueue: Flow<List<SmsQueueEntity>> = db.smsQueueDao().observeAll()
    val pendingSmsCount: Flow<Int> = db.smsQueueDao().observeCountByState(SmsQueueState.PENDING)
    val smsAccountMaps: Flow<List<SmsAccountMapEntity>> = db.smsQueueDao().observeAccountMaps()
    val autoRules: Flow<List<AutoRuleEntity>> = db.planningDao().observeAutoRules()
    val budgets: Flow<List<BudgetEntity>> = db.planningDao().observeBudgets()
    val goals: Flow<List<SavingsGoalEntity>> = db.planningDao().observeGoals()
    val recurringRules: Flow<List<RecurringRuleEntity>> = db.planningDao().observeRecurring()

    // --- Transactions ---
    suspend fun saveTransaction(
        tx: TransactionEntity,
        splits: List<TransactionSplitEntity> = emptyList(),
    ): Long = db.withTransaction {
        val id = if (tx.id == 0L) db.transactionDao().insert(tx) else {
            db.transactionDao().update(tx)
            tx.id
        }
        db.transactionSplitDao().deleteForTransaction(id)
        if (splits.isNotEmpty()) {
            db.transactionSplitDao().insertAll(splits.map { it.copy(id = 0, transactionId = id) })
        }
        id
    }

    suspend fun saveTransfer(
        sourceAccountId: Long,
        destAccountId: Long,
        amountRials: Long,
        feeRials: Long = 0L,
        feeCategoryId: Long? = null,
        dateEpochDay: Long,
        description: String,
    ) = db.withTransaction {
        require(sourceAccountId != destAccountId) { "حساب مبدأ و مقصد نمی‌توانند یکسان باشند" }
        require(amountRials > 0L) { "مبلغ انتقال باید بزرگ‌تر از صفر باشد" }
        val outId = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.TRANSFER_OUT,
                sourceType = TransactionSourceType.TRANSFER,
                accountId = sourceAccountId,
                amountRials = amountRials,
                dateEpochDay = dateEpochDay,
                description = description.ifBlank { "انتقال وجه" },
                relatedEntityId = destAccountId,
            )
        )
        val inId = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.TRANSFER_IN,
                sourceType = TransactionSourceType.TRANSFER,
                accountId = destAccountId,
                amountRials = amountRials,
                dateEpochDay = dateEpochDay,
                description = description.ifBlank { "انتقال وجه" },
                relatedTransactionId = outId,
                relatedEntityId = sourceAccountId,
            )
        )
        db.transactionDao().getById(outId)?.let {
            db.transactionDao().update(it.copy(relatedTransactionId = inId))
        }
        if (feeRials > 0L) {
            db.transactionDao().insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    sourceType = TransactionSourceType.MANUAL,
                    accountId = sourceAccountId,
                    categoryId = feeCategoryId,
                    amountRials = feeRials,
                    dateEpochDay = dateEpochDay,
                    description = "کارمزد انتقال وجه",
                    relatedTransactionId = outId,
                )
            )
        }
    }

    suspend fun updateTransferPair(
        primaryId: Long,
        amountRials: Long,
        dateEpochDay: Long,
        description: String,
    ) = db.withTransaction {
        require(amountRials > 0L) { "مبلغ انتقال باید بزرگ‌تر از صفر باشد" }
        val primary = db.transactionDao().getById(primaryId) ?: return@withTransaction
        val safeDesc = description.trim().ifBlank { "انتقال وجه" }
        db.transactionDao().update(
            primary.copy(
                amountRials = amountRials,
                dateEpochDay = dateEpochDay,
                description = safeDesc,
            )
        )
        primary.relatedTransactionId?.let { peerId ->
            db.transactionDao().getById(peerId)?.let { peer ->
                if (peer.sourceType == TransactionSourceType.TRANSFER) {
                    db.transactionDao().update(
                        peer.copy(
                            amountRials = amountRials,
                            dateEpochDay = dateEpochDay,
                            description = safeDesc,
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteTransactionWithSnapshot(txId: Long): DeletedTransactionSnapshot? = db.withTransaction {
        val tx = db.transactionDao().getById(txId) ?: return@withTransaction null
        // Protect check-linked and installment-linked entries unless caller edits check/loan
        if (tx.sourceType == TransactionSourceType.CHECK || tx.sourceType == TransactionSourceType.LOAN_INSTALLMENT) {
            return@withTransaction null
        }
        val peer = tx.relatedTransactionId?.let { db.transactionDao().getById(it) }
        db.transactionDao().deleteById(tx.id)
        if (peer != null && tx.sourceType == TransactionSourceType.TRANSFER) {
            db.transactionDao().deleteById(peer.id)
        }
        if (tx.smsQueueId != null) {
            db.smsQueueDao().getById(tx.smsQueueId)?.let { sms ->
                db.smsQueueDao().update(sms.copy(state = SmsQueueState.PENDING, linkedTransactionId = null))
            }
        }
        DeletedTransactionSnapshot(tx, peer?.takeIf { tx.sourceType == TransactionSourceType.TRANSFER }, tx.smsQueueId)
    }

    suspend fun restoreTransactionSnapshot(snapshot: DeletedTransactionSnapshot) = db.withTransaction {
        db.transactionDao().insert(snapshot.primary)
        snapshot.peer?.let { db.transactionDao().insert(it) }
        snapshot.smsQueueId?.let { sid ->
            db.smsQueueDao().getById(sid)?.let { sms ->
                db.smsQueueDao().update(sms.copy(state = SmsQueueState.APPROVED, linkedTransactionId = snapshot.primary.id))
            }
        }
    }

    // --- Checks ---
    suspend fun saveCheck(check: CheckEntity): Long = db.withTransaction {
        if (check.id == 0L) db.checkDao().insert(check) else {
            db.checkDao().update(check)
            check.id
        }
    }

    suspend fun updateCheckStatus(checkId: Long, newStatus: CheckStatus, settleEpochDay: Long = LocalDate.now().toEpochDay()) =
        db.withTransaction {
            val check = db.checkDao().getById(checkId) ?: return@withTransaction
            val oldStatus = check.status
            var linkedTxId = check.linkedTransactionId

            if (newStatus == CheckStatus.PASSED && oldStatus != CheckStatus.PASSED) {
                val txType = if (check.checkType == CheckType.RECEIVABLE) TransactionType.INCOME else TransactionType.EXPENSE
                linkedTxId = db.transactionDao().insert(
                    TransactionEntity(
                        type = txType,
                        sourceType = TransactionSourceType.CHECK,
                        accountId = check.accountId,
                        personId = check.personId,
                        amountRials = check.amountRials,
                        dateEpochDay = settleEpochDay,
                        description = "${check.checkType.labelFa} — ${check.payeeName}",
                        relatedEntityId = check.id,
                    )
                )
            } else if (oldStatus == CheckStatus.PASSED && newStatus != CheckStatus.PASSED) {
                linkedTxId?.let { db.transactionDao().deleteById(it) }
                linkedTxId = null
            }

            db.checkDao().update(check.copy(status = newStatus, linkedTransactionId = linkedTxId))
        }

    suspend fun deleteCheck(checkId: Long) = db.withTransaction {
        val check = db.checkDao().getById(checkId) ?: return@withTransaction
        check.linkedTransactionId?.let { db.transactionDao().deleteById(it) }
        db.checkDao().deleteById(checkId)
    }

    // --- Loans & Installments ---
    suspend fun createLoanWithSchedule(loan: LoanEntity): Long = db.withTransaction {
        val schedule = LoanCalculator.generateSchedule(
            principalAmountRials = loan.principalAmountRials,
            installmentAmountRials = loan.installmentAmountRials,
            installmentCount = loan.installmentCount,
            refundType = loan.refundType,
            refundInterval = loan.refundInterval,
            jalaliDueDay = loan.jalaliDueDay,
            startEpochDay = loan.startEpochDay,
        )
        val loanId = db.loanDao().insertLoan(loan.copy(installmentCount = schedule.size))
        val entities = schedule.map { s ->
            LoanInstallmentEntity(
                loanId = loanId,
                installmentIndex = s.index,
                amountRials = s.amountRials,
                dueEpochDay = s.dueEpochDay,
            )
        }
        db.loanDao().insertInstallments(entities)
        loanId
    }

    suspend fun payInstallment(
        installmentId: Long,
        accountId: Long,
        paymentEpochDay: Long,
        includeFine: Boolean,
        customFineRials: Long? = null,
    ) = db.withTransaction {
        val inst = db.loanDao().getInstallmentById(installmentId) ?: return@withTransaction
        if (inst.isPaid) return@withTransaction
        val loan = db.loanDao().getLoanById(inst.loanId) ?: return@withTransaction

        val overdueDays = LoanCalculator.calculateOverdueDays(inst.dueEpochDay, paymentEpochDay)
        val computedFine = customFineRials ?: LoanCalculator.calculateFineRials(inst.dueEpochDay, paymentEpochDay, loan.dailyFineRials)
        val effectiveFine = if (includeFine) computedFine else 0L
        val totalTxAmount = inst.amountRials + effectiveFine

        val txType = if (loan.loanType == LoanType.CUSTOMER_INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        val fineLabel = if (effectiveFine > 0L) " (با جریمه تأخیر)" else ""
        val txId = db.transactionDao().insert(
            TransactionEntity(
                type = txType,
                sourceType = TransactionSourceType.LOAN_INSTALLMENT,
                accountId = accountId,
                categoryId = loan.categoryId,
                personId = loan.personId,
                amountRials = totalTxAmount,
                dateEpochDay = paymentEpochDay,
                description = "قسط ${inst.installmentIndex} — ${loan.title}$fineLabel",
                relatedEntityId = inst.id,
            )
        )

        db.loanDao().updateInstallment(
            inst.copy(
                isPaid = true,
                paidEpochDay = paymentEpochDay,
                accountId = accountId,
                fineDays = overdueDays.toInt(),
                fineAmountRials = computedFine,
                finePaid = includeFine && effectiveFine > 0L,
                linkedTransactionId = txId,
            )
        )

        val remaining = db.loanDao().countUnpaid(loan.id)
        if (remaining == 0 && !loan.isFinished) {
            db.loanDao().updateLoan(loan.copy(isFinished = true))
        }
    }

    suspend fun revertInstallmentPayment(installmentId: Long) = db.withTransaction {
        val inst = db.loanDao().getInstallmentById(installmentId) ?: return@withTransaction
        if (!inst.isPaid) return@withTransaction
        inst.linkedTransactionId?.let { db.transactionDao().deleteById(it) }
        db.loanDao().updateInstallment(
            inst.copy(
                isPaid = false,
                paidEpochDay = null,
                accountId = null,
                fineDays = 0,
                fineAmountRials = 0L,
                finePaid = false,
                linkedTransactionId = null,
            )
        )
        db.loanDao().getLoanById(inst.loanId)?.let { loan ->
            if (loan.isFinished) db.loanDao().updateLoan(loan.copy(isFinished = false))
        }
    }

    suspend fun finishLoanEarly(loanId: Long, paymentEpochDay: Long = LocalDate.now().toEpochDay()) = db.withTransaction {
        val loan = db.loanDao().getLoanById(loanId) ?: return@withTransaction
        val unpaid = db.loanDao().getInstallmentsForLoan(loanId).filter { !it.isPaid }
        unpaid.forEach { inst ->
            db.loanDao().updateInstallment(inst.copy(isPaid = true, paidEpochDay = paymentEpochDay))
        }
        db.loanDao().updateLoan(loan.copy(isFinished = true))
    }

    suspend fun deleteLoan(loanId: Long) = db.withTransaction {
        db.loanDao().getInstallmentsForLoan(loanId).forEach { inst ->
            inst.linkedTransactionId?.let { db.transactionDao().deleteById(it) }
        }
        db.loanDao().deleteLoanById(loanId)
    }

    // --- SMS Queue & Triage ---
    suspend fun ingestParsedSms(parsedList: List<ParsedBankSms>): Int = db.withTransaction {
        val rules = db.planningDao().getAutoRules().map {
            KeywordRule(it.keyword, it.categoryId, it.directionFilter, it.isEnabled)
        }
        val banksByCode = db.bankDao().getAll().associateBy { it.code }
        var added = 0
        for (p in parsedList) {
            val suggestedCat = SmsAutoCategorizer.suggestCategoryId("${p.caption} ${p.rawBody}", p.direction, rules)
            val bankId = p.bankCode?.let { banksByCode[it]?.id }
            val insertedId = db.smsQueueDao().insertIgnore(
                SmsQueueEntity(
                    dedupeHash = p.dedupeHash,
                    sender = p.sender,
                    body = p.rawBody,
                    receivedMillis = System.currentTimeMillis(),
                    transactionEpochDay = p.transactionEpochDay,
                    bankId = bankId,
                    bankName = p.bankName,
                    direction = p.direction,
                    amountRials = p.amountRials,
                    remainingBalanceRials = p.remainingBalanceRials,
                    accountTail = p.accountTail,
                    caption = p.caption,
                    suggestedCategoryId = suggestedCat,
                    state = SmsQueueState.PENDING,
                )
            )
            if (insertedId > 0L) added++
        }
        added
    }

    suspend fun approveSms(
        smsId: Long,
        accountId: Long,
        categoryId: Long?,
        description: String,
        rememberAccountMap: Boolean = true,
    ) = db.withTransaction {
        val sms = db.smsQueueDao().getById(smsId) ?: return@withTransaction
        val txType = if (sms.direction == SmsDirection.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        val txId = db.transactionDao().insert(
            TransactionEntity(
                type = txType,
                sourceType = TransactionSourceType.SMS,
                accountId = accountId,
                categoryId = categoryId ?: sms.suggestedCategoryId,
                amountRials = sms.amountRials,
                dateEpochDay = sms.transactionEpochDay,
                description = description.ifBlank { "${sms.bankName} — ${sms.caption}" },
                smsQueueId = sms.id,
            )
        )
        db.smsQueueDao().update(sms.copy(state = SmsQueueState.APPROVED, linkedTransactionId = txId))
        if (rememberAccountMap && !sms.accountTail.isNullOrBlank()) {
            db.smsQueueDao().upsertAccountMap(SmsAccountMapEntity(sms.accountTail, accountId))
        }
    }

    suspend fun approveAllPendingSms(defaultAccountId: Long): Int = db.withTransaction {
        val accountMap = db.smsQueueDao().getAccountMaps().associate { it.accountTail to it.accountId }
        val pending = db.smsQueueDao().getAll().filter { it.state == SmsQueueState.PENDING }
        var count = 0
        for (sms in pending) {
            val accId = sms.accountTail?.let { accountMap[it] } ?: defaultAccountId
            val txType = if (sms.direction == SmsDirection.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
            val txId = db.transactionDao().insert(
                TransactionEntity(
                    type = txType,
                    sourceType = TransactionSourceType.SMS,
                    accountId = accId,
                    categoryId = sms.suggestedCategoryId,
                    amountRials = sms.amountRials,
                    dateEpochDay = sms.transactionEpochDay,
                    description = "${sms.bankName} — ${sms.caption}",
                    smsQueueId = sms.id,
                )
            )
            db.smsQueueDao().update(sms.copy(state = SmsQueueState.APPROVED, linkedTransactionId = txId))
            count++
        }
        count
    }

    suspend fun setSmsState(smsId: Long, state: SmsQueueState) = db.withTransaction {
        val sms = db.smsQueueDao().getById(smsId) ?: return@withTransaction
        db.smsQueueDao().update(sms.copy(state = state))
    }

    suspend fun saveAutoRule(rule: AutoRuleEntity) = db.planningDao().insertAutoRule(rule)
    suspend fun deleteAutoRule(rule: AutoRuleEntity) = db.planningDao().deleteAutoRule(rule)

    // --- Accounts / Categories / People ---
    suspend fun saveAccount(account: AccountEntity): Long =
        if (account.id == 0L) db.accountDao().insert(account) else {
            db.accountDao().update(account)
            account.id
        }

    suspend fun deleteAccount(account: AccountEntity) = db.accountDao().delete(account)

    suspend fun saveCategory(category: CategoryEntity): Long =
        if (category.id == 0L) db.categoryDao().insert(category) else {
            db.categoryDao().update(category)
            category.id
        }

    suspend fun deleteCategory(category: CategoryEntity) = db.categoryDao().delete(category)

    suspend fun savePerson(person: PersonEntity): Long =
        if (person.id == 0L) db.personDao().insert(person) else {
            db.personDao().update(person)
            person.id
        }

    suspend fun deletePerson(person: PersonEntity) = db.personDao().delete(person)

    suspend fun settlePersonDebt(person: PersonEntity, netRials: Long, accountId: Long, dateEpochDay: Long) =
        db.withTransaction {
            if (netRials == 0L) return@withTransaction
            // netRials > 0 means person owes user (receiving settlement = INCOME)
            val txType = if (netRials > 0L) TransactionType.INCOME else TransactionType.EXPENSE
            db.transactionDao().insert(
                TransactionEntity(
                    type = txType,
                    sourceType = TransactionSourceType.DEBT_SETTLE,
                    accountId = accountId,
                    personId = person.id,
                    amountRials = kotlin.math.abs(netRials),
                    dateEpochDay = dateEpochDay,
                    description = "تسویه حساب با ${person.name}",
                )
            )
        }

    // --- Budgets / Goals / Recurring ---
    suspend fun saveBudget(budget: BudgetEntity) = db.planningDao().upsertBudget(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = db.planningDao().deleteBudget(budget)

    suspend fun saveGoal(goal: SavingsGoalEntity) = db.planningDao().upsertGoal(goal)
    suspend fun deleteGoal(goal: SavingsGoalEntity) = db.planningDao().deleteGoal(goal)

    suspend fun contributeToGoal(goalId: Long, amountRials: Long, sourceAccountId: Long?) = db.withTransaction {
        val goal = db.planningDao().getGoals().firstOrNull { it.id == goalId } ?: return@withTransaction
        db.planningDao().upsertGoal(goal.copy(currentAmountRials = goal.currentAmountRials + amountRials))
        if (sourceAccountId != null && amountRials > 0L) {
            db.transactionDao().insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    sourceType = TransactionSourceType.GOAL,
                    accountId = sourceAccountId,
                    amountRials = amountRials,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    description = "پس‌انداز برای هدف: ${goal.title}",
                    relatedEntityId = goal.id,
                )
            )
        }
    }

    suspend fun saveRecurring(rule: RecurringRuleEntity) = db.planningDao().upsertRecurring(rule)
    suspend fun deleteRecurring(rule: RecurringRuleEntity) = db.planningDao().deleteRecurring(rule)

    suspend fun postRecurringRule(rule: RecurringRuleEntity) = db.withTransaction {
        db.transactionDao().insert(
            TransactionEntity(
                type = rule.type,
                sourceType = TransactionSourceType.RECURRING,
                accountId = rule.accountId,
                categoryId = rule.categoryId,
                personId = rule.personId,
                amountRials = rule.amountRials,
                dateEpochDay = rule.nextDueEpochDay,
                description = rule.title,
                relatedEntityId = rule.id,
            )
        )
        val curJalali = JalaliDate.fromEpochDay(rule.nextDueEpochDay)
        val nextEpoch = when (rule.frequency) {
            RecurringFrequency.DAILY -> LocalDate.ofEpochDay(rule.nextDueEpochDay).plusDays(1).toEpochDay()
            RecurringFrequency.WEEKLY -> LocalDate.ofEpochDay(rule.nextDueEpochDay).plusDays(7).toEpochDay()
            RecurringFrequency.MONTHLY -> curJalali.plusMonthsClamped(1, rule.jalaliDayOfMonth).toEpochDay()
        }
        db.planningDao().upsertRecurring(rule.copy(nextDueEpochDay = nextEpoch))
    }

    /** Convenience helper to parse and ingest raw SMS text from the Sandbox sheet. */
    suspend fun parseAndIngestSingleText(sender: String, body: String): ParsedBankSms? {
        val parsed = BankSmsParser.parse(sender, body, System.currentTimeMillis()) ?: return null
        ingestParsedSms(listOf(parsed))
        return parsed
    }
}
