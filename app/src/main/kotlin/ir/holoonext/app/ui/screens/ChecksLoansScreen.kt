package ir.holoonext.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.loan.LoanCalculator
import ir.holoonext.app.core.loan.LoanRefundSchedule
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.data.local.entity.CheckEntity
import ir.holoonext.app.data.local.entity.CheckStatus
import ir.holoonext.app.data.local.entity.CheckType
import ir.holoonext.app.data.local.entity.LoanEntity
import ir.holoonext.app.data.local.entity.LoanInstallmentEntity
import ir.holoonext.app.data.local.entity.LoanType
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.AmountKeypadSheet
import ir.holoonext.app.ui.components.EmptyStateCard
import ir.holoonext.app.ui.components.HolooSegmentedControl
import ir.holoonext.app.ui.components.JalaliDatePickerDialog
import ir.holoonext.app.ui.components.MoneyText
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.tabularPersian
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecksLoansScreen(
    state: HolooUiState,
    onSaveCheck: (CheckEntity) -> Unit,
    onUpdateCheckStatus: (Long, CheckStatus) -> Unit,
    onDeleteCheck: (Long) -> Unit,
    onCreateLoan: (LoanEntity) -> Unit,
    onPayInstallment: (installmentId: Long, accountId: Long, payEpochDay: Long, includeFine: Boolean, customFine: Long?) -> Unit,
    onRevertInstallment: (Long) -> Unit,
    onFinishLoan: (Long) -> Unit,
    onDeleteLoan: (Long) -> Unit,
) {
    var segment by remember { mutableIntStateOf(0) } // 0=Checks, 1=Loans
    var showAddCheck by remember { mutableStateOf(false) }
    var activeCheck by remember { mutableStateOf<CheckEntity?>(null) }
    var showAddLoan by remember { mutableStateOf(false) }
    var activeLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var payingInstallment by remember { mutableStateOf<Pair<LoanEntity, LoanInstallmentEntity>?>(null) }

    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val accById = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val instsByLoan = remember(state.installments) { state.installments.groupBy { it.loanId } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("چک و وام", style = MaterialTheme.typography.headlineSmall)
            FilledTonalButton(onClick = { if (segment == 0) showAddCheck = true else showAddLoan = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (segment == 0) "چک جدید" else "وام جدید")
            }
        }

        HolooSegmentedControl(
            items = listOf(
                "چک‌ها (${JalaliDate.toPersianDigits(state.checks.size.toString())})",
                "وام و اقساط (${JalaliDate.toPersianDigits(state.loans.size.toString())})",
            ),
            selectedIndex = segment,
            onSelect = { segment = it },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(10.dp))

        if (segment == 0) {
            var typeFilter by remember { mutableStateOf<CheckType?>(null) }
            val filteredChecks = state.checks.filter { typeFilter == null || it.checkType == typeFilter }
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("همه") })
                FilterChip(selected = typeFilter == CheckType.PAYABLE, onClick = { typeFilter = CheckType.PAYABLE }, label = { Text("پرداختی") })
                FilterChip(selected = typeFilter == CheckType.RECEIVABLE, onClick = { typeFilter = CheckType.RECEIVABLE }, label = { Text("دریافتی") })
            }
            Spacer(Modifier.height(8.dp))
            if (filteredChecks.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.EventNote,
                    title = "چکی ثبت نشده است",
                    subtitle = "چک‌های صیادی دریافتی و پرداختی را با یادآور سررسید مدیریت کنید.",
                    actionLabel = "ثبت چک جدید",
                    onAction = { showAddCheck = true },
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredChecks, key = { it.id }) { chk ->
                        val isOverdue = chk.status == CheckStatus.PENDING && chk.dueEpochDay < todayEpoch
                        val statusColor = when (chk.status) {
                            CheckStatus.PASSED -> HolooTheme.semantic.income
                            CheckStatus.BOUNCED, CheckStatus.RETURNED -> HolooTheme.semantic.expense
                            CheckStatus.DEPOSITED -> HolooTheme.semantic.transfer
                            CheckStatus.PENDING -> if (isOverdue) HolooTheme.semantic.expense else HolooTheme.semantic.warning
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeCheck = chk },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${chk.checkType.labelFa} — ${chk.payeeName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            buildString {
                                                append(accById[chk.accountId]?.title ?: "-")
                                                if (chk.sayadId.isNotBlank()) append(" • صیاد ${chk.sayadId}")
                                                else if (chk.serialNumber.isNotBlank()) append(" • سریال ${chk.serialNumber}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    MoneyText(
                                        rials = chk.amountRials,
                                        unit = state.prefs.currencyUnit,
                                        persianDigits = state.prefs.persianDigits,
                                        masked = state.prefs.hideBalances,
                                        color = if (chk.checkType == CheckType.RECEIVABLE) HolooTheme.semantic.income else HolooTheme.semantic.expense,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "سررسید: ${JalaliDate.fromEpochDay(chk.dueEpochDay).formatLong(state.prefs.persianDigits)}" +
                                            if (chk.status == CheckStatus.PENDING) " (${JalaliDate.fromEpochDay(chk.dueEpochDay).formatDueRelative(persianDigits = state.prefs.persianDigits)})" else "",
                                        style = MaterialTheme.typography.labelSmall.tabularPersian(state.prefs.persianDigits),
                                        color = if (isOverdue) HolooTheme.semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = statusColor.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = chk.status.labelFa,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (state.loans.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalance,
                    title = "وامی ثبت نشده است",
                    subtitle = "اقساط ماهانه، هفتگی یا روزانه را با محاسبه دقیق جریمه دیرکرد (بدون خطای تغییر سال) مدیریت کنید.",
                    actionLabel = "ثبت وام جدید",
                    onAction = { showAddLoan = true },
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.loans, key = { it.id }) { loan ->
                        val loanInsts = instsByLoan[loan.id].orEmpty()
                        val paidCount = loanInsts.count { it.isPaid }
                        val totalCount = loanInsts.size.coerceAtLeast(1)
                        val progress = paidCount.toFloat() / totalCount.toFloat()
                        val remainingRials = loanInsts.filter { !it.isPaid }.sumOf { it.amountRials }
                        val hasOverdue = loanInsts.any { !it.isPaid && it.dueEpochDay < todayEpoch }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeLoan = loan },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(loan.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${loan.loanType.labelFa} • ${loan.refundType.labelFa}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (hasOverdue && !loan.isFinished) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = HolooTheme.semantic.expenseContainer,
                                        ) {
                                            Text(
                                                "قسط معوق",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HolooTheme.semantic.expense,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    } else if (loan.isFinished) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = HolooTheme.semantic.incomeContainer,
                                        ) {
                                            Text(
                                                "تسویه‌شده",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HolooTheme.semantic.income,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${JalaliDate.toPersianDigits(paidCount.toString())} از ${JalaliDate.toPersianDigits(totalCount.toString())} قسط پرداخت شده",
                                        style = MaterialTheme.typography.labelSmall.tabularPersian(state.prefs.persianDigits),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    MoneyText(
                                        rials = remainingRials,
                                        unit = state.prefs.currencyUnit,
                                        persianDigits = state.prefs.persianDigits,
                                        masked = state.prefs.hideBalances,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCheck) {
        AddCheckSheet(
            state = state,
            onDismiss = { showAddCheck = false },
            onSave = {
                onSaveCheck(it)
                showAddCheck = false
            },
        )
    }

    activeCheck?.let { chk ->
        CheckActionSheet(
            check = chk,
            state = state,
            onDismiss = { activeCheck = null },
            onStatus = { status ->
                onUpdateCheckStatus(chk.id, status)
                activeCheck = null
            },
            onDelete = {
                onDeleteCheck(chk.id)
                activeCheck = null
            },
        )
    }

    if (showAddLoan) {
        AddLoanSheet(
            state = state,
            onDismiss = { showAddLoan = false },
            onCreate = {
                onCreateLoan(it)
                showAddLoan = false
            },
        )
    }

    activeLoan?.let { loan ->
        val freshLoan = state.loans.firstOrNull { it.id == loan.id } ?: loan
        val insts = instsByLoan[freshLoan.id].orEmpty()
        LoanDetailSheet(
            loan = freshLoan,
            installments = insts,
            state = state,
            todayEpoch = todayEpoch,
            onDismiss = { activeLoan = null },
            onPay = { inst -> payingInstallment = freshLoan to inst },
            onRevert = onRevertInstallment,
            onFinishEarly = { onFinishLoan(freshLoan.id) },
            onDelete = {
                onDeleteLoan(freshLoan.id)
                activeLoan = null
            },
        )
    }

    payingInstallment?.let { (loan, inst) ->
        PayInstallmentSheet(
            loan = loan,
            installment = inst,
            state = state,
            onDismiss = { payingInstallment = null },
            onConfirm = { accId, payDay, includeFine, customFine ->
                onPayInstallment(inst.id, accId, payDay, includeFine, customFine)
                payingInstallment = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCheckSheet(
    state: HolooUiState,
    onDismiss: () -> Unit,
    onSave: (CheckEntity) -> Unit,
) {
    var checkType by remember { mutableStateOf(CheckType.PAYABLE) }
    var payee by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var sayad by remember { mutableStateOf("") }
    var amountRials by remember { mutableLongStateOf(0L) }
    var accountId by remember { mutableLongStateOf(state.accounts.firstOrNull()?.id ?: 0L) }
    var dueEpoch by remember { mutableLongStateOf(LocalDate.now().plusDays(15).toEpochDay()) }
    var showKeypad by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("ثبت چک جدید", style = MaterialTheme.typography.titleLarge)
            HolooSegmentedControl(
                items = CheckType.entries.map { it.labelFa },
                selectedIndex = CheckType.entries.indexOf(checkType),
                onSelect = { checkType = CheckType.entries[it] },
                selectedColors = listOf(HolooTheme.semantic.expense, HolooTheme.semantic.income),
            )
            OutlinedTextField(value = payee, onValueChange = { payee = it }, label = { Text("نام طرف حساب / در وجه") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showKeypad = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("مبلغ چک")
                    MoneyText(rials = amountRials, unit = state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.titleMedium)
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.accounts.forEach { acc ->
                    FilterChip(selected = accountId == acc.id, onClick = { accountId = acc.id }, label = { Text(acc.title) })
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row { Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("تاریخ سررسید") }
                    Text(JalaliDate.fromEpochDay(dueEpoch).formatLong(state.prefs.persianDigits), style = MaterialTheme.typography.labelLarge.tabularPersian(state.prefs.persianDigits))
                }
            }
            OutlinedTextField(value = sayad, onValueChange = { sayad = it.filter { c -> c.isDigit() }.take(16) }, label = { Text("شناسه صیادی ۱۶ رقمی (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = serial, onValueChange = { serial = it }, label = { Text("شماره سریال چک (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                onClick = {
                    if (payee.isNotBlank() && amountRials > 0L && accountId != 0L) {
                        onSave(
                            CheckEntity(
                                checkType = checkType,
                                accountId = accountId,
                                payeeName = payee.trim(),
                                amountRials = amountRials,
                                issueEpochDay = LocalDate.now().toEpochDay(),
                                dueEpochDay = dueEpoch,
                                serialNumber = serial.trim(),
                                sayadId = sayad.trim(),
                            )
                        )
                    }
                },
                enabled = payee.isNotBlank() && amountRials > 0L && accountId != 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("ذخیره چک") }
        }
    }
    if (showKeypad) {
        AmountKeypadSheet(amountRials, state.prefs.currencyUnit, state.prefs.persianDigits, "مبلغ چک", { showKeypad = false }) {
            amountRials = it; showKeypad = false
        }
    }
    if (showDatePicker) {
        JalaliDatePickerDialog(dueEpoch, state.prefs.persianDigits, "تاریخ سررسید چک", { showDatePicker = false }) {
            dueEpoch = it; showDatePicker = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckActionSheet(
    check: CheckEntity,
    state: HolooUiState,
    onDismiss: () -> Unit,
    onStatus: (CheckStatus) -> Unit,
    onDelete: () -> Unit,
) {
    val accTitle = remember(state.accounts, check.accountId) {
        state.accounts.firstOrNull { it.id == check.accountId }?.title ?: "-"
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("${check.checkType.labelFa} — ${check.payeeName}", style = MaterialTheme.typography.titleLarge)
            MoneyText(rials = check.amountRials, unit = state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = buildString {
                    append("سررسید: ${JalaliDate.fromEpochDay(check.dueEpochDay).formatLong(state.prefs.persianDigits)}")
                    append(" • حساب: $accTitle")
                    if (check.sayadId.isNotBlank()) append(" • صیاد ${check.sayadId}")
                    else if (check.serialNumber.isNotBlank()) append(" • سریال ${check.serialNumber}")
                },
                style = MaterialTheme.typography.bodySmall.tabularPersian(state.prefs.persianDigits),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("تغییر وضعیت چک:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CheckStatus.entries.forEach { st ->
                val selected = check.status == st
                if (selected) {
                    Button(onClick = { onStatus(st) }, modifier = Modifier.fillMaxWidth()) { Text("${st.labelFa} (فعلی)") }
                } else {
                    FilledTonalButton(onClick = { onStatus(st) }, modifier = Modifier.fillMaxWidth()) { Text(st.labelFa) }
                }
            }
            TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(4.dp))
                Text("حذف چک", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddLoanSheet(
    state: HolooUiState,
    onDismiss: () -> Unit,
    onCreate: (LoanEntity) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var loanType by remember { mutableStateOf(LoanType.PERSONAL_EXPENSE) }
    var refundType by remember { mutableStateOf(LoanRefundSchedule.MONTHLY) }
    var principalRials by remember { mutableLongStateOf(0L) }
    var installmentRials by remember { mutableLongStateOf(0L) }
    var countText by remember { mutableStateOf("12") }
    var fineRials by remember { mutableLongStateOf(0L) }
    var startEpoch by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var keypadTarget by remember { mutableIntStateOf(0) } // 1=principal, 2=inst, 3=fine
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("تعریف وام و جدول اقساط", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان وام (مثلاً وام مسکن)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            HolooSegmentedControl(
                items = LoanType.entries.map { it.labelFa },
                selectedIndex = LoanType.entries.indexOf(loanType),
                onSelect = { loanType = LoanType.entries[it] },
            )
            HolooSegmentedControl(
                items = LoanRefundSchedule.entries.map { it.labelFa },
                selectedIndex = LoanRefundSchedule.entries.indexOf(refundType),
                onSelect = { refundType = LoanRefundSchedule.entries[it] },
            )
            Surface(modifier = Modifier.fillMaxWidth().clickable { keypadTarget = 1 }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) {
                    Text("اصل مبلغ وام")
                    MoneyText(principalRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits)
                }
            }
            val parsedCount = countText.toIntOrNull()?.coerceAtLeast(1) ?: 1
            if (principalRials > 0L && installmentRials == 0L) {
                val suggested = principalRials / parsedCount
                FilterChip(
                    selected = false,
                    onClick = { installmentRials = suggested },
                    label = {
                        Text("محاسبه خودکار قسط: ${MoneyFormatter.formatAmount(suggested, state.prefs.currencyUnit, state.prefs.persianDigits)}")
                    },
                )
            }
            Surface(modifier = Modifier.fillMaxWidth().clickable { keypadTarget = 2 }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) {
                    Text("مبلغ هر قسط")
                    MoneyText(installmentRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits)
                }
            }
            OutlinedTextField(
                value = countText,
                onValueChange = { countText = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text("تعداد اقساط") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (installmentRials > 0L) {
                Text(
                    text = "مجموع بازپرداخت: ${MoneyFormatter.formatAmount(installmentRials * parsedCount, state.prefs.currencyUnit, state.prefs.persianDigits)}",
                    style = MaterialTheme.typography.labelMedium.tabularPersian(state.prefs.persianDigits),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Surface(modifier = Modifier.fillMaxWidth().clickable { keypadTarget = 3 }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) {
                    Text("جریمه دیرکرد روزانه (اختیاری)")
                    MoneyText(fineRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits)
                }
            }
            Surface(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) {
                    Text("تاریخ اولین قسط")
                    Text(JalaliDate.fromEpochDay(startEpoch).formatLong(state.prefs.persianDigits))
                }
            }
            Button(
                onClick = {
                    val cnt = countText.toIntOrNull()?.coerceAtLeast(1) ?: return@Button
                    val jStart = JalaliDate.fromEpochDay(startEpoch)
                    if (title.isNotBlank() && installmentRials > 0L) {
                        onCreate(
                            LoanEntity(
                                title = title.trim(),
                                loanType = loanType,
                                principalAmountRials = if (principalRials > 0L) principalRials else installmentRials * cnt,
                                installmentAmountRials = installmentRials,
                                installmentCount = cnt,
                                refundType = refundType,
                                refundInterval = 1,
                                jalaliDueDay = jStart.day,
                                startEpochDay = startEpoch,
                                dailyFineRials = fineRials,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && installmentRials > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("ایجاد وام و اقساط") }
        }
    }
    if (keypadTarget > 0) {
        val init = when (keypadTarget) { 1 -> principalRials; 2 -> installmentRials; else -> fineRials }
        val ttl = when (keypadTarget) { 1 -> "اصل مبلغ وام"; 2 -> "مبلغ هر قسط"; else -> "جریمه روزانه" }
        AmountKeypadSheet(init, state.prefs.currencyUnit, state.prefs.persianDigits, ttl, { keypadTarget = 0 }) {
            when (keypadTarget) { 1 -> principalRials = it; 2 -> installmentRials = it; else -> fineRials = it }
            keypadTarget = 0
        }
    }
    if (showDatePicker) {
        JalaliDatePickerDialog(startEpoch, state.prefs.persianDigits, "تاریخ اولین قسط", { showDatePicker = false }) {
            startEpoch = it; showDatePicker = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanDetailSheet(
    loan: LoanEntity,
    installments: List<LoanInstallmentEntity>,
    state: HolooUiState,
    todayEpoch: Long,
    onDismiss: () -> Unit,
    onPay: (LoanInstallmentEntity) -> Unit,
    onRevert: (Long) -> Unit,
    onFinishEarly: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(loan.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "اصل وام: ${MoneyFormatter.formatAmount(loan.principalAmountRials, state.prefs.currencyUnit, state.prefs.persianDigits)}",
                        style = MaterialTheme.typography.bodySmall.tabularPersian(state.prefs.persianDigits),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف وام", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (!loan.isFinished) {
                FilledTonalButton(onClick = onFinishEarly, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تسویه زودهنگام کل وام")
                }
                Spacer(Modifier.height(8.dp))
            }
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(installments, key = { it.id }) { inst ->
                    val overdue = !inst.isPaid && inst.dueEpochDay < todayEpoch
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            inst.isPaid -> HolooTheme.semantic.incomeContainer.copy(alpha = 0.45f)
                            overdue -> HolooTheme.semantic.expenseContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("قسط ${JalaliDate.toPersianDigits(inst.installmentIndex.toString())}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    JalaliDate.fromEpochDay(inst.dueEpochDay).formatLong(state.prefs.persianDigits),
                                    style = MaterialTheme.typography.labelSmall.tabularPersian(state.prefs.persianDigits),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MoneyText(inst.amountRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.labelLarge)
                                if (inst.isPaid) {
                                    IconButton(onClick = { onRevert(inst.id) }) {
                                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "لغو پرداخت")
                                    }
                                } else {
                                    Button(onClick = { onPay(inst) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                                        Text("پرداخت")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayInstallmentSheet(
    loan: LoanEntity,
    installment: LoanInstallmentEntity,
    state: HolooUiState,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, payEpochDay: Long, includeFine: Boolean, customFine: Long?) -> Unit,
) {
    var payEpoch by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var accountId by remember { mutableLongStateOf(state.accounts.firstOrNull()?.id ?: 0L) }
    var showDatePicker by remember { mutableStateOf(false) }
    val overdueDays = LoanCalculator.calculateOverdueDays(installment.dueEpochDay, payEpoch)
    val computedFine = LoanCalculator.calculateFineRials(installment.dueEpochDay, payEpoch, loan.dailyFineRials)
    var includeFine by remember(computedFine) { mutableStateOf(computedFine > 0L) }
    val totalPayRials = installment.amountRials + if (includeFine) computedFine else 0L

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("پرداخت قسط ${JalaliDate.toPersianDigits(installment.installmentIndex.toString())}", style = MaterialTheme.typography.titleLarge)
            MoneyText(totalPayRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.headlineSmall)
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تاریخ پرداخت")
                    }
                    Text(
                        JalaliDate.fromEpochDay(payEpoch).formatLong(state.prefs.persianDigits),
                        style = MaterialTheme.typography.labelLarge.tabularPersian(state.prefs.persianDigits),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (overdueDays > 0L) {
                Surface(shape = RoundedCornerShape(14.dp), color = HolooTheme.semantic.expenseContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                "${JalaliDate.toPersianDigits(overdueDays.toString())} روز تأخیر",
                                style = MaterialTheme.typography.labelLarge,
                                color = HolooTheme.semantic.expense,
                            )
                            Text(
                                "جریمه محاسبه‌شده: ${MoneyFormatter.formatAmount(computedFine, state.prefs.currencyUnit, state.prefs.persianDigits)}",
                                style = MaterialTheme.typography.bodySmall.tabularPersian(state.prefs.persianDigits),
                            )
                        }
                        Switch(checked = includeFine, onCheckedChange = { includeFine = it })
                    }
                }
            }
            Text("انتخاب حساب", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.accounts.forEach { acc ->
                    FilterChip(selected = accountId == acc.id, onClick = { accountId = acc.id }, label = { Text(acc.title) })
                }
            }
            Button(
                onClick = { if (accountId != 0L) onConfirm(accountId, payEpoch, includeFine, computedFine) },
                enabled = accountId != 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("تأیید و ثبت پرداخت (${MoneyFormatter.formatAmount(totalPayRials, state.prefs.currencyUnit, state.prefs.persianDigits)})") }
        }
    }
    if (showDatePicker) {
        JalaliDatePickerDialog(payEpoch, state.prefs.persianDigits, "تاریخ پرداخت قسط", { showDatePicker = false }) {
            payEpoch = it
            showDatePicker = false
        }
    }
}
