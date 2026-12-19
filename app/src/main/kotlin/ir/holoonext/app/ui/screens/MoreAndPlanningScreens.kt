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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.data.local.ThemeMode
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.BudgetEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CategoryType
import ir.holoonext.app.data.local.entity.PersonEntity
import ir.holoonext.app.data.local.entity.RecurringRuleEntity
import ir.holoonext.app.data.local.entity.SavingsGoalEntity
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.AmountKeypadSheet
import ir.holoonext.app.ui.components.EmptyStateCard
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
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
    onContributeGoal: (goalId: Long, amountRials: Long, sourceAccountId: Long?) -> Unit,
    onSaveRecurring: (RecurringRuleEntity) -> Unit,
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
                                Text(goal.title, style = MaterialTheme.typography.titleSmall)
                                FilledTonalButton(onClick = { contributingGoal = goal }) { Text("واریز") }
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
                        Column {
                            Text(rule.title, style = MaterialTheme.typography.titleSmall)
                            Text("سررسید بعدی: ${JalaliDate.fromEpochDay(rule.nextDueEpochDay).formatShort(state.prefs.persianDigits)}", style = MaterialTheme.typography.labelSmall)
                        }
                        FilledTonalButton(onClick = { onPostRecurring(rule) }) { Text("ثبت الان") }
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
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("بودجه ماهانه جدید", style = MaterialTheme.typography.titleLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.categories.filter { it.type == CategoryType.EXPENSE }.take(15).forEach { c ->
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
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
        var showKp by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showAddRecurring = false }) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تراکنش دوره‌ای جدید (ماهانه)", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان (مثلاً اجاره یا اینترنت)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Surface(Modifier.fillMaxWidth().clickable { showKp = true }, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.padding(14.dp), Arrangement.SpaceBetween) { Text("مبلغ"); MoneyText(amount, state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits) }
                }
                Button(
                    onClick = {
                        val accId = state.accounts.firstOrNull()?.id ?: return@Button
                        if (title.isNotBlank() && amount > 0L) {
                            val today = JalaliDate.today()
                            onSaveRecurring(RecurringRuleEntity(title = title.trim(), amountRials = amount, accountId = accId, jalaliDayOfMonth = today.day, nextDueEpochDay = LocalDate.now().toEpochDay()))
                            showAddRecurring = false
                        }
                    },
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MoneyText(kotlin.math.abs(pb.netRials), state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits, color = statusColor, style = MaterialTheme.typography.titleSmall)
                                if (pb.netRials != 0L && state.accounts.isNotEmpty()) {
                                    FilledTonalButton(onClick = { onSettle(pb.person, pb.netRials, state.accounts.first().id) }) { Text("تسویه") }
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
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
    onSaveCategory: (CategoryEntity) -> Unit,
) {
    var showAddAcc by remember { mutableStateOf(false) }
    var showAddCat by remember { mutableStateOf(false) }
    val bankById = remember(state.banks) { state.banks.associateBy { it.id } }
    val rootCategories = remember(state.categories) { state.categories.filter { it.parentId == null } }
    val childrenByParent = remember(state.categories) { state.categories.groupBy { it.parentId } }

    Column(Modifier.fillMaxSize()) {
        TopSubBar("حساب‌ها و دسته‌بندی‌ها", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("حساب‌های بانکی و کیف پول‌ها", "حساب جدید", { showAddAcc = true }) }
            items(state.accountBalances, key = { "ac_${it.account.id}" }) { ab ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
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
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("${cat.title} (${cat.type.labelFa})", style = MaterialTheme.typography.titleSmall)
                        if (children.isNotEmpty()) {
                            Text(children.joinToString(" • ") { it.title }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddAcc) {
        var title by remember { mutableStateOf("") }
        var card by remember { mutableStateOf("") }
        var bankId by remember { mutableStateOf(state.banks.firstOrNull()?.id) }
        var opening by remember { mutableLongStateOf(0L) }
        var showKp by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showAddAcc = false }) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("افزودن حساب / کارت جدید", style = MaterialTheme.typography.titleLarge)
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
                            onSaveAccount(AccountEntity(title = title.trim(), bankId = bankId, accountType = AccountType.BANK, cardNumber = card, openingBalanceRials = opening))
                            showAddAcc = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("ذخیره حساب") }
            }
        }
        if (showKp) AmountKeypadSheet(opening, state.prefs.currencyUnit, state.prefs.persianDigits, "موجودی اولیه", { showKp = false }) { opening = it; showKp = false }
    }

    if (showAddCat) {
        var title by remember { mutableStateOf("") }
        var catType by remember { mutableStateOf(CategoryType.EXPENSE) }
        ModalBottomSheet(onDismissRequest = { showAddCat = false }) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("دسته‌بندی جدید", style = MaterialTheme.typography.titleLarge)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(CategoryType.EXPENSE, CategoryType.INCOME).forEachIndexed { idx, t ->
                        SegmentedButton(selected = catType == t, onClick = { catType = t }, shape = SegmentedButtonDefaults.itemShape(idx, 2)) { Text(t.labelFa) }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان دسته‌بندی") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        if (title.isNotBlank()) { onSaveCategory(CategoryEntity(title = title.trim(), type = catType)); showAddCat = false }
                    },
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
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        CurrencyUnit.entries.forEachIndexed { idx, u ->
                            SegmentedButton(selected = state.prefs.currencyUnit == u, onClick = { onSetCurrency(u) }, shape = SegmentedButtonDefaults.itemShape(idx, 2)) {
                                Text(u.labelFa)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("پوسته نمایش", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, m ->
                            SegmentedButton(selected = state.prefs.themeMode == m, onClick = { onSetTheme(m) }, shape = SegmentedButtonDefaults.itemShape(idx, 3)) {
                                Text(m.labelFa, maxLines = 1)
                            }
                        }
                    }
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
                    "هلو پلاس نسخه ۱.۰.۰ — آفلاین، متن‌باز و بدون مجوز اینترنت",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تنظیم رمز عبور ۴ رقمی") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("رمز ۴ رقمی جدید") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pin.length == 4) { onSetPin(pin); showPinDialog = false }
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
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("رمز عبور پشتیبان (اختیاری)") }, singleLine = true)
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
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("رمز عبور (در صورت نیاز)") }, singleLine = true)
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
