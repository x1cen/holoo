package ir.holoonext.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ir.holoonext.app.BuildConfig
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.data.local.ThemeMode
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.BudgetEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CategoryType
import ir.holoonext.app.data.local.entity.PersonEntity
import ir.holoonext.app.data.local.entity.RecurringFrequency
import ir.holoonext.app.data.local.entity.RecurringRuleEntity
import ir.holoonext.app.data.local.entity.SavingsGoalEntity
import ir.holoonext.app.data.local.entity.TransactionType
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.AmountKeypadSheet
import ir.holoonext.app.ui.components.EmptyStateCard
import ir.holoonext.app.ui.components.HolooSegmentedControl
import ir.holoonext.app.ui.components.MoneyText
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.tabularPersian
import java.time.LocalDate

@Composable
fun MoreHubScreen(
    state: HolooUiState,
    onOpenSms: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenAccountsCats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("امکانات و مدیریت", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
        }
        item { HubItem(Icons.Rounded.Sms, "صندوق پیامک بانکی", "تحلیل آفلاین پیامک بیش از ۲۵ بانک ایرانی و قوانین خودکار", onOpenSms) }
        item { HubItem(Icons.Rounded.Savings, "بودجه، اهداف و دوره‌ای‌ها", "مدیریت سقف هزینه ماهانه، پس‌انداز هدفمند و قبوض تکراری", onOpenPlanning) }
        item { HubItem(Icons.Rounded.People, "اشخاص و دنگ/طلب", "تراز بدهکاری و بستانکاری و تسویه حساب تک‌لمسی", onOpenPeople) }
        item { HubItem(Icons.Rounded.AccountBalanceWallet, "حساب‌ها و دسته‌بندی‌ها", "مدیریت کارت‌های بانکی، کیف پول و درخت دسته‌بندی", onOpenAccountsCats) }
        item { HubItem(Icons.Rounded.Settings, "تنظیمات و خزانه امنیت", "ریال/تومان، تم تاریک، قفل بیومتریک، پشتیبان AES-256 و انتقال از هلو ۵.۴", onOpenSettings) }
        item {
            Spacer(Modifier.height(6.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "هلو پلاس کاملاً آفلاین و بدون مجوز اینترنت کار می‌کند. تمامی اطلاعات مالی شما فقط روی دستگاه خودتان ذخیره می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun HubItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanningScreen(
    state: HolooUiState,
    onBack: () -> Unit,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onContributeGoal: (goalId: Long, amountRials: Long, sourceAccountId: Long?) -> Unit,
    onSaveRecurring: (RecurringRuleEntity) -> Unit,
    onDeleteRecurring: (RecurringRuleEntity) -> Unit,
    onPostRecurring: (RecurringRuleEntity) -> Unit,
) {
    var showAddBudget by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddRecurring by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopSubBar("بودجه، اهداف و دوره‌ای‌ها", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("بودجه ماهانه (${state.selectedMonth.formatMonthYear(state.prefs.persianDigits)})", "افزودن", { showAddBudget = true }) }
            if (state.budgetProgress.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
                        title = "بودجه‌ای تعریف نشده",
                        subtitle = "برای کنترل هزینه‌های هر دسته‌بندی سقف ماهانه بگذارید.",
                        actionLabel = "افزودن بودجه",
                        onAction = { showAddBudget = true },
                    )
                }
            } else {
                items(state.budgetProgress, key = { "b_${it.budget.id}" }) { bp ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(bp.categoryTitle, style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onDeleteBudget(bp.budget) }) { Icon(Icons.Rounded.DeleteOutline, null) }
                            }
                            LinearProgressIndicator(
                                progress = { bp.ratio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (bp.isExceeded) HolooTheme.semantic.expense else MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                MoneyText(bp.spentRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.labelSmall)
                                MoneyText(bp.budget.limitRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            item { SectionHeader("اهداف پس‌انداز", "افزودن", { showAddGoal = true }) }
            if (state.goals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
                        title = "هدف پس‌اندازی نیست",
                        subtitle = "مثلاً صندوق اضطراری یا سفر نوروز تعریف کنید.",
                        actionLabel = "افزودن هدف",
                        onAction = { showAddGoal = true },
                    )
                }
            } else {
                items(state.goals, key = { "g_${it.id}" }) { goal ->
                    val ratio = if (goal.targetAmountRials > 0L) (goal.currentAmountRials.toFloat() / goal.targetAmountRials.toFloat()).coerceIn(0f, 1f) else 0f
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(goal.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalButton(onClick = { contributingGoal = goal }) { Text("واریز") }
                                    IconButton(onClick = { onDeleteGoal(goal) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف هدف") }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                MoneyText(goal.currentAmountRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.labelSmall)
                                MoneyText(goal.targetAmountRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            item { SectionHeader("تراکنش‌های دوره‌ای", "افزودن", { showAddRecurring = true }) }
            items(state.recurringRules, key = { "r_${it.id}" }) { rule ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${rule.type.labelFa} • ${rule.frequency.labelFa} • سررسید: ${JalaliDate.fromEpochDay(rule.nextDueEpochDay).formatShort(state.prefs.persianDigits)}",
                                style = MaterialTheme.typography.labelSmall.tabularPersian(state.prefs.persianDigits),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = { onPostRecurring(rule) }) { Text("ثبت الان") }
                            IconButton(onClick = { onDeleteRecurring(rule) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف") }
                        }
                    }
                }
            }
        }
    }

    if (showAddBudget) {
        var catId by remember { mutableStateOf(state.categories.firstOrNull { it.type == CategoryType.EXPENSE }?.id ?: 0L) }
        var limitRials by remember { mutableLongStateOf(0L) }
        var showKp by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showAddBudget = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("بودجه ماهانه جدید", style = MaterialTheme.typography.titleLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.categories.filter { it.type == CategoryType.EXPENSE }.forEach { c ->
                        FilterChip(selected = catId == c.id, onClick = { catId = c.id }, label = { Text(c.title) })
                    }
                }
                Surface(Modifier.fillMaxWidth().clickable { showKp = true }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) {
                        Text("سقف ماهانه")
                        MoneyText(limitRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits)
                    }
                }
                Button(
                    onClick = {
                        if (catId != 0L && limitRials > 0L) {
                            onSaveBudget(BudgetEntity(categoryId = catId, jalaliYear = state.selectedMonth.year, jalaliMonth = state.selectedMonth.month, limitRials = limitRials))
                            showAddBudget = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("ذخیره بودجه") }
            }
        }
        if (showKp) AmountKeypadSheet(limitRials, state.prefs.currencyUnit, state.prefs.persianDigits, "سقف بودجه", { showKp = false }) { limitRials = it; showKp = false }
    }

    if (showAddGoal) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableLongStateOf(0L) }
        var showKp by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showAddGoal = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("هدف پس‌انداز جدید", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان هدف") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Surface(Modifier.fillMaxWidth().clickable { showKp = true }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) { Text("مبلغ هدف"); MoneyText(target, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits) }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank() && target > 0L) { onSaveGoal(SavingsGoalEntity(title = title.trim(), targetAmountRials = target)); showAddGoal = false }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("ذخیره هدف") }
            }
        }
        if (showKp) AmountKeypadSheet(target, state.prefs.currencyUnit, state.prefs.persianDigits, "مبلغ هدف", { showKp = false }) { target = it; showKp = false }
    }

    contributingGoal?.let { goal ->
        AmountKeypadSheet(0L, state.prefs.currencyUnit, state.prefs.persianDigits, "واریز به ${goal.title}", { contributingGoal = null }) { amt ->
            onContributeGoal(goal.id, amt, state.accounts.firstOrNull()?.id)
            contributingGoal = null
        }
    }

    if (showAddRecurring) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableLongStateOf(0L) }
        var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
        var freq by remember { mutableStateOf(RecurringFrequency.MONTHLY) }
        var accId by remember { mutableLongStateOf(state.accounts.firstOrNull()?.id ?: 0L) }
        var showKp by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showAddRecurring = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("تراکنش دوره‌ای جدید", style = MaterialTheme.typography.titleLarge)
                HolooSegmentedControl(
                    items = listOf("هزینه", "درآمد"),
                    selectedIndex = if (txType == TransactionType.INCOME) 1 else 0,
                    onSelect = { txType = if (it == 1) TransactionType.INCOME else TransactionType.EXPENSE },
                    selectedColors = listOf(HolooTheme.semantic.expense, HolooTheme.semantic.income),
                )
                HolooSegmentedControl(
                    items = RecurringFrequency.entries.map { it.labelFa },
                    selectedIndex = RecurringFrequency.entries.indexOf(freq),
                    onSelect = { freq = RecurringFrequency.entries[it] },
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان (مثلاً اجاره یا اینترنت)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.accounts.forEach { acc ->
                        FilterChip(selected = accId == acc.id, onClick = { accId = acc.id }, label = { Text(acc.title) })
                    }
                }
                Surface(Modifier.fillMaxWidth().clickable { showKp = true }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) { Text("مبلغ"); MoneyText(amount, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits) }
                }
                Button(
                    onClick = {
                        if (accId != 0L && title.isNotBlank() && amount > 0L) {
                            val today = JalaliDate.today()
                            onSaveRecurring(
                                RecurringRuleEntity(
                                    title = title.trim(),
                                    type = txType,
                                    amountRials = amount,
                                    accountId = accId,
                                    frequency = freq,
                                    jalaliDayOfMonth = today.day,
                                    nextDueEpochDay = LocalDate.now().toEpochDay(),
                                )
                            )
                            showAddRecurring = false
                        }
                    },
                    enabled = accId != 0L && title.isNotBlank() && amount > 0L,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("ذخیره") }
            }
        }
        if (showKp) AmountKeypadSheet(amount, state.prefs.currencyUnit, state.prefs.persianDigits, "مبلغ دوره‌ای", { showKp = false }) { amount = it; showKp = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleDebtsScreen(
    state: HolooUiState,
    onBack: () -> Unit,
    onSavePerson: (PersonEntity) -> Unit,
    onDeletePerson: (PersonEntity) -> Unit,
    onSettle: (PersonEntity, Long, Long) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopSubBar("اشخاص و دنگ/طلب", onBack, actionIcon = Icons.Rounded.Add, onAction = { showAdd = true })
        if (state.personBalances.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.People,
                title = "شخصی ثبت نشده است",
                subtitle = "طرف حساب‌ها را اضافه کنید تا میزان طلب و بدهی شما خودکار محاسبه شود.",
                actionLabel = "افزودن شخص",
                onAction = { showAdd = true },
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.personBalances, key = { it.person.id }) { pb ->
                    val statusLabel = when { pb.netRials > 0L -> "طلب شما"; pb.netRials < 0L -> "بدهی شما"; else -> "تسویه" }
                    val statusColor = when { pb.netRials > 0L -> HolooTheme.semantic.income; pb.netRials < 0L -> HolooTheme.semantic.expense; else -> MaterialTheme.colorScheme.onSurfaceVariant }
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column {
                                Text(pb.person.name, style = MaterialTheme.typography.titleMedium)
                                Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = statusColor)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MoneyText(kotlin.math.abs(pb.netRials), state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, color = statusColor, style = MaterialTheme.typography.titleSmall)
                                if (pb.netRials != 0L && state.accounts.isNotEmpty()) {
                                    FilledTonalButton(onClick = { onSettle(pb.person, pb.netRials, state.accounts.first().id) }) { Text("تسویه") }
                                } else if (pb.netRials == 0L) {
                                    IconButton(onClick = { onDeletePerson(pb.person) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف شخص")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showAdd = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("افزودن شخص جدید", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام و نام خانوادگی") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = { if (name.isNotBlank()) { onSavePerson(PersonEntity(name = name.trim(), phone = phone.trim())); showAdd = false } }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsCategoriesScreen(
    state: HolooUiState,
    onBack: () -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
) {
    var showAddAcc by remember { mutableStateOf(false) }
    var editingAcc by remember { mutableStateOf<AccountEntity?>(null) }
    var showAddCat by remember { mutableStateOf(false) }
    val bankById = remember(state.banks) { state.banks.associateBy { it.id } }
    val rootCategories = remember(state.categories) { state.categories.filter { it.parentId == null } }
    val childrenByParent = remember(state.categories) { state.categories.groupBy { it.parentId } }

    Column(Modifier.fillMaxSize()) {
        TopSubBar("حساب‌ها و دسته‌بندی‌ها", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("حساب‌های بانکی و کیف پول‌ها", "حساب جدید", { editingAcc = null; showAddAcc = true }) }
            items(state.accountBalances, key = { "ac_${it.account.id}" }) { ab ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { editingAcc = ab.account; showAddAcc = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column {
                            Text(ab.account.title, style = MaterialTheme.typography.titleSmall)
                            Text(ab.account.bankId?.let { bankById[it]?.persianName } ?: ab.account.accountType.labelFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        MoneyText(ab.balanceRials, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, masked = state.prefs.hideBalances, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            item { SectionHeader("دسته‌بندی‌ها (${JalaliDate.toPersianDigits(state.categories.size.toString())})", "دسته جدید", { showAddCat = true }) }
            items(rootCategories, key = { "ct_${it.id}" }) { cat ->
                val children = childrenByParent[cat.id].orEmpty()
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${cat.title} (${cat.type.labelFa})", style = MaterialTheme.typography.titleSmall)
                            if (children.isNotEmpty()) {
                                Text(children.joinToString(" • ") { it.title }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (children.isEmpty()) {
                            IconButton(onClick = { onDeleteCategory(cat) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف دسته‌بندی")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAcc) {
        val current = editingAcc
        var title by remember(current?.id) { mutableStateOf(current?.title ?: "") }
        var card by remember(current?.id) { mutableStateOf(current?.cardNumber ?: "") }
        var bankId by remember(current?.id) { mutableStateOf(current?.bankId ?: state.banks.firstOrNull()?.id) }
        var opening by remember(current?.id) { mutableLongStateOf(current?.openingBalanceRials ?: 0L) }
        var showKp by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showAddAcc = false; editingAcc = null }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(if (current != null) "ویرایش حساب" else "افزودن حساب / کارت جدید", style = MaterialTheme.typography.titleLarge)
                    if (current != null && state.accounts.size > 1) {
                        IconButton(onClick = { onDeleteAccount(current); showAddAcc = false; editingAcc = null }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف حساب", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان حساب (مثلاً بلوبانک اصلی)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("انتخاب بانک", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.banks.forEach { b ->
                        FilterChip(selected = bankId == b.id, onClick = { bankId = b.id }, label = { Text(b.shortLabel) })
                    }
                }
                OutlinedTextField(value = card, onValueChange = { card = it.filter { c -> c.isDigit() }.take(16) }, label = { Text("شماره کارت (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Surface(Modifier.fillMaxWidth().clickable { showKp = true }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) { Text("موجودی اولیه"); MoneyText(opening, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits) }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveAccount(
                                (current ?: AccountEntity(title = title.trim(), accountType = AccountType.BANK)).copy(
                                    title = title.trim(),
                                    bankId = bankId,
                                    cardNumber = card,
                                    openingBalanceRials = opening,
                                )
                            )
                            showAddAcc = false
                            editingAcc = null
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (current != null) "به‌روزرسانی حساب" else "ذخیره حساب") }
            }
        }
        if (showKp) AmountKeypadSheet(opening, state.prefs.currencyUnit, state.prefs.persianDigits, "موجودی اولیه", { showKp = false }) { opening = it; showKp = false }
    }

    if (showAddCat) {
        var title by remember { mutableStateOf("") }
        var catType by remember { mutableStateOf(CategoryType.EXPENSE) }
        ModalBottomSheet(onDismissRequest = { showAddCat = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("دسته‌بندی جدید", style = MaterialTheme.typography.titleLarge)
                HolooSegmentedControl(
                    items = listOf("هزینه", "درآمد"),
                    selectedIndex = if (catType == CategoryType.INCOME) 1 else 0,
                    onSelect = { catType = if (it == 1) CategoryType.INCOME else CategoryType.EXPENSE },
                    selectedColors = listOf(HolooTheme.semantic.expense, HolooTheme.semantic.income),
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان دسته‌بندی") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        if (title.isNotBlank()) { onSaveCategory(CategoryEntity(title = title.trim(), type = catType)); showAddCat = false }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("ذخیره") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsVaultScreen(
    state: HolooUiState,
    onBack: () -> Unit,
    onSetCurrency: (CurrencyUnit) -> Unit,
    onSetPersianDigits: (Boolean) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetDynamicColors: (Boolean) -> Unit,
    onSetScreenshotProtection: (Boolean) -> Unit,
    onSetReminders: (Boolean) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onSetPin: (String?) -> Unit,
    onExportBackup: (passphrase: String?) -> Unit,
    onRestoreBackup: (Uri, passphrase: String?) -> Unit,
    onImportLegacyHdb: (Uri, sourceIsToman: Boolean) -> Unit,
) {
    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingHdbUri by remember { mutableStateOf<Uri?>(null) }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }
    val hdbLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingHdbUri = uri
    }

    Column(Modifier.fillMaxSize()) {
        TopSubBar("تنظیمات و خزانه امنیت", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingGroup("نمایش و واحد پول") {
                    Text("واحد پول (بدون تغییر مقادیر دیتابیس)", style = MaterialTheme.typography.labelLarge)
                    HolooSegmentedControl(
                        items = CurrencyUnit.entries.map { it.labelFa },
                        selectedIndex = CurrencyUnit.entries.indexOf(state.prefs.currencyUnit),
                        onSelect = { onSetCurrency(CurrencyUnit.entries[it]) },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("پوسته نمایش", style = MaterialTheme.typography.labelLarge)
                    HolooSegmentedControl(
                        items = listOf("سیستم", "روشن", "تاریک"),
                        selectedIndex = ThemeMode.entries.indexOf(state.prefs.themeMode),
                        onSelect = { onSetTheme(ThemeMode.entries[it]) },
                    )
                    ToggleRow("ارقام فارسی", "نمایش هم‌عرض اعداد فارسی (tnum, ss01)", state.prefs.persianDigits, onSetPersianDigits)
                    ToggleRow("رنگ‌های پویا (Material You)", "هماهنگی رنگ با پس‌زمینه سیستم در اندروید ۱۲+", state.prefs.dynamicColors, onSetDynamicColors)
                }
            }

            item {
                SettingGroup("امنیت و حریم خصوصی") {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("قفل رمز عبور (PBKDF2)", style = MaterialTheme.typography.bodyMedium)
                            Text(if (state.prefs.pinEnabled) "فعال — هش‌شده با ۱۲۰,۰۰۰ دور" else "غیرفعال", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = { showPinDialog = true }) {
                            Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.prefs.pinEnabled) "مدیریت" else "فعال‌سازی")
                        }
                    }
                    if (state.prefs.pinEnabled) {
                        ToggleRow("ورود با اثر انگشت / چهره", "فعال‌سازی BiometricPrompt", state.prefs.biometricEnabled, onSetBiometric)
                    }
                    ToggleRow("محافظت از اسکرین‌شات", "فعال‌سازی FLAG_SECURE در کل برنامه", state.prefs.screenshotProtection, onSetScreenshotProtection)
                    ToggleRow("اعلان یادآور چک و اقساط", "بررسی پس‌زمینه با WorkManager", state.prefs.remindersEnabled, onSetReminders)
                }
            }

            item {
                SettingGroup("پشتیبان‌گیری رمزگذاری‌شده و مهاجرت") {
                    Button(onClick = { showBackupDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("گرفتن پشتیبان رمزگذاری‌شده (.hplus)")
                    }
                    FilledTonalButton(onClick = { restoreLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Restore, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بازیابی فایل پشتیبان (.hplus / .json)")
                    }
                    FilledTonalButton(onClick = { hdbLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("درون‌ریزی فایل هلو ۵.۴ قدیمی (.hdb)")
                    }
                }
            }

            item {
                Text(
                    "هلو پلاس نسخه ${BuildConfig.VERSION_NAME} — آفلاین، متن‌باز و بدون مجوز اینترنت",
                    style = MaterialTheme.typography.labelSmall.tabularPersian(state.prefs.persianDigits),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var mismatch by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تنظیم رمز عبور ۴ رقمی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4); mismatch = false },
                        label = { Text("رمز ۴ رقمی جدید") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(4); mismatch = false },
                        label = { Text("تکرار رمز ۴ رقمی") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = mismatch,
                        singleLine = true,
                    )
                    if (mismatch) {
                        Text("رمز و تکرار آن یکسان نیستند", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pin.length == 4 && pin == confirmPin) {
                        onSetPin(pin)
                        showPinDialog = false
                    } else if (pin.length == 4) {
                        mismatch = true
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = {
                Row {
                    if (state.prefs.pinEnabled) {
                        TextButton(onClick = { onSetPin(null); showPinDialog = false }) { Text("حذف رمز") }
                    }
                    TextButton(onClick = { showPinDialog = false }) { Text("انصراف") }
                }
            },
        )
    }

    if (showBackupDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("رمزگذاری فایل پشتیبان (AES-256-GCM)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("برای پشتیبان امن .hplus یک رمز عبور وارد کنید؛ یا خالی بگذارید تا فایل JSON ساده ساخته شود.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("رمز عبور پشتیبان (اختیاری)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onExportBackup(pass.ifBlank { null })
                    showBackupDialog = false
                }) { Text("ساخت پشتیبان") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("انصراف") } },
        )
    }

    pendingRestoreUri?.let { uri ->
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("بازیابی فایل پشتیبان") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("در صورت رمزگذاری‌شده بودن فایل (.hplus)، رمز عبور را وارد کنید.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("رمز عبور (در صورت نیاز)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRestoreBackup(uri, pass.ifBlank { null })
                    pendingRestoreUri = null
                }) { Text("بازیابی") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreUri = null }) { Text("انصراف") } },
        )
    }

    pendingHdbUri?.let { uri ->
        var isToman by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pendingHdbUri = null },
            title = { Text("درون‌ریزی دیتابیس هلو ۵.۴ (.hdb)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("واحد پول ذخیره‌شده در فایل هلو قدیمی شما چه بوده است؟", style = MaterialTheme.typography.bodySmall)
                    ToggleRow("مبالغ فایل قدیمی به تومان است", "در صورت خاموش بودن، ریال در نظر گرفته می‌شود", isToman) { isToman = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onImportLegacyHdb(uri, isToman)
                    pendingHdbUri = null
                }) { Text("شروع درون‌ریزی") }
            },
            dismissButton = { TextButton(onClick = { pendingHdbUri = null }) { Text("انصراف") } },
        )
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TopSubBar(title: String, onBack: () -> Unit, actionIcon: ImageVector? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت") }
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        if (actionIcon != null && onAction != null) {
            IconButton(onClick = onAction) { Icon(actionIcon, contentDescription = "افزودن") }
        }
    }
}
