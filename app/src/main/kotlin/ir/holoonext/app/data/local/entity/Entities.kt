package ir.holoonext.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.holoonext.app.core.loan.LoanRefundSchedule
import ir.holoonext.app.core.sms.SmsDirection

enum class AccountType(val labelFa: String) {
    BANK("حساب بانکی"),
    CASH("نقدی"),
    WALLET("کیف پول"),
    GOLD_RESERVE("طلا و پس‌انداز"),
}

enum class CategoryType(val labelFa: String) {
    EXPENSE("هزینه"),
    INCOME("درآمد"),
    LOAN("وام و قسط"),
}

enum class TransactionType(val labelFa: String) {
    EXPENSE("هزینه"),
    INCOME("درآمد"),
    TRANSFER_OUT("انتقال خروجی"),
    TRANSFER_IN("انتقال ورودی"),
}

enum class TransactionSourceType(val labelFa: String) {
    MANUAL("دستی"),
    CHECK("چک"),
    OPENING("موجودی اولیه"),
    TRANSFER("انتقال وجه"),
    LOAN_INSTALLMENT("قسط وام"),
    SMS("پیامک بانکی"),
    RECURRING("دوره‌ای"),
    GOAL("هدف پس‌انداز"),
    DEBT_SETTLE("تسویه حساب"),
}

enum class CheckType(val labelFa: String) {
    PAYABLE("چک پرداختی"),
    RECEIVABLE("چک دریافتی"),
}

enum class CheckStatus(val labelFa: String) {
    PENDING("در انتظار"),
    PASSED("پاس‌شده"),
    BOUNCED("برگشتی"),
    RETURNED("عودت‌شده"),
    DEPOSITED("واگذارشده"),
}

enum class LoanType(val labelFa: String) {
    PERSONAL_EXPENSE("اقساط پرداختی"),
    CUSTOMER_INCOME("اقساط دریافتی"),
}

enum class SmsQueueState(val labelFa: String) {
    PENDING("در انتظار"),
    APPROVED("ثبت‌شده"),
    IGNORED("نادیده"),
    SNOOZED("تعویق"),
}

enum class RecurringFrequency(val labelFa: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
}

@Entity(tableName = "banks", indices = [Index(value = ["code"], unique = true)])
data class BankEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val persianName: String,
    val shortLabel: String,
    val brandHexStart: String,
    val brandHexEnd: String,
    val smsNumbersCsv: String = "",
    val isNeobank: Boolean = false,
)

@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(
            entity = BankEntity::class,
            parentColumns = ["id"],
            childColumns = ["bankId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [Index("bankId")]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val bankId: Long? = null,
    val accountType: AccountType = AccountType.BANK,
    val accountNumber: String = "",
    val cardNumber: String = "",
    val sheba: String = "",
    val openingBalanceRials: Long = 0L,
    val colorHex: String = "#0F766E",
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "categories",
    indices = [Index("parentId"), Index("type")]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val parentId: Long? = null,
    val type: CategoryType = CategoryType.EXPENSE,
    val iconKey: String = "category",
    val colorHex: String = "#0F766E",
    val sortOrder: Int = 0,
)

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val note: String = "",
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = PersonEntity::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("accountId"), Index("categoryId"), Index("personId"), Index("dateEpochDay"), Index("sourceType")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val sourceType: TransactionSourceType = TransactionSourceType.MANUAL,
    val accountId: Long,
    val categoryId: Long? = null,
    val personId: Long? = null,
    val amountRials: Long,
    val dateEpochDay: Long,
    val timestampMillis: Long = System.currentTimeMillis(),
    val description: String = "",
    val tagsCsv: String = "",
    val relatedTransactionId: Long? = null,
    val relatedEntityId: Long? = null,
    val smsQueueId: Long? = null,
)

@Entity(
    tableName = "transaction_splits",
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("transactionId"), Index("categoryId")]
)
data class TransactionSplitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val categoryId: Long,
    val personId: Long? = null,
    val amountRials: Long,
    val note: String = "",
)

@Entity(
    tableName = "checks",
    foreignKeys = [
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PersonEntity::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("accountId"), Index("personId"), Index("dueEpochDay"), Index("status")]
)
data class CheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val checkType: CheckType,
    val accountId: Long,
    val personId: Long? = null,
    val payeeName: String,
    val amountRials: Long,
    val issueEpochDay: Long,
    val dueEpochDay: Long,
    val serialNumber: String = "",
    val sayadId: String = "",
    val status: CheckStatus = CheckStatus.PENDING,
    val alarmEnabled: Boolean = true,
    val alarmDaysBefore: Int = 1,
    val linkedTransactionId: Long? = null,
    val note: String = "",
)

@Entity(
    tableName = "loans",
    indices = [Index("bankId"), Index("personId"), Index("categoryId")]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val loanType: LoanType = LoanType.PERSONAL_EXPENSE,
    val categoryId: Long? = null,
    val bankId: Long? = null,
    val personId: Long? = null,
    val principalAmountRials: Long, // Never mutated on payment (fixes Holoo 5.4 bug)
    val installmentAmountRials: Long,
    val installmentCount: Int,
    val refundType: LoanRefundSchedule = LoanRefundSchedule.MONTHLY,
    val refundInterval: Int = 1,
    val jalaliDueDay: Int = 1,
    val startEpochDay: Long,
    val dailyFineRials: Long = 0L,
    val alarmEnabled: Boolean = true,
    val isFinished: Boolean = false,
    val note: String = "",
)

@Entity(
    tableName = "loan_installments",
    foreignKeys = [
        ForeignKey(entity = LoanEntity::class, parentColumns = ["id"], childColumns = ["loanId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("loanId"), Index("dueEpochDay"), Index("isPaid")]
)
data class LoanInstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val installmentIndex: Int,
    val amountRials: Long,
    val dueEpochDay: Long,
    val isPaid: Boolean = false,
    val paidEpochDay: Long? = null,
    val accountId: Long? = null,
    val fineDays: Int = 0,
    val fineAmountRials: Long = 0L,
    val finePaid: Boolean = false,
    val linkedTransactionId: Long? = null,
)

@Entity(
    tableName = "sms_queue",
    indices = [Index(value = ["dedupeHash"], unique = true), Index("state"), Index("transactionEpochDay")]
)
data class SmsQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dedupeHash: String,
    val sender: String,
    val body: String,
    val receivedMillis: Long,
    val transactionEpochDay: Long,
    val bankId: Long? = null,
    val bankName: String,
    val direction: SmsDirection,
    val amountRials: Long,
    val remainingBalanceRials: Long? = null,
    val accountTail: String? = null,
    val caption: String = "",
    val suggestedCategoryId: Long? = null,
    val state: SmsQueueState = SmsQueueState.PENDING,
    val linkedTransactionId: Long? = null,
)

@Entity(tableName = "sms_account_map")
data class SmsAccountMapEntity(
    @PrimaryKey val accountTail: String,
    val accountId: Long,
)

@Entity(
    tableName = "auto_rules",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("categoryId")]
)
data class AutoRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val categoryId: Long,
    val directionFilter: SmsDirection? = null,
    val isEnabled: Boolean = true,
)

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["categoryId", "jalaliYear", "jalaliMonth"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val limitRials: Long,
    val alertPercent: Int = 80,
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetAmountRials: Long,
    val currentAmountRials: Long = 0L,
    val targetEpochDay: Long? = null,
    val iconKey: String = "savings",
    val colorHex: String = "#0F766E",
    val linkedAccountId: Long? = null,
)

@Entity(
    tableName = "recurring_rules",
    foreignKeys = [
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("accountId"), Index("nextDueEpochDay")]
)
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountRials: Long,
    val accountId: Long,
    val categoryId: Long? = null,
    val personId: Long? = null,
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val jalaliDayOfMonth: Int = 1,
    val nextDueEpochDay: Long,
    val isActive: Boolean = true,
    val note: String = "",
)
