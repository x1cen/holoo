package ir.holoonext.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionType
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.BankCardView
import ir.holoonext.app.ui.components.EmptyStateCard
import ir.holoonext.app.ui.components.MoneyText
import ir.holoonext.app.ui.components.categoryIcon
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.parseHexColor
import ir.holoonext.app.ui.theme.tabularPersian

@Composable
fun DashboardScreen(
    state: HolooUiState,
    onShiftMonth: (Int) -> Unit,
    onResetMonth: () -> Unit,
    onToggleMask: () -> Unit,
    onOpenSmsTriage: () -> Unit,
    onOpenChecksLoans: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPlanning: () -> Unit,
    onQuickAddMode: (Int) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onCopied: (String) -> Unit,
) {
    val unit = state.prefs.currencyUnit
    val fa = state.prefs.persianDigits
    val masked = state.prefs.hideBalances
    val bankById = remember(state.banks) { state.banks.associateBy { it.id } }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }
    val accById = remember(state.accounts) { state.accounts.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Greeting & Jalali Month Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "هلو پلاس",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = JalaliDate.today().formatFullWithWeekday(fa),
                        style = MaterialTheme.typography.bodySmall.tabularPersian(fa),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onShiftMonth(-1) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "ماه قبل")
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onResetMonth)
                                .padding(horizontal = 6.dp),
                        ) {
                            Text(
                                text = state.selectedMonth.formatMonthYear(fa),
                                style = MaterialTheme.typography.labelLarge.tabularPersian(fa),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = { onShiftMonth(1) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "ماه بعد")
                        }
                    }
                }
            }
        }

        // 2. Net Worth Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                shadowElevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    HolooTheme.semantic.heroGradientStart,
                                    HolooTheme.semantic.heroGradientEnd,
                                )
                            )
                        )
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "موجودی کل دارایی‌ها",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = unit.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HolooTheme.semantic.onHeroMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        IconButton(onClick = onToggleMask) {
                            Icon(
                                imageVector = if (masked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (masked) "نمایش موجودی" else "مخفی کردن موجودی",
                                tint = Color.White,
                            )
                        }
                    }
                    MoneyText(
                        rials = state.totalNetWorthRials,
                        unit = unit,
                        persianDigits = fa,
                        masked = masked,
                        color = Color.White,
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroMetricPill(
                            label = "درآمد ماه",
                            rials = state.monthIncomeRials,
                            unit = unit,
                            fa = fa,
                            masked = masked,
                            icon = Icons.Rounded.ArrowDownward,
                            tint = HolooTheme.semantic.onHeroIncome,
                            modifier = Modifier.weight(1f),
                        )
                        HeroMetricPill(
                            label = "هزینه ماه",
                            rials = state.monthExpenseRials,
                            unit = unit,
                            fa = fa,
                            masked = masked,
                            icon = Icons.Rounded.ArrowUpward,
                            tint = HolooTheme.semantic.onHeroExpense,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (state.safeToSpendDailyRials > 0L) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "سقف خرج روزانه امن",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HolooTheme.semantic.onHeroMuted,
                                )
                                MoneyText(
                                    rials = state.safeToSpendDailyRials,
                                    unit = unit,
                                    persianDigits = fa,
                                    masked = masked,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2.5 Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionTile(
                    label = "ثبت هزینه",
                    icon = Icons.Rounded.ArrowUpward,
                    tint = HolooTheme.semantic.expense,
                    bg = HolooTheme.semantic.expenseContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickAddMode(0) },
                )
                QuickActionTile(
                    label = "ثبت درآمد",
                    icon = Icons.Rounded.ArrowDownward,
                    tint = HolooTheme.semantic.income,
                    bg = HolooTheme.semantic.incomeContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickAddMode(1) },
                )
                QuickActionTile(
                    label = "انتقال وجه",
                    icon = Icons.Rounded.SwapHoriz,
                    tint = HolooTheme.semantic.transfer,
                    bg = HolooTheme.semantic.transferContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickAddMode(2) },
                )
                QuickActionTile(
                    label = "پیامک بانکی",
                    icon = Icons.Rounded.Sms,
                    tint = MaterialTheme.colorScheme.secondary,
                    bg = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSmsTriage,
                )
            }
        }

        // 3. Cashflow Coverage Warning Banner
        if (state.coverageWarnings.isNotEmpty()) {
            val w = state.coverageWarnings.first()
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenChecksLoans),
                    shape = RoundedCornerShape(18.dp),
                    color = HolooTheme.semantic.warningContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = HolooTheme.semantic.warning,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "هشدار کسری موجودی برای چک‌ها (${w.accountTitle})",
                                style = MaterialTheme.typography.labelLarge,
                                color = HolooTheme.semantic.onWarningContainer,
                            )
                            Text(
                                text = "کمبود ${MoneyFormatter.formatAmount(w.deficitRials, unit, fa, masked = masked)} برای چک‌های ۱۴ روز آینده",
                                style = MaterialTheme.typography.bodySmall.tabularPersian(fa),
                                color = HolooTheme.semantic.onWarningContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }

        // 4. SMS Triage Card (Copilot "To Review" / Linear Triage pattern)
        item {
            val count = state.pendingSmsCount
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSmsTriage),
                shape = RoundedCornerShape(18.dp),
                color = if (count > 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (count > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (count > 0) Icons.Rounded.Sms else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (count > 0) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (count > 0) "صندوق پیامک بانکی (${JalaliDate.toPersianDigits(count.toString())} مورد)" else "صندوق پیامک بانکی",
                                style = MaterialTheme.typography.titleSmall.tabularPersian(fa),
                                color = if (count > 0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (count > 0) "برای تأیید تک‌لمسی و ثبت خودکار بزنید" else "همه پیامک‌ها بررسی شده‌اند — برای اسکن یا تست متن بزنید",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 5. Upcoming Commitments Strip
        if (state.upcomingCommitments.isNotEmpty()) {
            item {
                SectionHeader(title = "سررسیدهای نزدیک و معوق", action = "مشاهده همه", onAction = onOpenChecksLoans)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.upcomingCommitments.take(10), key = { "${it.isCheck}_${it.id}" }) { item ->
                        Surface(
                            modifier = Modifier
                                .width(204.dp)
                                .clickable(onClick = onOpenChecksLoans),
                            shape = RoundedCornerShape(18.dp),
                            color = if (item.isOverdue) HolooTheme.semantic.expenseContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = JalaliDate.fromEpochDay(item.dueEpochDay).formatDueRelative(persianDigits = fa),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold).tabularPersian(fa),
                                        color = if (item.isOverdue) HolooTheme.semantic.expense else HolooTheme.semantic.warning,
                                    )
                                    Icon(
                                        imageVector = if (item.isCheck) Icons.Rounded.EventNote else Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                MoneyText(
                                    rials = item.amountRials,
                                    unit = unit,
                                    persianDigits = fa,
                                    masked = masked,
                                    color = if (item.isOutflow) HolooTheme.semantic.expense else HolooTheme.semantic.income,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Bank Cards Carousel
        item {
            SectionHeader(title = "حساب‌ها و کارت‌ها", action = "مدیریت", onAction = onOpenAccounts)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.accountBalances, key = { it.account.id }) { ab ->
                    BankCardView(
                        account = ab.account,
                        bank = ab.account.bankId?.let { bankById[it] },
                        balanceRials = ab.balanceRials,
                        unit = unit,
                        persianDigits = fa,
                        masked = masked,
                        onClick = onOpenLedger,
                        onCopied = onCopied,
                    )
                }
            }
        }

        // 7. Budgets Preview
        if (state.budgetProgress.isNotEmpty()) {
            item {
                SectionHeader(title = "وضعیت بودجه ماهانه", action = "بودجه و اهداف", onAction = onOpenPlanning)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.budgetProgress.take(3).forEach { bp ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(bp.categoryTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${MoneyFormatter.formatCompact(bp.spentRials, unit, fa)} از ${MoneyFormatter.formatCompact(bp.budget.limitRials, unit, fa)}",
                                        style = MaterialTheme.typography.labelMedium.tabularPersian(fa),
                                        color = if (bp.isExceeded) HolooTheme.semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { bp.ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = when {
                                        bp.isExceeded -> HolooTheme.semantic.expense
                                        bp.isWarning -> HolooTheme.semantic.warning
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Recent Transactions
        item {
            SectionHeader(title = "تراکنش‌های اخیر", action = "همه تراکنش‌ها", onAction = onOpenLedger)
        }
        if (state.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.SwapHoriz,
                    title = "هنوز تراکنشی ثبت نشده است",
                    subtitle = "با دکمه ثبت سریع، اولین درآمد، هزینه یا انتقال خود را ثبت کنید.",
                    actionLabel = "ثبت اولین تراکنش",
                    onAction = { onQuickAddMode(0) },
                )
            }
        } else {
            items(state.transactions.take(6), key = { it.id }) { tx ->
                val cat = tx.categoryId?.let { catById[it] }
                TransactionRowCard(
                    tx = tx,
                    categoryTitle = cat?.title,
                    categoryIconKey = cat?.iconKey ?: "category",
                    categoryColorHex = cat?.colorHex,
                    accountTitle = accById[tx.accountId]?.title,
                    unit = unit,
                    persianDigits = fa,
                    masked = masked,
                    onClick = { onEditTransaction(tx) },
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    rials: Long,
    unit: ir.holoonext.app.core.money.CurrencyUnit,
    fa: Boolean,
    masked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                MoneyText(
                    rials = rials,
                    unit = unit,
                    persianDigits = fa,
                    showUnit = false,
                    masked = masked,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(action, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    categoryTitle: String?,
    categoryIconKey: String,
    categoryColorHex: String?,
    accountTitle: String?,
    unit: ir.holoonext.app.core.money.CurrencyUnit,
    persianDigits: Boolean,
    masked: Boolean,
    onClick: () -> Unit,
) {
    val sem = HolooTheme.semantic
    val isInflow = tx.type == TransactionType.INCOME || tx.type == TransactionType.TRANSFER_IN
    val isTransfer = tx.type == TransactionType.TRANSFER_IN || tx.type == TransactionType.TRANSFER_OUT
    val amountColor = when {
        isTransfer -> sem.transfer
        isInflow -> sem.income
        else -> sem.expense
    }
    val badgeColor = when {
        isTransfer -> sem.transfer
        categoryColorHex != null -> parseHexColor(categoryColorHex)
        isInflow -> sem.income
        else -> sem.expense
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isTransfer) Icons.Rounded.SwapHoriz else categoryIcon(categoryIconKey),
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.description.ifBlank { categoryTitle ?: tx.type.labelFa },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subParts = buildList {
                    if (!categoryTitle.isNullOrBlank()) add(categoryTitle)
                    if (!accountTitle.isNullOrBlank()) add(accountTitle)
                    if (tx.sourceType != ir.holoonext.app.data.local.entity.TransactionSourceType.MANUAL) {
                        add(tx.sourceType.labelFa)
                    }
                }
                if (subParts.isNotEmpty()) {
                    Text(
                        text = subParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(
                    rials = if (isInflow) tx.amountRials else -tx.amountRials,
                    unit = unit,
                    persianDigits = persianDigits,
                    showSign = true,
                    masked = masked,
                    color = amountColor,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = JalaliDate.fromEpochDay(tx.dateEpochDay).formatShort(persianDigits),
                    style = MaterialTheme.typography.labelSmall.tabularPersian(persianDigits),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
