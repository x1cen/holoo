package ir.holoonext.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import ir.holoonext.app.data.local.entity.TransactionSplitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BankDao {
    @Query("SELECT * FROM banks ORDER BY isNeobank DESC, id ASC")
    fun observeAll(): Flow<List<BankEntity>>

    @Query("SELECT * FROM banks ORDER BY id ASC")
    suspend fun getAll(): List<BankEntity>

    @Query("SELECT * FROM banks WHERE code = :code LIMIT 1")
    suspend fun findByCode(code: String): BankEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<BankEntity>): List<Long>
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActive(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY isArchived ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AccountEntity): Long

    @Update
    suspend fun update(entity: AccountEntity)

    @Delete
    suspend fun delete(entity: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CategoryEntity>): List<Long>

    @Update
    suspend fun update(entity: CategoryEntity)

    @Delete
    suspend fun delete(entity: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY name ASC")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY id ASC")
    suspend fun getAll(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PersonEntity): Long

    @Update
    suspend fun update(entity: PersonEntity)

    @Delete
    suspend fun delete(entity: PersonEntity)

    @Query("DELETE FROM people")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay DESC, timestampMillis DESC, id DESC")
    fun observeInRange(startDay: Long, endDay: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getInRange(startDay: Long, endDay: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY dateEpochDay DESC, timestampMillis DESC, id DESC")
    fun observeByAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransactionEntity): Long

    @Update
    suspend fun update(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface TransactionSplitDao {
    @Query("SELECT * FROM transaction_splits WHERE transactionId = :txId")
    suspend fun getForTransaction(txId: Long): List<TransactionSplitEntity>

    @Query("SELECT * FROM transaction_splits")
    suspend fun getAll(): List<TransactionSplitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(splits: List<TransactionSplitEntity>)

    @Query("DELETE FROM transaction_splits WHERE transactionId = :txId")
    suspend fun deleteForTransaction(txId: Long)

    @Query("DELETE FROM transaction_splits")
    suspend fun deleteAll()
}

@Dao
interface CheckDao {
    @Query("SELECT * FROM checks ORDER BY dueEpochDay ASC, id DESC")
    fun observeAll(): Flow<List<CheckEntity>>

    @Query("SELECT * FROM checks ORDER BY id ASC")
    suspend fun getAll(): List<CheckEntity>

    @Query("SELECT * FROM checks WHERE status = :status AND dueEpochDay <= :maxDay ORDER BY dueEpochDay ASC")
    suspend fun getDueChecks(status: CheckStatus = CheckStatus.PENDING, maxDay: Long): List<CheckEntity>

    @Query("SELECT * FROM checks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CheckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CheckEntity): Long

    @Update
    suspend fun update(entity: CheckEntity)

    @Query("DELETE FROM checks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM checks")
    suspend fun deleteAll()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY isFinished ASC, id DESC")
    fun observeAllLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans ORDER BY id ASC")
    suspend fun getAllLoans(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getLoanById(id: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(entity: LoanEntity): Long

    @Update
    suspend fun updateLoan(entity: LoanEntity)

    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun deleteLoanById(id: Long)

    @Query("SELECT * FROM loan_installments ORDER BY dueEpochDay ASC, installmentIndex ASC")
    fun observeAllInstallments(): Flow<List<LoanInstallmentEntity>>

    @Query("SELECT * FROM loan_installments ORDER BY id ASC")
    suspend fun getAllInstallments(): List<LoanInstallmentEntity>

    @Query("SELECT * FROM loan_installments WHERE loanId = :loanId ORDER BY installmentIndex ASC")
    fun observeInstallmentsForLoan(loanId: Long): Flow<List<LoanInstallmentEntity>>

    @Query("SELECT * FROM loan_installments WHERE loanId = :loanId ORDER BY installmentIndex ASC")
    suspend fun getInstallmentsForLoan(loanId: Long): List<LoanInstallmentEntity>

    @Query("SELECT * FROM loan_installments WHERE id = :id LIMIT 1")
    suspend fun getInstallmentById(id: Long): LoanInstallmentEntity?

    @Query("SELECT * FROM loan_installments WHERE isPaid = 0 AND dueEpochDay <= :maxDay ORDER BY dueEpochDay ASC")
    suspend fun getDueInstallments(maxDay: Long): List<LoanInstallmentEntity>

    @Query("SELECT COUNT(*) FROM loan_installments WHERE loanId = :loanId AND isPaid = 0")
    suspend fun countUnpaid(loanId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallments(items: List<LoanInstallmentEntity>)

    @Update
    suspend fun updateInstallment(entity: LoanInstallmentEntity)

    @Query("DELETE FROM loan_installments WHERE loanId = :loanId")
    suspend fun deleteInstallmentsForLoan(loanId: Long)

    @Query("DELETE FROM loan_installments")
    suspend fun deleteAllInstallments()

    @Query("DELETE FROM loans")
    suspend fun deleteAllLoans()
}

@Dao
interface SmsQueueDao {
    @Query("SELECT * FROM sms_queue ORDER BY receivedMillis DESC, id DESC")
    fun observeAll(): Flow<List<SmsQueueEntity>>

    @Query("SELECT * FROM sms_queue ORDER BY id ASC")
    suspend fun getAll(): List<SmsQueueEntity>

    @Query("SELECT * FROM sms_queue WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SmsQueueEntity?

    @Query("SELECT COUNT(*) FROM sms_queue WHERE state = :state")
    fun observeCountByState(state: SmsQueueState = SmsQueueState.PENDING): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: SmsQueueEntity): Long

    @Update
    suspend fun update(entity: SmsQueueEntity)

    @Query("DELETE FROM sms_queue WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sms_queue")
    suspend fun deleteAll()

    @Query("SELECT * FROM sms_account_map")
    fun observeAccountMaps(): Flow<List<SmsAccountMapEntity>>

    @Query("SELECT * FROM sms_account_map")
    suspend fun getAccountMaps(): List<SmsAccountMapEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccountMap(entity: SmsAccountMapEntity)

    @Query("DELETE FROM sms_account_map")
    suspend fun deleteAllAccountMaps()
}

@Dao
interface PlanningDao {
    @Query("SELECT * FROM auto_rules ORDER BY id DESC")
    fun observeAutoRules(): Flow<List<AutoRuleEntity>>

    @Query("SELECT * FROM auto_rules ORDER BY id ASC")
    suspend fun getAutoRules(): List<AutoRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutoRule(rule: AutoRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutoRules(rules: List<AutoRuleEntity>)

    @Delete
    suspend fun deleteAutoRule(rule: AutoRuleEntity)

    @Query("DELETE FROM auto_rules")
    suspend fun deleteAllAutoRules()

    @Query("SELECT * FROM budgets ORDER BY jalaliYear DESC, jalaliMonth DESC")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    suspend fun getBudgets(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity): Long

    @Delete
    suspend fun deleteBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("SELECT * FROM savings_goals ORDER BY id DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY id ASC")
    suspend fun getGoals(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: SavingsGoalEntity): Long

    @Delete
    suspend fun deleteGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAllGoals()

    @Query("SELECT * FROM recurring_rules ORDER BY nextDueEpochDay ASC")
    fun observeRecurring(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules ORDER BY id ASC")
    suspend fun getRecurring(): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules WHERE isActive = 1 AND nextDueEpochDay <= :maxDay ORDER BY nextDueEpochDay ASC")
    suspend fun getDueRecurring(maxDay: Long): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurring(rule: RecurringRuleEntity): Long

    @Delete
    suspend fun deleteRecurring(rule: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAllRecurring()
}
