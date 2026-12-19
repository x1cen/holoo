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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.data.local.entity.CategoryType
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionSourceType
import ir.holoonext.app.data.local.entity.TransactionType
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.AmountKeypadSheet
import ir.holoonext.app.ui.components.EmptyStateCard
import ir.holoonext.app.ui.components.HolooSegmentedControl
import ir.holoonext.app.ui.components.JalaliDatePickerDialog
import ir.holoonext.app.ui.components.MoneyText
import ir.holoonext.app.ui.components.categoryIcon
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.parseHexColor
import ir.holoonext.app.ui.theme.tabularPersian
import java.time.LocalDate

@Composable
fun LedgerScreen(
    state: HolooUiState,
    onOpenSmsTriage: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onQuickAdd: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableIntStateOf(0) } // 0=All, 1=Expense, 2=Income, 3=Transfer
    var filterAccountId by remember { mutableStateOf<Long?>(null) }

    val catById = remember(state.categories) { state.categories.associateBy { it.id } }
    val accById = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val personById = remember(state.people) { state.people.associateBy { it.id } }

    val filtered = remember(state.transactions, query, filterType, filterAccountId) {
        state.transactions.filter { tx ->
            val typeOk = when (filterType) {
                1 -> tx.type == TransactionType.EXPENSE
                2 -> tx.type == TransactionType.INCOME
                3 -> tx.type == TransactionType.TRANSFER_IN || tx.type == TransactionType.TRANSFER_OUT
                else -> true
            }
            val accOk = filterAccountId == null || tx.accountId == filterAccountId
            val q = query.trim().lowercase()
            val textOk = q.isEmpty() ||
                tx.description.lowercase().contains(q) ||
                tx.tagsCsv.lowercase().contains(q) ||
                (tx.categoryId?.let { catById[it]?.title?.lowercase()?.contains(q) } == true) ||
                (tx.personId?.let { personById[it]?.name?.lowercase()?.contains(q) } == true)
            typeOk && accOk && textOk
        }
    }

    val grouped = remember(filtered) { filtered.groupBy { it.dateEpochDay } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("دفتر تراکنش‌ها", style = MaterialTheme.typography.headlineSmall)
            Surface(
                onClick = onOpenSmsTriage,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("صندوق پیامک", style = MaterialTheme.typography.labelLarge)
                    if (state.pendingSmsCount > 0) {
                        Badge { Text(JalaliDate.toPersianDigits(state.pendingSmsCount.toString())) }
                    }
                }
            }
        }

        // Search
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("جستجو در شرح، هشتگ، دسته‌بندی یا شخص...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )

        Spacer(Modifier.height(10.dp))

        // Type filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val labels = listOf("همه", "هزینه", "درآمد", "انتقال")
            items(labels.size, key = { "type_$it" }) { idx ->
                FilterChip(
                    selected = filterType == idx,
                    onClick = { filterType = idx },
                    label = { Text(labels[idx]) },
                )
            }
            items(state.accounts, key = { "acc_${it.id}" }) { acc ->
                FilterChip(
                    selected = filterAccountId == acc.id,
                    onClick = { filterAccountId = if (filterAccountId == acc.id) null else acc.id },
                    label = { Text(acc.title) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.SwapHoriz,
                title = "تراکنشی با این فیلتر پیدا نشد",
                subtitle = "فیلترها را پاک کنید یا تراکنش جدید ثبت نمایید.",
                actionLabel = "ثبت تراکنش",
                onAction = onQuickAdd,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                grouped.forEach { (epochDay, dayTxs) ->
                    item(key = "hdr_$epochDay") {
                        Text(
                            text = JalaliDate.fromEpochDay(epochDay).formatFullWithWeekday(state.prefs.persianDigits),
                            style = MaterialTheme.typography.labelLarge.tabularPersian(state.prefs.persianDigits),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(dayTxs, key = { it.id }) { tx ->
                        val cat = tx.categoryId?.let { catById[it] }
                        TransactionRowCard(
                            tx = tx,
                            categoryTitle = cat?.title,
                            categoryIconKey = cat?.iconKey ?: "category",
                            categoryColorHex = cat?.colorHex,
                            accountTitle = accById[tx.accountId]?.title,
                            unit = state.prefs.currencyUnit,
                            persianDigits = state.prefs.persianDigits,
                            masked = state.prefs.hideBalances,
                            onClick = { onEditTransaction(tx) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddTransactionSheet(
    state: HolooUiState,
    editing: TransactionEntity? = null,
    initialMode: Int = 0,
    onDismiss: () -> Unit,
    onSaveTransaction: (TransactionEntity) -> Unit,
    onSaveTransfer: (sourceId: Long, destId: Long, amountRials: Long, feeRials: Long, dateEpochDay: Long, desc: String) -> Unit,
    onUpdateTransferPair: (primaryId: Long, amountRials: Long, dateEpochDay: Long, desc: String) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditingTransfer = editing?.sourceType == TransactionSourceType.TRANSFER
    var mode by remember(editing?.id, initialMode) {
        mutableIntStateOf(
            when {
                isEditingTransfer -> 2
                editing?.type == TransactionType.INCOME -> 1
                editing != null -> 0
                else -> initialMode.coerceIn(0, 2)
            }
        )
    }
    var amountRials by remember { mutableLongStateOf(editing?.amountRials ?: 0L) }
    var feeRials by remember { mutableLongStateOf(0L) }
    var showKeypad by remember { mutableStateOf(editing == null) }
    var showFeeKeypad by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    var accountId by remember { mutableLongStateOf(editing?.accountId ?: state.accounts.firstOrNull()?.id ?: 0L) }
    var destAccountId by remember {
        mutableLongStateOf(
            state.accounts.firstOrNull { it.id != accountId }?.id ?: accountId
        )
    }
    var categoryId by remember { mutableStateOf(editing?.categoryId) }
    var personId by remember { mutableStateOf(editing?.personId) }
    var dateEpoch by remember { mutableLongStateOf(editing?.dateEpochDay ?: LocalDate.now().toEpochDay()) }
    var description by remember { mutableStateOf(editing?.description ?: "") }
    var tags by remember { mutableStateOf(editing?.tagsCsv ?: "") }

    val availableCats = remember(state.categories, mode) {
        val targetType = if (mode == 1) CategoryType.INCOME else CategoryType.EXPENSE
        state.categories.filter { it.type == targetType }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        isEditingTransfer -> "ویرایش انتقال وجه"
                        editing != null -> "ویرایش تراکنش"
                        else -> "ثبت سریع تراکنش"
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (editing != null && editing.sourceType != TransactionSourceType.CHECK && editing.sourceType != TransactionSourceType.LOAN_INSTALLMENT) {
                    TextButton(
                        onClick = {
                            onDeleteTransaction(editing.id)
                            onDismiss()
                        },
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("حذف", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (editing == null) {
                HolooSegmentedControl(
                    items = listOf("هزینه", "درآمد", "انتقال"),
                    selectedIndex = mode,
                    onSelect = { idx ->
                        mode = idx
                        categoryId = null
                    },
                    selectedColors = listOf(
                        HolooTheme.semantic.expense,
                        HolooTheme.semantic.income,
                        HolooTheme.semantic.transfer,
                    ),
                )
            }

            // Amount card (opens calculator keypad)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showKeypad = true },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("مبلغ", style = MaterialTheme.typography.labelMedium)
                        MoneyText(
                            rials = amountRials,
                            unit = state.prefs.currencyUnit,
                            persianDigits = state.prefs.persianDigits,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (amountRials > 0L) {
                            Text(
                                text = MoneyFormatter.toPersianWords(amountRials, state.prefs.currencyUnit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Icon(Icons.Rounded.Calculate, contentDescription = "ماشین‌حساب")
                }
            }

            // Account selector (hidden when editing an existing transfer pair)
            if (!isEditingTransfer) {
                Text(if (mode == 2) "حساب مبدأ" else "حساب", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.accounts.forEach { acc ->
                        FilterChip(
                            selected = accountId == acc.id,
                            onClick = {
                                accountId = acc.id
                                if (destAccountId == acc.id) {
                                    destAccountId = state.accounts.firstOrNull { it.id != acc.id }?.id ?: acc.id
                                }
                            },
                            label = { Text(acc.title) },
                        )
                    }
                }
            }

            if (mode == 2 && !isEditingTransfer) {
                if (state.accounts.size < 2) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = HolooTheme.semantic.warningContainer,
                    ) {
                        Text(
                            text = "برای انتقال وجه ابتدا یک حساب دوم از بخش حساب‌ها اضافه کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HolooTheme.semantic.onWarningContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    Text("حساب مقصد", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.accounts.filter { it.id != accountId }.forEach { acc ->
                            FilterChip(
                                selected = destAccountId == acc.id,
                                onClick = { destAccountId = acc.id },
                                label = { Text(acc.title) },
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFeeKeypad = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("کارمزد انتقال (اختیاری)", style = MaterialTheme.typography.bodyMedium)
                        MoneyText(
                            rials = feeRials,
                            unit = state.prefs.currencyUnit,
                            persianDigits = state.prefs.persianDigits,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else if (!isEditingTransfer) {
                Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableCats.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = if (categoryId == cat.id) null else cat.id },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(cat.iconKey),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = parseHexColor(cat.colorHex),
                                )
                            },
                            label = { Text(cat.title) },
                        )
                    }
                }

                if (state.people.isNotEmpty()) {
                    Text("شخص / طرف حساب (اختیاری)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.people.forEach { p ->
                            FilterChip(
                                selected = personId == p.id,
                                onClick = { personId = if (personId == p.id) null else p.id },
                                label = { Text(p.name) },
                            )
                        }
                    }
                }
            }

            // Date selector
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تاریخ", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = JalaliDate.fromEpochDay(dateEpoch).formatFullWithWeekday(state.prefs.persianDigits),
                        style = MaterialTheme.typography.labelLarge.tabularPersian(state.prefs.persianDigits),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("شرح / یادداشت") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            if (mode != 2) {
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("هشتگ‌ها (مثال: سفر، پروژه)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(0.35f)
                        .height(50.dp),
                ) {
                    Text("انصراف")
                }
                Button(
                    onClick = {
                        if (amountRials <= 0L) return@Button
                        if (isEditingTransfer && editing != null) {
                            onUpdateTransferPair(editing.id, amountRials, dateEpoch, description)
                        } else if (mode == 2 && editing == null) {
                            if (accountId == 0L || destAccountId == accountId) return@Button
                            onSaveTransfer(accountId, destAccountId, amountRials, feeRials, dateEpoch, description)
                        } else {
                            if (accountId == 0L) return@Button
                            val txType = if (mode == 1) TransactionType.INCOME else TransactionType.EXPENSE
                            onSaveTransaction(
                                (editing ?: TransactionEntity(
                                    type = txType,
                                    accountId = accountId,
                                    amountRials = amountRials,
                                    dateEpochDay = dateEpoch,
                                )).copy(
                                    type = txType,
                                    accountId = accountId,
                                    categoryId = categoryId,
                                    personId = personId,
                                    amountRials = amountRials,
                                    dateEpochDay = dateEpoch,
                                    description = description.trim(),
                                    tagsCsv = tags.trim(),
                                )
                            )
                        }
                        onDismiss()
                    },
                    enabled = amountRials > 0L && (isEditingTransfer || (accountId != 0L && (mode != 2 || (state.accounts.size >= 2 && destAccountId != accountId)))),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(if (editing != null) "به‌روزرسانی" else "ذخیره تراکنش")
                }
            }
        }
    }

    if (showKeypad) {
        AmountKeypadSheet(
            initialAmountRials = amountRials,
            unit = state.prefs.currencyUnit,
            persianDigits = state.prefs.persianDigits,
            title = "مبلغ تراکنش",
            onDismiss = { showKeypad = false },
            onConfirmRials = {
                amountRials = it
                showKeypad = false
            },
        )
    }

    if (showFeeKeypad) {
        AmountKeypadSheet(
            initialAmountRials = feeRials,
            unit = state.prefs.currencyUnit,
            persianDigits = state.prefs.persianDigits,
            title = "کارمزد انتقال",
            onDismiss = { showFeeKeypad = false },
            onConfirmRials = {
                feeRials = it
                showFeeKeypad = false
            },
        )
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialEpochDay = dateEpoch,
            persianDigits = state.prefs.persianDigits,
            onDismiss = { showDatePicker = false },
            onSelect = {
                dateEpoch = it
                showDatePicker = false
            },
        )
    }
}
