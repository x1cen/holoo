package ir.holoonext.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.ui.theme.tabularPersian

@Composable
fun JalaliDatePickerDialog(
    initialEpochDay: Long,
    persianDigits: Boolean = true,
    title: String = "انتخاب تاریخ شمسی",
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
) {
    val initial = remember(initialEpochDay) { JalaliDate.fromEpochDay(initialEpochDay) }
    val today = remember { JalaliDate.today() }
    var viewYear by remember { mutableIntStateOf(initial.year) }
    var viewMonth by remember { mutableIntStateOf(initial.month) }
    var selected by remember { mutableStateOf(initial) }
    var showYearPicker by remember { mutableStateOf(false) }

    val daysInMonth = JalaliDate.lengthOfMonth(viewYear, viewMonth)
    val firstDayOffset = JalaliDate.persianWeekdayIndex(JalaliDate(viewYear, viewMonth, 1).toLocalDate())
    val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = selected.formatFullWithWeekday(persianDigits),
                    style = MaterialTheme.typography.titleLarge.tabularPersian(persianDigits),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(14.dp))

                // Month switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        if (viewMonth == 1) {
                            viewMonth = 12
                            viewYear--
                        } else viewMonth--
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "ماه قبل")
                    }
                    TextButton(onClick = { showYearPicker = !showYearPicker }) {
                        Text(
                            text = JalaliDate(viewYear, viewMonth, 1).formatMonthYear(persianDigits),
                            style = MaterialTheme.typography.titleMedium.tabularPersian(persianDigits),
                        )
                    }
                    IconButton(onClick = {
                        if (viewMonth == 12) {
                            viewMonth = 1
                            viewYear++
                        } else viewMonth++
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "ماه بعد")
                    }
                }

                if (showYearPicker) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (yr in (viewYear - 3)..(viewYear + 5)) {
                            FilterChip(
                                selected = yr == viewYear,
                                onClick = {
                                    viewYear = yr
                                    showYearPicker = false
                                },
                                label = {
                                    Text(
                                        text = if (persianDigits) JalaliDate.toPersianDigits(yr.toString()) else yr.toString(),
                                        style = MaterialTheme.typography.labelMedium.tabularPersian(persianDigits),
                                    )
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    JalaliDate.WEEKDAY_HEADERS.forEach { wd ->
                        Text(
                            text = wd,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Calendar grid
                for (rowIdx in 0 until totalCells / 7) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (colIdx in 0..6) {
                            val cellIdx = rowIdx * 7 + colIdx
                            val dayNum = cellIdx - firstDayOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellDate = JalaliDate(viewYear, viewMonth, dayNum)
                                val isSelected = cellDate == selected
                                val isToday = cellDate == today
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                        )
                                        .clickable { selected = cellDate },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (persianDigits) JalaliDate.toPersianDigits(dayNum.toString()) else dayNum.toString(),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        ).tabularPersian(persianDigits),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            } else {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = {
                        selected = today
                        viewYear = today.year
                        viewMonth = today.month
                    }) {
                        Text("امروز")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("انصراف")
                        }
                        Button(onClick = { onSelect(selected.toEpochDay()) }) {
                            Text("انتخاب")
                        }
                    }
                }
            }
        }
    }
}
