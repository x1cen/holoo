package ir.holoonext.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.data.repository.CategoryBreakdownItem
import ir.holoonext.app.data.repository.MonthlyCashflowPoint
import ir.holoonext.app.ui.theme.HolooMotion
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.parseHexColor
import ir.holoonext.app.ui.theme.tabularPersian

@Composable
fun CashflowBarChart(
    points: List<MonthlyCashflowPoint>,
    unit: CurrencyUnit,
    persianDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(points) { revealed = true }
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = HolooMotion.standardDefaultSpatial(),
        label = "bar_reveal",
    )

    val incomeColor = HolooTheme.semantic.income
    val expenseColor = HolooTheme.semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val maxVal = points.maxOfOrNull { maxOf(it.incomeRials, it.expenseRials) }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(color = incomeColor, label = "درآمد")
                LegendDot(color = expenseColor, label = "هزینه")
            }
            Text(
                text = "سقف نمودار: ${MoneyFormatter.formatCompact(maxVal, unit, persianDigits)}",
                style = MaterialTheme.typography.labelSmall.tabularPersian(persianDigits),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            val h = size.height
            val w = size.width
            // Horizontal guide lines
            for (step in 1..3) {
                val y = h * (step / 4f)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            if (points.isEmpty()) return@Canvas
            val groupW = w / points.size
            val barW = (groupW * 0.28f).coerceIn(8f, 28f)
            val gap = barW * 0.28f

            points.forEachIndexed { idx, pt ->
                val centerX = w - (idx * groupW + groupW / 2f)
                val incH = (pt.incomeRials.toFloat() / maxVal.toFloat()) * (h - 10f) * progress
                val expH = (pt.expenseRials.toFloat() / maxVal.toFloat()) * (h - 10f) * progress

                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(centerX + gap / 2f, h - incH),
                    size = Size(barW, incH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset(centerX - barW - gap / 2f, h - expH),
                    size = Size(barW, expH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdownItem>,
    unit: CurrencyUnit,
    persianDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    var selectedIdx by remember(items) { mutableIntStateOf(0) }
    val total = items.sumOf { it.amountRials }
    val active = items.getOrNull(selectedIdx) ?: items.first()
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(168.dp)) {
                val strokeBase = 24.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeBase),
                )
                var startAngle = -90f
                items.forEachIndexed { idx, item ->
                    val sweep = (item.shareFraction * 360f).coerceAtLeast(1.5f)
                    val color = parseHexColor(item.colorHex)
                    val strokeW = if (idx == selectedIdx) strokeBase + 6.dp.toPx() else strokeBase
                    val sweepAngle = if (items.size == 1) 360f else (sweep - 2f).coerceAtLeast(1f)
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                    )
                    startAngle += sweep
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                Text(
                    text = active.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = MoneyFormatter.formatCompact(active.amountRials, unit, persianDigits),
                    style = MaterialTheme.typography.titleLarge.tabularPersian(persianDigits),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val pct = (active.shareFraction * 100f).toInt()
                Text(
                    text = if (persianDigits) "${JalaliDate.toPersianDigits(pct.toString())}٪" else "$pct%",
                    style = MaterialTheme.typography.labelSmall.tabularPersian(persianDigits),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.take(8).forEachIndexed { idx, item ->
                val isSelected = idx == selectedIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent
                        )
                        .clickable { selectedIdx = idx }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(item.colorHex))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val pct = (item.shareFraction * 100f).toInt()
                        Text(
                            text = if (persianDigits) "${JalaliDate.toPersianDigits(pct.toString())}٪" else "$pct%",
                            style = MaterialTheme.typography.labelSmall.tabularPersian(persianDigits),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MoneyText(
                            rials = item.amountRials,
                            unit = unit,
                            persianDigits = persianDigits,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
            if (total > 0L && items.size > 8) {
                Text(
                    text = "و ${JalaliDate.toPersianDigits((items.size - 8).toString())} دسته‌بندی دیگر",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
