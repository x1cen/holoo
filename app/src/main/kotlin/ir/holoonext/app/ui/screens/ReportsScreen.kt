package ir.holoonext.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.EpochDayRange
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.data.repository.ReportAnalytics
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.CashflowBarChart
import ir.holoonext.app.ui.components.CategoryDonutChart
import ir.holoonext.app.ui.components.EmptyStateCard
import ir.holoonext.app.ui.components.HolooSegmentedControl
import ir.holoonext.app.ui.components.MoneyText
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.tabularPersian

@Composable
fun ReportsScreen(
    state: HolooUiState,
    onShiftMonth: (Int) -> Unit,
    onResetMonth: () -> Unit,
    onExport: (format: String, range: EpochDayRange) -> Unit,
) {
    var periodIdx by remember { mutableIntStateOf(0) } // 0=Month, 1=Year, 2=All
    var catMode by remember { mutableIntStateOf(0) } // 0=Expense, 1=Income

    val today = remember { JalaliDate.today() }
    val range = remember(periodIdx, state.selectedMonth) {
        when (periodIdx) {
            1 -> EpochDayRange.forJalaliYear(state.selectedMonth.year)
            2 -> EpochDayRange.allTime()
            else -> EpochDayRange.forJalaliMonth(state.selectedMonth.year, state.selectedMonth.month)
        }
    }

    val (income, expense) = remember(state.transactions, range) {
        ReportAnalytics.computePeriodTotals(state.transactions, range)
    }
    val breakdown = remember(state.transactions, state.categories, range, catMode) {
        ReportAnalytics.computeCategoryBreakdown(state.transactions, state.categories, range, isExpense = catMode == 0)
    }
    val barPoints = remember(state.transactions, today) {
        ReportAnalytics.computeMonthlyCashflow(state.transactions, today, 6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "گزارش‌ها و تحلیل مالی",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                if (periodIdx == 0) {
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
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onResetMonth)
                                    .padding(horizontal = 4.dp),
                            ) {
                                Text(
                                    text = state.selectedMonth.formatMonthYear(state.prefs.persianDigits),
                                    style = MaterialTheme.typography.labelMedium.tabularPersian(state.prefs.persianDigits),
                                )
                            }
                            IconButton(onClick = { onShiftMonth(1) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "ماه بعد")
                            }
                        }
                    }
                }
            }
        }

        item {
            HolooSegmentedControl(
                items = listOf("ماهانه", "سالانه", "همه زمان‌ها"),
                selectedIndex = periodIdx,
                onSelect = { periodIdx = it },
            )
        }

        // KPI Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("درآمد", income, HolooTheme.semantic.income, state, Modifier.weight(1f))
                KpiCard("هزینه", expense, HolooTheme.semantic.expense, state, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            KpiCard("خالص دوره (تراز)", income - expense, if (income >= expense) HolooTheme.semantic.income else HolooTheme.semantic.expense, state, Modifier.fillMaxWidth())
        }

        // Export Bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("خروجی گزارش (${range.label})", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onExport("xlsx", range) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text("Excel (.xlsx)")
                        }
                        FilledTonalButton(onClick = { onExport("pdf", range) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text("PDF")
                        }
                        FilledTonalButton(onClick = { onExport("csv", range) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text("CSV")
                        }
                    }
                }
            }
        }

        // 6-month Cashflow Bar Chart
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("مقایسه درآمد و هزینه (۶ ماه اخیر)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    CashflowBarChart(points = barPoints, unit = state.prefs.currencyUnit, persianDigits = state.prefs.persianDigits)
                }
            }
        }

        // Category Donut Chart
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("تفکیک دسته‌بندی‌ها", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    HolooSegmentedControl(
                        items = listOf("هزینه‌ها", "درآمدها"),
                        selectedIndex = catMode,
                        onSelect = { catMode = it },
                        selectedColors = listOf(HolooTheme.semantic.expense, HolooTheme.semantic.income),
                    )
                    Spacer(Modifier.height(12.dp))
                    if (breakdown.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.BarChart,
                            title = "داده‌ای برای این بازه موجود نیست",
                            subtitle = "پس از ثبت تراکنش‌ها، نمودار دسته‌بندی‌ها اینجا نمایش داده می‌شود.",
                        )
                    } else {
                        CategoryDonutChart(
                            items = breakdown,
                            unit = state.prefs.currencyUnit,
                            persianDigits = state.prefs.persianDigits,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    amountRials: Long,
    accent: androidx.compose.ui.graphics.Color,
    state: HolooUiState,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            MoneyText(
                rials = amountRials,
                unit = state.prefs.currencyUnit,
                persianDigits = state.prefs.persianDigits,
                masked = state.prefs.hideBalances,
                color = accent,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
