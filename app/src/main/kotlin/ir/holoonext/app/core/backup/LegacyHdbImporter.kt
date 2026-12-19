package ir.holoonext.app.core.backup

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import ir.holoonext.app.core.loan.LoanRefundSchedule
import ir.holoonext.app.data.local.HolooDatabase
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CategoryType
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
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToLong

data class LegacyImportSummary(
    val accountsImported: Int,
    val categoriesImported: Int,
    val peopleImported: Int,
    val transactionsImported: Int,
    val checksImported: Int,
    val loansImported: Int,
)

/**
 * Safely imports legacy Holoo 5.4 SQLite `.hdb` backups into Holoo Plus Room DB.
 * Uses exact reverse-engineered column & enum mappings verified via REA 7.2.0:
 * - TargetType: 1=Manual, 2=Check, 3=OpeningBalance, 4=Transfer, 5=LoanPayment
 * - CheckType: 0=Payable, 1=Receivable
 * - CheckStatus: 0=Pending, 1=Passed, 2=Bounced, 3=Returned, 4=Deposited
 * - RefundType: 0=Daily, 1=Weekly, 2=Monthly
 */
object LegacyHdbImporter {
    const val MAX_HDB_BYTES = 50L * 1024L * 1024L
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val ALLOWED_TABLES = setOf(
        "Categories", "AccountDetails", "Checks", "Accounts", "Person", "Loans", "LoanPayments"
    )

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        db: HolooDatabase,
        sourceIsToman: Boolean = false,
    ): LegacyImportSummary {
        val tempFile = File(context.cacheDir, "legacy_import_${System.currentTimeMillis()}.db")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    val buf = ByteArray(8192)
                    val header = ByteArray(SQLITE_MAGIC.size)
                    var headerRead = 0
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        require(total <= MAX_HDB_BYTES) { "حجم فایل .hdb بیش از حد مجاز است" }
                        if (headerRead < SQLITE_MAGIC.size) {
                            val toCopy = minOf(n, SQLITE_MAGIC.size - headerRead)
                            System.arraycopy(buf, 0, header, headerRead, toCopy)
                            headerRead += toCopy
                            if (headerRead == SQLITE_MAGIC.size) {
                                require(header.contentEquals(SQLITE_MAGIC)) {
                                    "فایل انتخاب‌شده یک دیتابیس معتبر SQLite نیست"
                                }
                            }
                        }
                        output.write(buf, 0, n)
                    }
                    require(headerRead == SQLITE_MAGIC.size && header.contentEquals(SQLITE_MAGIC)) {
                        "فایل انتخاب‌شده یک دیتابیس معتبر SQLite نیست"
                    }
                }
            } ?: error("خطا در خواندن فایل .hdb")

            val legacyDb = SQLiteDatabase.openDatabase(
                tempFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            )
            return legacyDb.use { sdb ->
                val multiplier = if (sourceIsToman) 10L else 1L
                val existingTables = queryTables(sdb)
                require("Accounts" in existingTables && "AccountDetails" in existingTables) {
                    "ساختار فایل با پشتیبان هلو ۵.۴ همخوانی ندارد"
                }

                val accMap = mutableMapOf<Long, Long>()
                val catMap = mutableMapOf<Long, Long>()
                val personMap = mutableMapOf<Long, Long>()
                val loanMap = mutableMapOf<Long, Long>()
                var txCount = 0
                var checkCount = 0

                db.withTransaction {
                    // 1. People
                    if ("Person" in existingTables) {
                        sdb.rawQuery("SELECT ID, Name FROM Person", null).use { c ->
                            while (c.moveToNext()) {
                                val oldId = c.getLong(0)
                                val name = c.getStringOrEmpty(1).ifBlank { "شخص $oldId" }
                                personMap[oldId] = db.personDao().insert(PersonEntity(name = name))
                            }
                        }
                    }

                    // 2. Categories (2 passes for parent -> child ID remapping)
                    val pendingCats = mutableListOf<Triple<Long, Long?, CategoryEntity>>()
                    if ("Categories" in existingTables) {
                        val hasTypeId = hasColumn(sdb, "Categories", "TypeID")
                        val sql = if (hasTypeId) {
                            "SELECT ID, Title, ParentID, CategoryTypeID, TypeID FROM Categories ORDER BY ParentID ASC, ID ASC"
                        } else {
                            "SELECT ID, Title, ParentID, CategoryTypeID, CategoryTypeID FROM Categories ORDER BY ParentID ASC, ID ASC"
                        }
                        sdb.rawQuery(sql, null).use { c ->
                            while (c.moveToNext()) {
                                val oldId = c.getLong(0)
                                val title = c.getStringOrEmpty(1).trim().ifBlank { "دسته‌بندی" }
                                val oldParent = c.getLong(2).takeIf { it > 0L }
                                val typeId = c.getInt(4)
                                val catType = when (typeId) {
                                    1 -> CategoryType.INCOME
                                    2 -> CategoryType.LOAN
                                    else -> CategoryType.EXPENSE
                                }
                                pendingCats.add(
                                    Triple(oldId, oldParent, CategoryEntity(title = title, type = catType))
                                )
                            }
                        }
                        for ((oldId, oldParent, entity) in pendingCats) {
                            val newParent = oldParent?.let { catMap[it] }
                            catMap[oldId] = db.categoryDao().insert(entity.copy(parentId = newParent))
                        }
                    }

                    // 3. Accounts
                    val defaultBankId = db.bankDao().findByCode("cash")?.id
                    sdb.rawQuery("SELECT ID, Title, AccountNumber, BankID FROM Accounts", null).use { c ->
                        while (c.moveToNext()) {
                            val oldId = c.getLong(0)
                            val title = c.getStringOrEmpty(1).trim().ifBlank { "حساب $oldId" }
                            val number = c.getStringOrEmpty(2)
                            val oldBankId = c.getLong(3)
                            accMap[oldId] = db.accountDao().insert(
                                AccountEntity(
                                    title = title,
                                    bankId = defaultBankId,
                                    accountType = if (oldBankId > 0) AccountType.BANK else AccountType.CASH,
                                    accountNumber = number,
                                )
                            )
                        }
                    }
                    val fallbackAccId = accMap.values.firstOrNull() ?: db.accountDao().insert(
                        AccountEntity(title = "حساب هلو", bankId = defaultBankId, accountType = AccountType.CASH)
                    )

                    // 4. AccountDetails -> Transactions
                    val hasTargetType = hasColumn(sdb, "AccountDetails", "TargetType")
                    val txSql = if (hasTargetType) {
                        "SELECT ID, CategoryID, AccountID, Expense, Income, Date, Description, Person, DetailType, TargetType FROM AccountDetails"
                    } else {
                        "SELECT ID, CategoryID, AccountID, Expense, Income, Date, Description, Person, DetailType, 1 FROM AccountDetails"
                    }
                    sdb.rawQuery(txSql, null).use { c ->
                        while (c.moveToNext()) {
                            val catId = c.getLong(1).takeIf { it > 0 }?.let { catMap[it] }
                            val accId = accMap[c.getLong(2)] ?: fallbackAccId
                            val expense = (c.getDouble(3) * multiplier).roundToLong()
                            val income = (c.getDouble(4) * multiplier).roundToLong()
                            val dateEpoch = parseLegacyEpochDay(c.getStringOrEmpty(5))
                            val desc = c.getStringOrEmpty(6)
                            val personId = c.getLong(7).takeIf { it > 0 }?.let { personMap[it] }
                            val detailType = c.getInt(8) == 1
                            val targetType = c.getInt(9)

                            val amount = maxOf(income, expense)
                            if (amount <= 0L) continue
                            val txType = when {
                                targetType == 4 && detailType -> TransactionType.TRANSFER_IN
                                targetType == 4 && !detailType -> TransactionType.TRANSFER_OUT
                                income > 0L || detailType -> TransactionType.INCOME
                                else -> TransactionType.EXPENSE
                            }
                            val srcType = when (targetType) {
                                2 -> TransactionSourceType.CHECK
                                3 -> TransactionSourceType.OPENING
                                4 -> TransactionSourceType.TRANSFER
                                5 -> TransactionSourceType.LOAN_INSTALLMENT
                                else -> TransactionSourceType.MANUAL
                            }
                            db.transactionDao().insert(
                                TransactionEntity(
                                    type = txType,
                                    sourceType = srcType,
                                    accountId = accId,
                                    categoryId = catId,
                                    personId = personId,
                                    amountRials = amount,
                                    dateEpochDay = dateEpoch,
                                    description = desc,
                                )
                            )
                            txCount++
                        }
                    }

                    // 5. Checks
                    if ("Checks" in existingTables) {
                        val hasSerial = hasColumn(sdb, "Checks", "Serial")
                        val chkSql = if (hasSerial) {
                            "SELECT AccountID, IssueDate, DueDate, Amount, Payee, CheckType, CheckStatus, PersonID, Serial FROM Checks"
                        } else {
                            "SELECT AccountID, IssueDate, DueDate, Amount, Payee, CheckType, CheckStatus, PersonID, '' FROM Checks"
                        }
                        sdb.rawQuery(chkSql, null).use { c ->
                            while (c.moveToNext()) {
                                val accId = accMap[c.getLong(0)] ?: fallbackAccId
                                val issue = parseLegacyEpochDay(c.getStringOrEmpty(1))
                                val due = parseLegacyEpochDay(c.getStringOrEmpty(2))
                                val amount = (c.getDouble(3) * multiplier).roundToLong()
                                val payee = c.getStringOrEmpty(4)
                                val chkType = if (c.getInt(5) == 1) CheckType.RECEIVABLE else CheckType.PAYABLE
                                val status = when (c.getInt(6)) {
                                    1 -> CheckStatus.PASSED
                                    2 -> CheckStatus.BOUNCED
                                    3 -> CheckStatus.RETURNED
                                    4 -> CheckStatus.DEPOSITED
                                    else -> CheckStatus.PENDING
                                }
                                val personId = c.getLong(7).takeIf { it > 0 }?.let { personMap[it] }
                                val serial = c.getStringOrEmpty(8)
                                db.checkDao().insert(
                                    CheckEntity(
                                        checkType = chkType,
                                        accountId = accId,
                                        personId = personId,
                                        payeeName = payee.ifBlank { "بدون نام" },
                                        amountRials = amount,
                                        issueEpochDay = issue,
                                        dueEpochDay = due,
                                        serialNumber = serial,
                                        status = status,
                                    )
                                )
                                checkCount++
                            }
                        }
                    }

                    // 6. Loans & LoanPayments
                    if ("Loans" in existingTables) {
                        sdb.rawQuery(
                            "SELECT ID, Amount, PayAmount, CategoryID, LoanType, PersonID, DueDate, StartDate, Count, RefundType, RefundCount, Fine, IsFinished FROM Loans",
                            null
                        ).use { c ->
                            while (c.moveToNext()) {
                                val oldId = c.getLong(0)
                                val principal = (c.getDouble(1) * multiplier).roundToLong()
                                val payAmt = (c.getDouble(2) * multiplier).roundToLong()
                                val catId = c.getLong(3).takeIf { it > 0 }?.let { catMap[it] }
                                val loanType = if (c.getInt(4) == 1) LoanType.CUSTOMER_INCOME else LoanType.PERSONAL_EXPENSE
                                val personId = c.getLong(5).takeIf { it > 0 }?.let { personMap[it] }
                                val dueDay = c.getInt(6).coerceIn(1, 31)
                                val startEpoch = parseLegacyEpochDay(c.getStringOrEmpty(7))
                                val count = c.getInt(8).coerceAtLeast(1)
                                val refundType = when (c.getInt(9)) {
                                    0 -> LoanRefundSchedule.DAILY
                                    1 -> LoanRefundSchedule.WEEKLY
                                    else -> LoanRefundSchedule.MONTHLY
                                }
                                val interval = c.getInt(10).coerceAtLeast(1)
                                val fine = (c.getInt(11).toLong() * multiplier)
                                val finished = c.getInt(12) == 1
                                loanMap[oldId] = db.loanDao().insertLoan(
                                    LoanEntity(
                                        title = "وام هلو #$oldId",
                                        loanType = loanType,
                                        categoryId = catId,
                                        personId = personId,
                                        principalAmountRials = principal,
                                        installmentAmountRials = payAmt,
                                        installmentCount = count,
                                        refundType = refundType,
                                        refundInterval = interval,
                                        jalaliDueDay = dueDay,
                                        startEpochDay = startEpoch,
                                        dailyFineRials = fine,
                                        isFinished = finished,
                                    )
                                )
                            }
                        }
                    }

                    if ("LoanPayments" in existingTables) {
                        val idxCounter = mutableMapOf<Long, Int>()
                        val instList = mutableListOf<LoanInstallmentEntity>()
                        sdb.rawQuery(
                            "SELECT Amount, ParentID, AccountID, DueDate, IsPayed, PayedDate, FineAmount, FineDays, FinePayed FROM LoanPayments ORDER BY ParentID ASC, DueDate ASC",
                            null
                        ).use { c ->
                            while (c.moveToNext()) {
                                val newLoanId = loanMap[c.getLong(1)] ?: continue
                                val nextIdx = (idxCounter[newLoanId] ?: 0) + 1
                                idxCounter[newLoanId] = nextIdx
                                val isPaid = c.getInt(4) == 1
                                val paidStr = c.getStringOrEmpty(5)
                                instList.add(
                                    LoanInstallmentEntity(
                                        loanId = newLoanId,
                                        installmentIndex = nextIdx,
                                        amountRials = (c.getDouble(0) * multiplier).roundToLong(),
                                        dueEpochDay = parseLegacyEpochDay(c.getStringOrEmpty(3)),
                                        isPaid = isPaid,
                                        paidEpochDay = if (isPaid && paidStr.isNotBlank()) parseLegacyEpochDay(paidStr) else null,
                                        accountId = c.getLong(2).takeIf { it > 0 }?.let { accMap[it] },
                                        fineAmountRials = (c.getDouble(6) * multiplier).roundToLong(),
                                        fineDays = c.getInt(7),
                                        finePaid = c.getInt(8) == 1,
                                    )
                                )
                            }
                        }
                        if (instList.isNotEmpty()) db.loanDao().insertInstallments(instList)
                    }
                }

                LegacyImportSummary(
                    accountsImported = accMap.size,
                    categoriesImported = catMap.size,
                    peopleImported = personMap.size,
                    transactionsImported = txCount,
                    checksImported = checkCount,
                    loansImported = loanMap.size,
                )
            }
        } finally {
            runCatching { tempFile.delete() }
            runCatching { File("${tempFile.absolutePath}-wal").delete() }
            runCatching { File("${tempFile.absolutePath}-shm").delete() }
            runCatching { File("${tempFile.absolutePath}-journal").delete() }
        }
    }

    private fun queryTables(db: SQLiteDatabase): Set<String> {
        val set = mutableSetOf<String>()
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
            while (c.moveToNext()) set.add(c.getString(0))
        }
        return set
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean {
        require(table in ALLOWED_TABLES) { "جدول نامعتبر است" }
        db.rawQuery("PRAGMA table_info(\"$table\")", null).use { c ->
            while (c.moveToNext()) {
                if (c.getString(1).equals(column, ignoreCase = true)) return true
            }
        }
        return false
    }

    private fun Cursor.getStringOrEmpty(idx: Int): String =
        if (isNull(idx)) "" else getString(idx).orEmpty()

    private fun parseLegacyEpochDay(raw: String): Long {
        val clean = raw.trim().take(10)
        return runCatching { LocalDate.parse(clean).toEpochDay() }
            .getOrElse { LocalDate.now().toEpochDay() }
    }
}
