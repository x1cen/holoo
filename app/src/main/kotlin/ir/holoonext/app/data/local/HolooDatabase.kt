package ir.holoonext.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import ir.holoonext.app.core.loan.LoanRefundSchedule
import ir.holoonext.app.core.sms.SmsDirection
import ir.holoonext.app.data.local.dao.AccountDao
import ir.holoonext.app.data.local.dao.BankDao
import ir.holoonext.app.data.local.dao.CategoryDao
import ir.holoonext.app.data.local.dao.CheckDao
import ir.holoonext.app.data.local.dao.LoanDao
import ir.holoonext.app.data.local.dao.PersonDao
import ir.holoonext.app.data.local.dao.PlanningDao
import ir.holoonext.app.data.local.dao.SmsQueueDao
import ir.holoonext.app.data.local.dao.TransactionDao
import ir.holoonext.app.data.local.dao.TransactionSplitDao
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.AutoRuleEntity
import ir.holoonext.app.data.local.entity.BankEntity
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

class HolooTypeConverters {
    @TypeConverter fun fromAccountType(v: AccountType): String = v.name
    @TypeConverter fun toAccountType(v: String): AccountType = AccountType.valueOf(v)

    @TypeConverter fun fromCategoryType(v: CategoryType): String = v.name
    @TypeConverter fun toCategoryType(v: String): CategoryType = CategoryType.valueOf(v)

    @TypeConverter fun fromTxType(v: TransactionType): String = v.name
    @TypeConverter fun toTxType(v: String): TransactionType = TransactionType.valueOf(v)

    @TypeConverter fun fromTxSource(v: TransactionSourceType): String = v.name
    @TypeConverter fun toTxSource(v: String): TransactionSourceType = TransactionSourceType.valueOf(v)

    @TypeConverter fun fromCheckType(v: CheckType): String = v.name
    @TypeConverter fun toCheckType(v: String): CheckType = CheckType.valueOf(v)

    @TypeConverter fun fromCheckStatus(v: CheckStatus): String = v.name
    @TypeConverter fun toCheckStatus(v: String): CheckStatus = CheckStatus.valueOf(v)

    @TypeConverter fun fromLoanType(v: LoanType): String = v.name
    @TypeConverter fun toLoanType(v: String): LoanType = LoanType.valueOf(v)

    @TypeConverter fun fromRefund(v: LoanRefundSchedule): String = v.name
    @TypeConverter fun toRefund(v: String): LoanRefundSchedule = LoanRefundSchedule.valueOf(v)

    @TypeConverter fun fromSmsDir(v: SmsDirection): String = v.name
    @TypeConverter fun toSmsDir(v: String): SmsDirection = SmsDirection.valueOf(v)

    @TypeConverter fun fromSmsState(v: SmsQueueState): String = v.name
    @TypeConverter fun toSmsState(v: String): SmsQueueState = SmsQueueState.valueOf(v)

    @TypeConverter fun fromFreq(v: RecurringFrequency): String = v.name
    @TypeConverter fun toFreq(v: String): RecurringFrequency = RecurringFrequency.valueOf(v)
}

@Database(
    entities = [
        BankEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        PersonEntity::class,
        TransactionEntity::class,
        TransactionSplitEntity::class,
        CheckEntity::class,
        LoanEntity::class,
        LoanInstallmentEntity::class,
        SmsQueueEntity::class,
        SmsAccountMapEntity::class,
        AutoRuleEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        RecurringRuleEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(HolooTypeConverters::class)
abstract class HolooDatabase : RoomDatabase() {
    abstract fun bankDao(): BankDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun personDao(): PersonDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionSplitDao(): TransactionSplitDao
    abstract fun checkDao(): CheckDao
    abstract fun loanDao(): LoanDao
    abstract fun smsQueueDao(): SmsQueueDao
    abstract fun planningDao(): PlanningDao

    companion object {
        private const val DB_NAME = "holoo_plus.db"

        fun create(context: Context): HolooDatabase =
            Room.databaseBuilder(context.applicationContext, HolooDatabase::class.java, DB_NAME)
                .build()
    }
}
