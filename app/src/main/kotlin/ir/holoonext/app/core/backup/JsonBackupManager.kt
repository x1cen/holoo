package ir.holoonext.app.core.backup

import androidx.room.withTransaction
import ir.holoonext.app.core.loan.LoanRefundSchedule
import ir.holoonext.app.core.security.BackupCrypto
import ir.holoonext.app.core.sms.SmsDirection
import ir.holoonext.app.data.local.HolooDatabase
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.AutoRuleEntity
import ir.holoonext.app.data.local.entity.BudgetEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CategoryType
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
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val accounts: List<AccountDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val people: List<PersonDto> = emptyList(),
    val transactions: List<TransactionDto> = emptyList(),
    val splits: List<SplitDto> = emptyList(),
    val checks: List<CheckDto> = emptyList(),
    val loans: List<LoanDto> = emptyList(),
    val loanInstallments: List<LoanInstallmentDto> = emptyList(),
    val smsQueue: List<SmsQueueDto> = emptyList(),
    val smsAccountMaps: List<SmsAccountMapDto> = emptyList(),
    val autoRules: List<AutoRuleDto> = emptyList(),
    val budgets: List<BudgetDto> = emptyList(),
    val goals: List<GoalDto> = emptyList(),
    val recurring: List<RecurringDto> = emptyList(),
)

@Serializable data class AccountDto(val id: Long, val title: String, val bankId: Long? = null, val accountType: String, val accountNumber: String = "", val cardNumber: String = "", val sheba: String = "", val openingBalanceRials: Long = 0, val colorHex: String = "#0F766E", val isArchived: Boolean = false, val sortOrder: Int = 0)
@Serializable data class CategoryDto(val id: Long, val title: String, val parentId: Long? = null, val type: String, val iconKey: String = "category", val colorHex: String = "#0F766E", val sortOrder: Int = 0)
@Serializable data class PersonDto(val id: Long, val name: String, val phone: String = "", val note: String = "")
@Serializable data class TransactionDto(val id: Long, val type: String, val sourceType: String, val accountId: Long, val categoryId: Long? = null, val personId: Long? = null, val amountRials: Long, val dateEpochDay: Long, val timestampMillis: Long, val description: String = "", val tagsCsv: String = "", val relatedTransactionId: Long? = null, val relatedEntityId: Long? = null, val smsQueueId: Long? = null)
@Serializable data class SplitDto(val id: Long, val transactionId: Long, val categoryId: Long, val personId: Long? = null, val amountRials: Long, val note: String = "")
@Serializable data class CheckDto(val id: Long, val checkType: String, val accountId: Long, val personId: Long? = null, val payeeName: String, val amountRials: Long, val issueEpochDay: Long, val dueEpochDay: Long, val serialNumber: String = "", val sayadId: String = "", val status: String, val alarmEnabled: Boolean = true, val alarmDaysBefore: Int = 1, val linkedTransactionId: Long? = null, val note: String = "")
@Serializable data class LoanDto(val id: Long, val title: String, val loanType: String, val categoryId: Long? = null, val bankId: Long? = null, val personId: Long? = null, val principalAmountRials: Long, val installmentAmountRials: Long, val installmentCount: Int, val refundType: String, val refundInterval: Int = 1, val jalaliDueDay: Int = 1, val startEpochDay: Long, val dailyFineRials: Long = 0, val alarmEnabled: Boolean = true, val isFinished: Boolean = false, val note: String = "")
@Serializable data class LoanInstallmentDto(val id: Long, val loanId: Long, val installmentIndex: Int, val amountRials: Long, val dueEpochDay: Long, val isPaid: Boolean = false, val paidEpochDay: Long? = null, val accountId: Long? = null, val fineDays: Int = 0, val fineAmountRials: Long = 0, val finePaid: Boolean = false, val linkedTransactionId: Long? = null)
@Serializable data class SmsQueueDto(val id: Long, val dedupeHash: String, val sender: String, val body: String, val receivedMillis: Long, val transactionEpochDay: Long, val bankId: Long? = null, val bankName: String, val direction: String, val amountRials: Long, val remainingBalanceRials: Long? = null, val accountTail: String? = null, val caption: String = "", val suggestedCategoryId: Long? = null, val state: String, val linkedTransactionId: Long? = null)
@Serializable data class SmsAccountMapDto(val accountTail: String, val accountId: Long)
@Serializable data class AutoRuleDto(val id: Long, val keyword: String, val categoryId: Long, val directionFilter: String? = null, val isEnabled: Boolean = true)
@Serializable data class BudgetDto(val id: Long, val categoryId: Long, val jalaliYear: Int, val jalaliMonth: Int, val limitRials: Long, val alertPercent: Int = 80)
@Serializable data class GoalDto(val id: Long, val title: String, val targetAmountRials: Long, val currentAmountRials: Long = 0, val targetEpochDay: Long? = null, val iconKey: String = "savings", val colorHex: String = "#0F766E", val linkedAccountId: Long? = null)
@Serializable data class RecurringDto(val id: Long, val title: String, val type: String, val amountRials: Long, val accountId: Long, val categoryId: Long? = null, val personId: Long? = null, val frequency: String, val jalaliDayOfMonth: Int = 1, val nextDueEpochDay: Long, val isActive: Boolean = true, val note: String = "")

object JsonBackupManager {
    const val MAX_BACKUP_BYTES = 25 * 1024 * 1024
    const val MAX_RECORDS_PER_TABLE = 200_000

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun readBoundedBytes(input: InputStream, maxBytes: Int = MAX_BACKUP_BYTES): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            require(total <= maxBytes) { "حجم فایل پشتیبان بیش از حد مجاز است" }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    suspend fun exportBytes(db: HolooDatabase, passphrase: String? = null): ByteArray {
        val payload = BackupPayload(
            accounts = db.accountDao().getAll().map { AccountDto(it.id, it.title, it.bankId, it.accountType.name, it.accountNumber, it.cardNumber, it.sheba, it.openingBalanceRials, it.colorHex, it.isArchived, it.sortOrder) },
            categories = db.categoryDao().getAll().map { CategoryDto(it.id, it.title, it.parentId, it.type.name, it.iconKey, it.colorHex, it.sortOrder) },
            people = db.personDao().getAll().map { PersonDto(it.id, it.name, it.phone, it.note) },
            transactions = db.transactionDao().getAll().map { TransactionDto(it.id, it.type.name, it.sourceType.name, it.accountId, it.categoryId, it.personId, it.amountRials, it.dateEpochDay, it.timestampMillis, it.description, it.tagsCsv, it.relatedTransactionId, it.relatedEntityId, it.smsQueueId) },
            splits = db.transactionSplitDao().getAll().map { SplitDto(it.id, it.transactionId, it.categoryId, it.personId, it.amountRials, it.note) },
            checks = db.checkDao().getAll().map { CheckDto(it.id, it.checkType.name, it.accountId, it.personId, it.payeeName, it.amountRials, it.issueEpochDay, it.dueEpochDay, it.serialNumber, it.sayadId, it.status.name, it.alarmEnabled, it.alarmDaysBefore, it.linkedTransactionId, it.note) },
            loans = db.loanDao().getAllLoans().map { LoanDto(it.id, it.title, it.loanType.name, it.categoryId, it.bankId, it.personId, it.principalAmountRials, it.installmentAmountRials, it.installmentCount, it.refundType.name, it.refundInterval, it.jalaliDueDay, it.startEpochDay, it.dailyFineRials, it.alarmEnabled, it.isFinished, it.note) },
            loanInstallments = db.loanDao().getAllInstallments().map { LoanInstallmentDto(it.id, it.loanId, it.installmentIndex, it.amountRials, it.dueEpochDay, it.isPaid, it.paidEpochDay, it.accountId, it.fineDays, it.fineAmountRials, it.finePaid, it.linkedTransactionId) },
            smsQueue = db.smsQueueDao().getAll().map { SmsQueueDto(it.id, it.dedupeHash, it.sender, it.body, it.receivedMillis, it.transactionEpochDay, it.bankId, it.bankName, it.direction.name, it.amountRials, it.remainingBalanceRials, it.accountTail, it.caption, it.suggestedCategoryId, it.state.name, it.linkedTransactionId) },
            smsAccountMaps = db.smsQueueDao().getAccountMaps().map { SmsAccountMapDto(it.accountTail, it.accountId) },
            autoRules = db.planningDao().getAutoRules().map { AutoRuleDto(it.id, it.keyword, it.categoryId, it.directionFilter?.name, it.isEnabled) },
            budgets = db.planningDao().getBudgets().map { BudgetDto(it.id, it.categoryId, it.jalaliYear, it.jalaliMonth, it.limitRials, it.alertPercent) },
            goals = db.planningDao().getGoals().map { GoalDto(it.id, it.title, it.targetAmountRials, it.currentAmountRials, it.targetEpochDay, it.iconKey, it.colorHex, it.linkedAccountId) },
            recurring = db.planningDao().getRecurring().map { RecurringDto(it.id, it.title, it.type.name, it.amountRials, it.accountId, it.categoryId, it.personId, it.frequency.name, it.jalaliDayOfMonth, it.nextDueEpochDay, it.isActive, it.note) },
        )
        val rawBytes = json.encodeToString(BackupPayload.serializer(), payload).toByteArray(Charsets.UTF_8)
        return if (!passphrase.isNullOrBlank()) BackupCrypto.encrypt(rawBytes, passphrase) else rawBytes
    }

    suspend fun restoreBytes(db: HolooDatabase, bytes: ByteArray, passphrase: String? = null): Int {
        require(bytes.size <= MAX_BACKUP_BYTES) { "حجم فایل پشتیبان بیش از حد مجاز است" }
        val rawBytes = if (BackupCrypto.isEncrypted(bytes)) {
            require(!passphrase.isNullOrBlank()) { "این فایل پشتیبان رمزگذاری شده است؛ رمز عبور را وارد کنید" }
            BackupCrypto.decrypt(bytes, passphrase)
        } else {
            bytes
        }
        require(rawBytes.size <= MAX_BACKUP_BYTES) { "حجم داده‌های رمزگشایی‌شده بیش از حد مجاز است" }
        val payload = json.decodeFromString(BackupPayload.serializer(), rawBytes.toString(Charsets.UTF_8))
        require(payload.schemaVersion in 1..1) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود" }

        // Validate all counts, enums, and amounts BEFORE wiping the existing database
        require(payload.categories.size <= MAX_RECORDS_PER_TABLE) { "تعداد دسته‌بندی‌ها بیش از حد مجاز است" }
        require(payload.people.size <= MAX_RECORDS_PER_TABLE) { "تعداد اشخاص بیش از حد مجاز است" }
        require(payload.accounts.size <= MAX_RECORDS_PER_TABLE) { "تعداد حساب‌ها بیش از حد مجاز است" }
        require(payload.transactions.size <= MAX_RECORDS_PER_TABLE) { "تعداد تراکنش‌ها بیش از حد مجاز است" }
        require(payload.splits.size <= MAX_RECORDS_PER_TABLE) { "تعداد سهم‌ها بیش از حد مجاز است" }
        require(payload.checks.size <= MAX_RECORDS_PER_TABLE) { "تعداد چک‌ها بیش از حد مجاز است" }
        require(payload.loans.size <= MAX_RECORDS_PER_TABLE) { "تعداد وام‌ها بیش از حد مجاز است" }
        require(payload.loanInstallments.size <= MAX_RECORDS_PER_TABLE) { "تعداد اقساط بیش از حد مجاز است" }
        require(payload.smsQueue.size <= MAX_RECORDS_PER_TABLE) { "تعداد پیامک‌ها بیش از حد مجاز است" }
        require(payload.smsAccountMaps.size <= MAX_RECORDS_PER_TABLE) { "تعداد نگاشت پیامک بیش از حد مجاز است" }
        require(payload.autoRules.size <= MAX_RECORDS_PER_TABLE) { "تعداد قوانین خودکار بیش از حد مجاز است" }
        require(payload.budgets.size <= MAX_RECORDS_PER_TABLE) { "تعداد بودجه‌ها بیش از حد مجاز است" }
        require(payload.goals.size <= MAX_RECORDS_PER_TABLE) { "تعداد اهداف بیش از حد مجاز است" }
        require(payload.recurring.size <= MAX_RECORDS_PER_TABLE) { "تعداد دوره‌ای‌ها بیش از حد مجاز است" }

        val categories = payload.categories.map { CategoryEntity(it.id, it.title, it.parentId, CategoryType.valueOf(it.type), it.iconKey, it.colorHex, it.sortOrder) }
        val people = payload.people.map { PersonEntity(it.id, it.name, it.phone, it.note) }
        val accounts = payload.accounts.map { AccountEntity(it.id, it.title, it.bankId, AccountType.valueOf(it.accountType), it.accountNumber, it.cardNumber, it.sheba, it.openingBalanceRials, it.colorHex, it.isArchived, it.sortOrder) }
        val transactions = payload.transactions.map {
            require(it.amountRials >= 0L) { "مبلغ تراکنش نامعتبر است" }
            TransactionEntity(it.id, TransactionType.valueOf(it.type), TransactionSourceType.valueOf(it.sourceType), it.accountId, it.categoryId, it.personId, it.amountRials, it.dateEpochDay, it.timestampMillis, it.description, it.tagsCsv, it.relatedTransactionId, it.relatedEntityId, it.smsQueueId)
        }
        val splits = payload.splits.map {
            require(it.amountRials >= 0L) { "مبلغ سهم نامعتبر است" }
            TransactionSplitEntity(it.id, it.transactionId, it.categoryId, it.personId, it.amountRials, it.note)
        }
        val checks = payload.checks.map {
            require(it.amountRials >= 0L) { "مبلغ چک نامعتبر است" }
            CheckEntity(it.id, CheckType.valueOf(it.checkType), it.accountId, it.personId, it.payeeName, it.amountRials, it.issueEpochDay, it.dueEpochDay, it.serialNumber, it.sayadId, CheckStatus.valueOf(it.status), it.alarmEnabled, it.alarmDaysBefore, it.linkedTransactionId, it.note)
        }
        val loans = payload.loans.map {
            require(it.principalAmountRials >= 0L && it.installmentAmountRials >= 0L) { "مبلغ وام نامعتبر است" }
            LoanEntity(it.id, it.title, LoanType.valueOf(it.loanType), it.categoryId, it.bankId, it.personId, it.principalAmountRials, it.installmentAmountRials, it.installmentCount, LoanRefundSchedule.valueOf(it.refundType), it.refundInterval, it.jalaliDueDay, it.startEpochDay, it.dailyFineRials, it.alarmEnabled, it.isFinished, it.note)
        }
        val installments = payload.loanInstallments.map {
            require(it.amountRials >= 0L && it.fineAmountRials >= 0L) { "مبلغ قسط نامعتبر است" }
            LoanInstallmentEntity(it.id, it.loanId, it.installmentIndex, it.amountRials, it.dueEpochDay, it.isPaid, it.paidEpochDay, it.accountId, it.fineDays, it.fineAmountRials, it.finePaid, it.linkedTransactionId)
        }
        val smsItems = payload.smsQueue.map {
            require(it.amountRials >= 0L) { "مبلغ پیامک نامعتبر است" }
            SmsQueueEntity(it.id, it.dedupeHash, it.sender, it.body, it.receivedMillis, it.transactionEpochDay, it.bankId, it.bankName, SmsDirection.valueOf(it.direction), it.amountRials, it.remainingBalanceRials, it.accountTail, it.caption, it.suggestedCategoryId, SmsQueueState.valueOf(it.state), it.linkedTransactionId)
        }
        val smsMaps = payload.smsAccountMaps.map { SmsAccountMapEntity(it.accountTail, it.accountId) }
        val autoRules = payload.autoRules.map { AutoRuleEntity(it.id, it.keyword, it.categoryId, it.directionFilter?.let(SmsDirection::valueOf), it.isEnabled) }
        val budgets = payload.budgets.map {
            require(it.limitRials >= 0L) { "سقف بودجه نامعتبر است" }
            BudgetEntity(it.id, it.categoryId, it.jalaliYear, it.jalaliMonth, it.limitRials, it.alertPercent)
        }
        val goals = payload.goals.map {
            require(it.targetAmountRials >= 0L && it.currentAmountRials >= 0L) { "مبلغ هدف نامعتبر است" }
            SavingsGoalEntity(it.id, it.title, it.targetAmountRials, it.currentAmountRials, it.targetEpochDay, it.iconKey, it.colorHex, it.linkedAccountId)
        }
        val recurring = payload.recurring.map {
            require(it.amountRials >= 0L) { "مبلغ تراکنش دوره‌ای نامعتبر است" }
            RecurringRuleEntity(it.id, it.title, TransactionType.valueOf(it.type), it.amountRials, it.accountId, it.categoryId, it.personId, RecurringFrequency.valueOf(it.frequency), it.jalaliDayOfMonth, it.nextDueEpochDay, it.isActive, it.note)
        }

        db.withTransaction {
            db.transactionSplitDao().deleteAll()
            db.transactionDao().deleteAll()
            db.checkDao().deleteAll()
            db.loanDao().deleteAllInstallments()
            db.loanDao().deleteAllLoans()
            db.smsQueueDao().deleteAll()
            db.smsQueueDao().deleteAllAccountMaps()
            db.planningDao().deleteAllAutoRules()
            db.planningDao().deleteAllBudgets()
            db.planningDao().deleteAllGoals()
            db.planningDao().deleteAllRecurring()
            db.personDao().deleteAll()
            db.categoryDao().deleteAll()
            db.accountDao().deleteAll()

            categories.forEach { db.categoryDao().insert(it) }
            people.forEach { db.personDao().insert(it) }
            accounts.forEach { db.accountDao().insert(it) }
            transactions.forEach { db.transactionDao().insert(it) }
            if (splits.isNotEmpty()) db.transactionSplitDao().insertAll(splits)
            checks.forEach { db.checkDao().insert(it) }
            loans.forEach { db.loanDao().insertLoan(it) }
            if (installments.isNotEmpty()) db.loanDao().insertInstallments(installments)
            smsItems.forEach { db.smsQueueDao().insertIgnore(it) }
            smsMaps.forEach { db.smsQueueDao().upsertAccountMap(it) }
            if (autoRules.isNotEmpty()) db.planningDao().insertAutoRules(autoRules)
            budgets.forEach { db.planningDao().upsertBudget(it) }
            goals.forEach { db.planningDao().upsertGoal(it) }
            recurring.forEach { db.planningDao().upsertRecurring(it) }
        }
        return transactions.size + checks.size + loans.size
    }
}
