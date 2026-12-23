package com.example.healthhub.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val dayMonth = DateTimeFormatter.ofPattern("dd.MM")
private val fullDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")

private fun formatPeriod(from: LocalDate, to: LocalDate): String = when {
    from == to -> from.format(fullDate)
    from.year == to.year -> "${from.format(dayMonth)} – ${to.format(fullDate)}"
    else -> "${from.format(fullDate)} – ${to.format(fullDate)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeButton(from: LocalDate, to: LocalDate, onPick: (LocalDate, LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton({ open = true }) {
        Text(formatPeriod(from, to))
    }
    if (!open) return
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = from.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        initialSelectedEndDateMillis = to.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    fun Long.toLocalDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
    DatePickerDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedStartDateMillis?.let { start ->
                        val startDate = start.toLocalDate()
                        onPick(startDate, state.selectedEndDateMillis?.toLocalDate() ?: startDate)
                    }
                    open = false
                },
                enabled = state.selectedStartDateMillis != null,
            ) { Text("OK") }
        },
        dismissButton = { TextButton({ open = false }) { Text("Отмена") } },
    ) {
        DateRangePicker(
            state = state,
            modifier = Modifier.weight(1f),
            title = { Text("Выберите период", Modifier.padding(start = 24.dp, top = 16.dp)) },
            headline = {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(state.selectedStartDateMillis?.toLocalDate()?.format(fullDate) ?: "Начало")
                    Text(state.selectedEndDateMillis?.toLocalDate()?.format(fullDate) ?: "Конец")
                }
            },
            showModeToggle = false,
        )
    }
}
