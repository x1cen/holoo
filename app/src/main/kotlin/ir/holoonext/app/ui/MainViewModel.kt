package ir.holoonext.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.holoonext.app.core.backup.JsonBackupManager
import ir.holoonext.app.core.backup.LegacyHdbImporter
import ir.holoonext.app.core.export.CsvExporter
import ir.holoonext.app.core.export.PdfReportExporter
import ir.holoonext.app.core.export.XlsxExporter
import ir.holoonext.app.core.jalali.EpochDayRange
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.core.security.PinCrypto
import ir.holoonext.app.core.sms.SmsInboxReader
import ir.holoonext.app.data.local.AppPreferences
import ir.holoonext.app.data.local.ThemeMode
import ir.holoonext.app.data.local.UserPreferences
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AutoRuleEntity
import ir.holoonext.app.data.local.entity.BankEntity
import ir.holoonext.app.data.local.entity.BudgetEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CheckEntity
import ir.holoonext.app.data.local.entity.CheckStatus
import ir.holoonext.app.data.local.entity.LoanEntity
import ir.holoonext.app.data.local.entity.LoanInstallmentEntity
import ir.holoonext.app.data.local.entity.PersonEntity
import ir.holoonext.app.data.local.entity.RecurringRuleEntity
import ir.holoonext.app.data.local.entity.SavingsGoalEntity
import ir.holoonext.app.data.local.entity.SmsAccountMapEntity
import ir.holoonext.app.data.local.entity.SmsQueueEntity
import ir.holoonext.app.data.local.entity.SmsQueueState
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionType
import ir.holoonext.app.data.repository.AccountBalance
import ir.holoonext.app.data.repository.BudgetProgress
import ir.holoonext.app.data.repository.CoverageWarning
import ir.holoonext.app.data.repository.DeletedTransactionSnapshot
import ir.holoonext.app.data.repository.FinanceRepository
import ir.holoonext.app.data.repository.PersonBalance
import ir.holoonext.app.data.repository.ReportAnalytics
import ir.holoonext.app.data.repository.UpcomingCommitment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class HolooUiState(
    val prefsLoaded: Boolean = false,
    val prefs: UserPreferences = UserPreferences(),
    val selectedMonth: JalaliDate = JalaliDate.today().startOfMonth(),
    val banks: List<BankEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val accountBalances: List<AccountBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val people: List<PersonEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val checks: List<CheckEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val installments: List<LoanInstallmentEntity> = emptyList(),
    val smsQueue: List<SmsQueueEntity> = emptyList(),
    val smsAccountMaps: List<SmsAccountMapEntity> = emptyList(),
    val pendingSmsCount: Int = 0,
    val autoRules: List<AutoRuleEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetProgress: List<BudgetProgress> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val personBalances: List<PersonBalance> = emptyList(),
    val upcomingCommitments: List<UpcomingCommitment> = emptyList(),
    val coverageWarnings: List<CoverageWarning> = emptyList(),
    val totalNetWorthRials: Long = 0L,
    val monthIncomeRials: Long = 0L,
    val monthExpenseRials: Long = 0L,
    val safeToSpendDailyRials: Long = 0L,
)

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class UndoDelete(val text: String, val snapshot: DeletedTransactionSnapshot) : UiEvent
    data class ShareFile(val file: File, val mimeType: String, val title: String) : UiEvent
}

private data class CoreBundle(
    val banks: List<BankEntity>,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val people: List<PersonEntity>,
    val transactions: List<TransactionEntity>,
)

private data class ObligationBundle(
    val checks: List<CheckEntity>,
    val loans: List<LoanEntity>,
    val installments: List<LoanInstallmentEntity>,
    val smsQueue: List<SmsQueueEntity>,
    val smsMaps: List<SmsAccountMapEntity>,
)

private data class PlanningBundle(
    val autoRules: List<AutoRuleEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val recurring: List<RecurringRuleEntity>,
)

class MainViewModel(
    private val repository: FinanceRepository,
    private val preferences: AppPreferences,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(JalaliDate.today().startOfMonth())

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val coreFlow = combine(
        repository.banks,
        repository.accounts,
        repository.categories,
        repository.people,
        repository.transactions,
    ) { banks, accounts, categories, people, txs ->
        CoreBundle(banks, accounts, categories, people, txs)
    }

    private val obligationFlow = combine(
        repository.checks,
        repository.loans,
        repository.installments,
        repository.smsQueue,
        repository.smsAccountMaps,
    ) { checks, loans, insts, sms, maps ->
        ObligationBundle(checks, loans, insts, sms, maps)
    }

    private val planningFlow = combine(
        repository.autoRules,
        repository.budgets,
        repository.goals,
        repository.recurringRules,
    ) { rules, budgets, goals, rec ->
        PlanningBundle(rules, budgets, goals, rec)
    }

    val uiState: StateFlow<HolooUiState> = combine(
        preferences.preferences,
        selectedMonth,
        coreFlow,
        obligationFlow,
        planningFlow,
    ) { prefs, month, core, obs, plan ->
        val balances = ReportAnalytics.computeAccountBalances(core.accounts, core.transactions)
        val totalWorth = balances.sumOf { it.balanceRials }
        val monthRange = EpochDayRange.forJalaliMonth(month.year, month.month)
        val (mIncome, mExpense) = ReportAnalytics.computePeriodTotals(core.transactions, monthRange)
        val upcoming = ReportAnalytics.computeUpcomingCommitments(obs.checks, obs.loans, obs.installments)
        val warnings = ReportAnalytics.computeCoverageWarnings(balances, obs.checks)
        val budgetProg = ReportAnalytics.computeBudgetProgress(plan.budgets, core.categories, core.transactions, month.year, month.month)
        val upcomingOut = upcoming.filter { it.isOutflow }.sumOf { it.amountRials }
        val totalBudget = budgetProg.sumOf { it.budget.limitRials }
        val safeDaily = ReportAnalytics.computeSafeToSpendDaily(mIncome, mExpense, upcomingOut, totalBudget)
        val pendingSms = obs.smsQueue.count { it.state == SmsQueueState.PENDING }
        val personBal = ReportAnalytics.computePersonBalances(core.people, core.transactions)

        HolooUiState(
            prefsLoaded = true,
            prefs = prefs,
            selectedMonth = month,
            banks = core.banks,
            accounts = core.accounts,
            accountBalances = balances,
            categories = core.categories,
            people = core.people,
            transactions = core.transactions,
            checks = obs.checks,
            loans = obs.loans,
            installments = obs.installments,
            smsQueue = obs.smsQueue,
            smsAccountMaps = obs.smsMaps,
            pendingSmsCount = pendingSms,
            autoRules = plan.autoRules,
            budgets = plan.budgets,
            budgetProgress = budgetProg,
            goals = plan.goals,
            recurringRules = plan.recurring,
            personBalances = personBal,
            upcomingCommitments = upcoming,
            coverageWarnings = warnings,
            totalNetWorthRials = totalWorth,
            monthIncomeRials = mIncome,
            monthExpenseRials = mExpense,
            safeToSpendDailyRials = safeDaily,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HolooUiState())

    fun shiftMonth(delta: Int) {
        selectedMonth.value = selectedMonth.value.plusMonthsClamped(delta, 1)
    }

    fun resetToCurrentMonth() {
        selectedMonth.value = JalaliDate.today().startOfMonth()
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(UiEvent.Message(msg))
    }

    // --- Preferences ---
    fun toggleHideBalances() = viewModelScope.launch {
        preferences.toggleHideBalances(!uiState.value.prefs.hideBalances)
    }

    fun setCurrencyUnit(unit: CurrencyUnit) = viewModelScope.launch {
        preferences.setCurrencyUnit(unit)
        emitMessage("واحد نمایش به ${unit.labelFa} تغییر یافت (بدون تغییر مقادیر ذخیره‌شده)")
    }

    fun setPersianDigits(enabled: Boolean) = viewModelScope.launch {
        preferences.setPersianDigits(enabled)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        preferences.setThemeMode(mode)
    }

    fun setDynamicColors(enabled: Boolean) = viewModelScope.launch {
        preferences.setDynamicColors(enabled)
    }

    fun setScreenshotProtection(enabled: Boolean) = viewModelScope.launch {
        preferences.setScreenshotProtection(enabled)
    }

    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setRemindersEnabled(enabled)
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setBiometricEnabled(enabled)
    }

    fun setPin(pin: String?) = viewModelScope.launch(Dispatchers.Default) {
        val record = pin?.let { PinCrypto.hashPin(it) }
        preferences.setPin(record)
        emitMessage(if (record == null) "رمز ورود غیرفعال شد" else "رمز ورود با موفقیت ذخیره شد")
    }

    fun recordPinFailure(attempts: Int, lockoutUntilMillis: Long) = viewModelScope.launch {
        preferences.recordPinFailure(attempts, lockoutUntilMillis)
    }

    fun clearPinFailures() = viewModelScope.launch {
        preferences.clearPinFailures()
    }

    // --- Transactions ---
    fun saveTransaction(tx: TransactionEntity) = viewModelScope.launch {
        runCatching { repository.saveTransaction(tx) }
            .onSuccess { emitMessage("تراکنش ثبت شد") }
            .onFailure { emitMessage(it.message ?: "خطا در ثبت تراکنش") }
    }

    fun saveTransfer(
        sourceId: Long,
        destId: Long,
        amountRials: Long,
        feeRials: Long,
        dateEpochDay: Long,
        desc: String,
    ) = viewModelScope.launch {
        val feeCatId = uiState.value.categories.firstOrNull { it.title.contains("کارمزد") }?.id
        runCatching {
            repository.saveTransfer(sourceId, destId, amountRials, feeRials, feeCatId, dateEpochDay, desc)
        }.onSuccess { emitMessage("انتقال وجه با موفقیت ثبت شد") }
            .onFailure { emitMessage(it.message ?: "خطا در انتقال وجه") }
    }

    fun updateTransferPair(
        primaryId: Long,
        amountRials: Long,
        dateEpochDay: Long,
        description: String,
    ) = viewModelScope.launch {
        runCatching {
            repository.updateTransferPair(primaryId, amountRials, dateEpochDay, description)
        }.onSuccess { emitMessage("انتقال وجه به‌روزرسانی شد") }
            .onFailure { emitMessage(it.message ?: "خطا در ویرایش انتقال") }
    }

    fun deleteTransaction(txId: Long) = viewModelScope.launch {
        val snap = repository.deleteTransactionWithSnapshot(txId)
        if (snap != null) {
            _events.emit(UiEvent.UndoDelete("تراکنش حذف شد", snap))
        } else {
            emitMessage("تراکنش‌های مرتبط با چک یا قسط باید از بخش چک و وام مدیریت شوند")
        }
    }

    fun undoDelete(snapshot: DeletedTransactionSnapshot) = viewModelScope.launch {
        repository.restoreTransactionSnapshot(snapshot)
        emitMessage("تراکنش بازگردانده شد")
    }

    // --- Checks ---
    fun saveCheck(check: CheckEntity) = viewModelScope.launch {
        repository.saveCheck(check)
        emitMessage("چک ذخیره شد")
    }

    fun updateCheckStatus(checkId: Long, status: CheckStatus) = viewModelScope.launch {
        repository.updateCheckStatus(checkId, status)
        emitMessage("وضعیت چک به «${status.labelFa}» تغییر کرد")
    }

    fun deleteCheck(checkId: Long) = viewModelScope.launch {
        repository.deleteCheck(checkId)
        emitMessage("چک حذف شد")
    }

    // --- Loans ---
    fun createLoan(loan: LoanEntity) = viewModelScope.launch {
        runCatching { repository.createLoanWithSchedule(loan) }
            .onSuccess { emitMessage("وام و جدول اقساط با موفقیت ایجاد شد") }
            .onFailure { emitMessage(it.message ?: "خطا در ثبت وام") }
    }

    fun payInstallment(installmentId: Long, accountId: Long, payEpochDay: Long, includeFine: Boolean, customFine: Long?) =
        viewModelScope.launch {
            repository.payInstallment(installmentId, accountId, payEpochDay, includeFine, customFine)
            emitMessage("پرداخت قسط ثبت شد")
        }

    fun revertInstallment(installmentId: Long) = viewModelScope.launch {
        repository.revertInstallmentPayment(installmentId)
        emitMessage("پرداخت قسط لغو شد")
    }

    fun finishLoanEarly(loanId: Long) = viewModelScope.launch {
        repository.finishLoanEarly(loanId)
        emitMessage("وام تسویه شد")
    }

    fun deleteLoan(loanId: Long) = viewModelScope.launch {
        repository.deleteLoan(loanId)
        emitMessage("وام حذف شد")
    }

    // --- SMS ---
    fun scanSmsInbox(context: Context, daysBack: Long = 60L) = viewModelScope.launch {
        runCatching {
            val end = LocalDate.now()
            val start = end.minusDays(daysBack)
            val parsed = withContext(Dispatchers.IO) {
                SmsInboxReader.scanInbox(context, start, end)
            }
            repository.ingestParsedSms(parsed)
        }.onSuccess { added ->
            emitMessage("${JalaliDate.toPersianDigits(added.toString())} پیامک بانکی جدید به صندوق بررسی اضافه شد")
        }.onFailure {
            emitMessage("خطا در خواندن پیامک‌ها: ${it.message}")
        }
    }

    fun parseSandboxSms(sender: String, body: String) = viewModelScope.launch {
        val parsed = repository.parseAndIngestSingleText(sender, body)
        if (parsed != null) {
            emitMessage("پیامک ${parsed.bankName} شناسایی شد و به صندوق بررسی اضافه گردید")
        } else {
            emitMessage("این پیامک تراکنش بانکی معتبر نیست یا شامل رمز/تبریک است")
        }
    }

    fun approveSms(smsId: Long, accountId: Long, categoryId: Long?, description: String) = viewModelScope.launch {
        repository.approveSms(smsId, accountId, categoryId, description)
        emitMessage("پیامک در دفتر تراکنش‌ها ثبت شد")
    }

    fun approveAllPendingSms() = viewModelScope.launch {
        val defaultAccId = uiState.value.accounts.firstOrNull()?.id ?: run {
            emitMessage("ابتدا یک حساب بانکی تعریف کنید")
            return@launch
        }
        val count = repository.approveAllPendingSms(defaultAccId)
        emitMessage("${JalaliDate.toPersianDigits(count.toString())} پیامک در دفتر تراکنش‌ها ثبت شد")
    }

    fun setSmsState(smsId: Long, state: SmsQueueState) = viewModelScope.launch {
        repository.setSmsState(smsId, state)
    }

    fun saveAutoRule(rule: AutoRuleEntity) = viewModelScope.launch {
        repository.saveAutoRule(rule)
        emitMessage("قانون دسته‌بندی خودکار ذخیره شد")
    }

    fun deleteAutoRule(rule: AutoRuleEntity) = viewModelScope.launch {
        repository.deleteAutoRule(rule)
    }

    // --- Accounts / Categories / People / Planning ---
    fun saveAccount(acc: AccountEntity) = viewModelScope.launch {
        repository.saveAccount(acc)
        emitMessage("حساب ذخیره شد")
    }

    fun deleteAccount(acc: AccountEntity) = viewModelScope.launch {
        if (uiState.value.accounts.size <= 1) {
            emitMessage("حداقل یک حساب باید باقی بماند")
            return@launch
        }
        repository.deleteAccount(acc)
        emitMessage("حساب حذف شد")
    }

    fun saveCategory(cat: CategoryEntity) = viewModelScope.launch {
        repository.saveCategory(cat)
        emitMessage("دسته‌بندی ذخیره شد")
    }

    fun deleteCategory(cat: CategoryEntity) = viewModelScope.launch {
        repository.deleteCategory(cat)
        emitMessage("دسته‌بندی حذف شد")
    }

    fun savePerson(p: PersonEntity) = viewModelScope.launch {
        repository.savePerson(p)
        emitMessage("شخص ذخیره شد")
    }

    fun deletePerson(p: PersonEntity) = viewModelScope.launch {
        repository.deletePerson(p)
        emitMessage("شخص حذف شد")
    }

    fun settlePerson(person: PersonEntity, netRials: Long, accountId: Long) = viewModelScope.launch {
        repository.settlePersonDebt(person, netRials, accountId, LocalDate.now().toEpochDay())
        emitMessage("تسویه حساب با ${person.name} ثبت شد")
    }

    fun saveBudget(b: BudgetEntity) = viewModelScope.launch {
        repository.saveBudget(b)
        emitMessage("بودجه ذخیره شد")
    }

    fun deleteBudget(b: BudgetEntity) = viewModelScope.launch {
        repository.deleteBudget(b)
    }

    fun saveGoal(g: SavingsGoalEntity) = viewModelScope.launch {
        repository.saveGoal(g)
        emitMessage("هدف پس‌انداز ذخیره شد")
    }

    fun deleteGoal(g: SavingsGoalEntity) = viewModelScope.launch {
        repository.deleteGoal(g)
    }

    fun contributeGoal(goalId: Long, amountRials: Long, sourceAccountId: Long?) = viewModelScope.launch {
        repository.contributeToGoal(goalId, amountRials, sourceAccountId)
        emitMessage("واریز به هدف ثبت شد")
    }

    fun saveRecurring(r: RecurringRuleEntity) = viewModelScope.launch {
        repository.saveRecurring(r)
        emitMessage("تراکنش دوره‌ای ذخیره شد")
    }

    fun deleteRecurring(r: RecurringRuleEntity) = viewModelScope.launch {
        repository.deleteRecurring(r)
    }

    fun postRecurring(r: RecurringRuleEntity) = viewModelScope.launch {
        repository.postRecurringRule(r)
        emitMessage("تراکنش دوره‌ای ثبت و تاریخ بعدی به‌روز شد")
    }

    // --- Export (CSV / XLSX / PDF) ---
    fun exportTransactionsReport(context: Context, format: String, range: EpochDayRange) = viewModelScope.launch {
        val state = uiState.value
        val catById = state.categories.associateBy { it.id }
        val accById = state.accounts.associateBy { it.id }
        val filtered = state.transactions.filter { it.dateEpochDay in range.startEpochDay..range.endEpochDay }
        val headers = listOf("تاریخ", "نوع", "مبلغ (${state.prefs.currencyUnit.labelFa})", "حساب", "دسته‌بندی", "شرح")
        val rows = filtered.map { tx ->
            listOf(
                JalaliDate.fromEpochDay(tx.dateEpochDay).formatNumeric(state.prefs.persianDigits),
                tx.type.labelFa,
                MoneyFormatter.formatAmount(tx.amountRials, state.prefs.currencyUnit, state.prefs.persianDigits, showUnit = false),
                accById[tx.accountId]?.title ?: "-",
                tx.categoryId?.let { catById[it]?.title } ?: "-",
                tx.description,
            )
        }
        val (inc, exp) = ReportAnalytics.computePeriodTotals(state.transactions, range)

        runCatching {
            withContext(Dispatchers.IO) {
                ir.holoonext.app.HolooApplication.cleanStaleExportCache(context)
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val ext: String
                val mime: String
                val bytes: ByteArray
                when (format) {
                    "csv" -> {
                        ext = "csv"
                        mime = "text/csv"
                        bytes = CsvExporter.export(headers, rows)
                    }
                    "xlsx" -> {
                        ext = "xlsx"
                        mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        bytes = XlsxExporter.export("گزارش هلو پلاس", headers, rows)
                    }
                    else -> {
                        ext = "pdf"
                        mime = "application/pdf"
                        bytes = PdfReportExporter.export(
                            context = context,
                            title = "گزارش مالی هلو پلاس",
                            subtitle = "بازه: ${range.label}",
                            kpiPairs = listOf(
                                "درآمد" to MoneyFormatter.formatAmount(inc, state.prefs.currencyUnit, state.prefs.persianDigits),
                                "هزینه" to MoneyFormatter.formatAmount(exp, state.prefs.currencyUnit, state.prefs.persianDigits),
                                "تراز" to MoneyFormatter.formatAmount(inc - exp, state.prefs.currencyUnit, state.prefs.persianDigits),
                            ),
                            headers = headers,
                            rows = rows,
                        )
                    }
                }
                val out = File(dir, "holoo_report_${System.currentTimeMillis()}.$ext")
                out.writeBytes(bytes)
                Triple(out, mime, "اشتراک‌گذاری گزارش ${ext.uppercase()}")
            }
        }.onSuccess { (file, mime, title) ->
            _events.emit(UiEvent.ShareFile(file, mime, title))
        }.onFailure {
            emitMessage("خطا در تولید گزارش: ${it.message}")
        }
    }

    // --- Backup & Legacy Holoo .hdb Import ---
    fun exportBackup(context: Context, passphrase: String?) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                ir.holoonext.app.HolooApplication.cleanStaleExportCache(context)
                val bytes = JsonBackupManager.exportBytes(repository.db, passphrase)
                val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                val ext = if (!passphrase.isNullOrBlank()) "hplus" else "json"
                val file = File(dir, "holoo_plus_backup_${JalaliDate.today().formatNumeric(false).replace("/", "")}.$ext")
                file.writeBytes(bytes)
                file
            }
        }.onSuccess { file ->
            _events.emit(UiEvent.ShareFile(file, "application/octet-stream", "ذخیره فایل پشتیبان"))
        }.onFailure {
            emitMessage("خطا در پشتیبان‌گیری: ${it.message}")
        }
    }

    fun restoreBackup(context: Context, uri: Uri, passphrase: String?) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                val bytes = context.contentResolver.openInputStream(uri)?.use {
                    JsonBackupManager.readBoundedBytes(it)
                } ?: error("خطا در خواندن فایل")
                JsonBackupManager.restoreBytes(repository.db, bytes, passphrase)
            }
        }.onSuccess { count ->
            emitMessage("پشتیبان با موفقیت بازیابی شد (${JalaliDate.toPersianDigits(count.toString())} رکورد)")
        }.onFailure {
            emitMessage("خطا در بازیابی پشتیبان: ${it.message}")
        }
    }

    fun importLegacyHdb(context: Context, uri: Uri, sourceIsToman: Boolean) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                LegacyHdbImporter.importFromUri(context, uri, repository.db, sourceIsToman)
            }
        }.onSuccess { s ->
            emitMessage(
                "درون‌ریزی هلو ۵.۴ انجام شد: ${s.transactionsImported} تراکنش، ${s.checksImported} چک، ${s.loansImported} وام"
            )
        }.onFailure {
            emitMessage("خطا در درون‌ریزی .hdb: ${it.message}")
        }
    }

    class Factory(
        private val repository: FinanceRepository,
        private val preferences: AppPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(repository, preferences) as T
    }
}
