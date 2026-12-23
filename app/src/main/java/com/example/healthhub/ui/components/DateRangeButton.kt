package com.example.healthhub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayMonth = DateTimeFormatter.ofPattern("dd.MM")
private val fullDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val russian = Locale.forLanguageTag("ru")
private val monthYear = DateTimeFormatter.ofPattern("LLLL yyyy", russian)
private val weekDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val months = (1900..2100).flatMap { year -> (1..12).map { YearMonth.of(year, it) } }

private fun formatPeriod(from: LocalDate, to: LocalDate): String = when {
    from == to -> from.format(fullDate)
    from.year == to.year -> "${from.format(dayMonth)} – ${to.format(fullDate)}"
    else -> "${from.format(fullDate)} – ${to.format(fullDate)}"
}

@Composable
fun DateRangeButton(from: LocalDate, to: LocalDate, onPick: (LocalDate, LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton({ open = true }) {
        Text(formatPeriod(from, to))
    }
    if (!open) return
    val today = remember { LocalDate.now() }
    val availableMonths = remember(today) { months.filter { !it.isAfter(YearMonth.from(today)) } }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = availableMonths.indexOf(YearMonth.from(from))
            .takeIf { it >= 0 } ?: (availableMonths.size - 1)
    )
    var start by remember { mutableStateOf<LocalDate?>(from) }
    var end by remember { mutableStateOf<LocalDate?>(to) }

    fun select(date: LocalDate) {
        val currentStart = start
        if (currentStart == null || end != null) {
            start = date
            end = null
        } else if (!date.isBefore(currentStart)) {
            end = date
        } else {
            start = date
            end = null
        }
    }

    DatePickerDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(
                onClick = {
                    start?.let { onPick(it, end ?: it) }
                    open = false
                },
                enabled = start != null,
            ) { Text("OK") }
        },
        dismissButton = { TextButton({ open = false }) { Text("Отмена") } },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Выберите период",
                Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(start?.format(fullDate) ?: "Начало")
                Text(end?.format(fullDate) ?: "Конец")
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                weekDays.forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            day,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            LazyColumn(
                Modifier.fillMaxWidth().height(360.dp),
                state = listState,
            ) {
                items(availableMonths, key = { it.toString() }) { month ->
                    MonthGrid(month, start, end, today, ::select)
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    start: LocalDate?,
    end: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val firstOffset = month.atDay(1).dayOfWeek.value - 1
    val days = month.lengthOfMonth()
    val rows = (firstOffset + days + 6) / 7
    Column(Modifier.fillMaxWidth()) {
        Text(
            month.format(monthYear).replaceFirstChar { it.titlecase(russian) },
            Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        repeat(rows) { row ->
            val rowDates = (0..6).map { column ->
                val dayOfMonth = row * 7 + column - firstOffset + 1
                if (dayOfMonth in 1..days) month.atDay(dayOfMonth) else null
            }
            val rangeStart = start
            val rangeEnd = end
            val rangeCols = if (rangeStart != null && rangeEnd != null && rangeStart < rangeEnd) {
                val cols = (0..6).filter { column ->
                    val date = rowDates[column]
                    date != null && !date.isBefore(rangeStart) && !date.isAfter(rangeEnd)
                }
                if (cols.isEmpty()) null else cols.first() to cols.last()
            } else {
                null
            }
            val rangeColor = MaterialTheme.colorScheme.secondaryContainer
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .drawBehind {
                        if (rangeCols == null) return@drawBehind
                        val (left, right) = rangeCols
                        val cellWidth = size.width / 7f
                        val stripHeight = 40.dp.toPx()
                        val startX =
                            if (rowDates[left] == start) left * cellWidth + cellWidth / 2 else 0f
                        val endX =
                            if (rowDates[right] == end) right * cellWidth + cellWidth / 2 else size.width
                        drawRect(
                            color = rangeColor,
                            topLeft = Offset(startX, (size.height - stripHeight) / 2),
                            size = Size(endX - startX, stripHeight),
                        )
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(7) { column ->
                    val date = rowDates[column]
                    if (date != null) {
                        val enabled = !date.isAfter(today)
                        val selected = date == start || date == end
                        val inRange = start != null && end != null && date > start && date < end
                        val background =
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        val contentColor = when {
                            selected -> MaterialTheme.colorScheme.onPrimary
                            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            inRange -> MaterialTheme.colorScheme.onSecondaryContainer
                            date == today -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(background)
                                .clickable(enabled = enabled) { onSelect(date) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                date.dayOfMonth.toString(),
                                color = contentColor,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        Box(Modifier.weight(1f).height(44.dp))
                    }
                }
            }
        }
    }
}
