package ir.holoonext.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.core.money.MathExpressionEvaluator
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.ui.theme.tabularPersian

/**
 * High-speed calculator keypad modeled after Ivy Wallet's AmountModal/CalculatorModal:
 * - >= 52dp touch targets (exceeding 48dp accessibility floor)
 * - Safe recursive-descent arithmetic (+ − × ÷)
 * - 000 Toman speed key
 * - Live dual Toman/Rial + Persian-words preview to prevent extra/missing zero mistakes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmountKeypadSheet(
    initialAmountRials: Long,
    unit: CurrencyUnit,
    persianDigits: Boolean,
    title: String = "ورود مبلغ",
    onDismiss: () -> Unit,
    onConfirmRials: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialDisplay = MoneyFormatter.rialsToDisplayAmount(initialAmountRials, unit)
    var expression by remember {
        mutableStateOf(if (initialDisplay > 0L) initialDisplay.toString() else "")
    }
    val evaluated = MathExpressionEvaluator.evaluate(expression)
    val isFormula = MathExpressionEvaluator.hasOperator(expression)
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(10.dp))

            // Display readout
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        val shownExpr = if (expression.isEmpty()) "0" else {
                            if (persianDigits) JalaliDate.toPersianDigits(expression) else expression
                        }
                        Text(
                            text = if (isFormula) shownExpr else MoneyFormatter.formatPlainNumber(evaluated ?: 0L, persianDigits),
                            style = MaterialTheme.typography.displaySmall.tabularPersian(persianDigits),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (isFormula && evaluated != null) {
                        Text(
                            text = "= ${MoneyFormatter.formatAmount(MoneyFormatter.displayAmountToRials(evaluated, unit), unit, persianDigits)}",
                            style = MaterialTheme.typography.titleSmall.tabularPersian(persianDigits),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    val safeDisplay = (evaluated ?: 0L).coerceAtLeast(0L)
                    Text(
                        text = MoneyFormatter.dualPreview(safeDisplay, unit, persianDigits),
                        style = MaterialTheme.typography.labelMedium.tabularPersian(persianDigits),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val safeRials = runCatching { MoneyFormatter.displayAmountToRials(safeDisplay, unit) }.getOrDefault(0L)
                    if (safeRials > 0L) {
                        Text(
                            text = MoneyFormatter.toPersianWords(safeRials, unit),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Operator row (explicit LTR order: C, ÷, ×, −, +)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("C", "÷", "×", "−", "+").forEach { op ->
                        val isClear = op == "C"
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expression = if (isClear) "" else MathExpressionEvaluator.appendOperator(expression, op)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = op,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isClear) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Digits in LTR logical layout matching physical numpads
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val rows = listOf(
                    listOf("7", "8", "9"),
                    listOf("4", "5", "6"),
                    listOf("1", "2", "3"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { d ->
                                KeypadButton(
                                    label = if (persianDigits) JalaliDate.toPersianDigits(d) else d,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (expression == "0") {
                                        expression = d
                                    } else if (expression.length < 24) {
                                        expression += d
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KeypadButton(
                            label = if (persianDigits) "۰۰۰" else "000",
                            modifier = Modifier.weight(1f),
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (expression.isNotEmpty() && expression.length < 21) expression += "000"
                        }
                        KeypadButton(
                            label = if (persianDigits) "۰" else "0",
                            modifier = Modifier.weight(1f),
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (expression != "0" && expression.length < 24) expression += "0"
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (expression.isNotEmpty()) expression = expression.dropLast(1)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "پاک کردن رقم",
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isFormula && evaluated != null && evaluated > 0L) {
                    FilledTonalButton(
                        onClick = { expression = evaluated.toString() },
                        modifier = Modifier
                            .weight(0.4f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("محاسبه (=)")
                    }
                }
                Button(
                    onClick = {
                        val finalVal = evaluated?.takeIf { it > 0L } ?: return@Button
                        val rials = runCatching { MoneyFormatter.displayAmountToRials(finalVal, unit) }.getOrNull() ?: return@Button
                        onConfirmRials(rials)
                    },
                    enabled = (evaluated ?: 0L) > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = "تأیید مبلغ",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.tabularPersian(false),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
