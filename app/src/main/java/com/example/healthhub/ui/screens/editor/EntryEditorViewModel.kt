package com.example.healthhub.ui.screens.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthhub.di.AppContainer
import com.example.healthhub.domain.EntryDraft
import com.example.healthhub.domain.EntryType
import com.example.healthhub.ui.components.format
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class EntryEditorViewModel(
    private val app: AppContainer,
    private val editor: Editor,
) : ViewModel() {
    val type = editor.type
    val entry = editor.entry
    val editable = entry?.isEditable != false
    private val zone = ZoneId.systemDefault()
    private val initialStart = entry?.data?.start
        ?: Instant.now().minus(if (type == EntryType.STEPS) 30 else 0, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES)
    private val local = initialStart.atZone(zone)
    private val initialDay = local.toLocalDate().toString()
    private val initialTime = "%02d%02d".format(local.hour, local.minute)
    private val initialMinutes = entry?.data?.let { Duration.between(it.start, it.end).toMinutes().toString() } ?: "30"

    var value by mutableStateOf(entry?.let { format(it.data.value) } ?: "")
        private set
    var day by mutableStateOf(initialDay)
        private set
    var time by mutableStateOf(initialTime)
        private set
    var minutes by mutableStateOf(initialMinutes)
        private set
    var confirmDelete by mutableStateOf(false)
    var valueError by mutableStateOf<String?>(null)
        private set
    var dateError by mutableStateOf<String?>(null)
        private set
    var timeError by mutableStateOf<String?>(null)
        private set
    var minutesError by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var done by mutableStateOf(false)
        private set

    fun changeValue(input: String) {
        value = filterValue(input)
        refreshErrors()
    }

    fun changeDay(input: LocalDate) {
        day = input.toString()
        refreshErrors()
    }

    fun changeTime(input: String) {
        time = filterTime(input)
        refreshErrors()
    }

    fun changeMinutes(input: String) {
        minutes = filterMinutes(input)
        refreshErrors()
    }

    private fun filterValue(input: String): String {
        if (type == EntryType.STEPS) {
            return input.filter { it.isDigit() }.trimStart('0').take(6)
        }
        val result = StringBuilder()
        var separator: Char? = null
        var fraction = 0
        for (c in input) {
            if (c.isDigit()) {
                if (separator == null) {
                    if (result.length < 4) result.append(c)
                } else if (fraction < 3) {
                    result.append(c)
                    fraction++
                }
            } else if ((c == ',' || c == '.') && separator == null) {
                separator = c
                result.append(c)
            }
        }
        return result.toString()
    }

    private fun filterTime(input: String): String =
        input.filter { it.isDigit() }.take(4)

    private fun filterMinutes(input: String): String =
        input.filter { it.isDigit() }.trimStart('0').take(4)

    private fun parsedTime(): LocalTime? =
        if (time.length == 4) runCatching {
            LocalTime.of(time.take(2).toInt(), time.drop(2).toInt())
        }.getOrNull() else null

    private fun validateValue(required: Boolean): String? {
        if (value.isEmpty()) return if (required) "Введите значение" else null
        val number = value.replace(',', '.').toDoubleOrNull() ?: return "Введите число"
        if (number !in type.range) {
            return "Значение вне диапазона ${type.range.start.toInt()}–${type.range.endInclusive.toInt()}"
        }
        if (type.whole && number % 1 != 0.0) return "Нужно целое число"
        return null
    }

    private fun refreshErrors(required: Boolean = false) {
        valueError = validateValue(required)
        val clock = parsedTime()
        timeError = when {
            time.isEmpty() -> if (required) "Введите время" else null
            clock == null -> "Время в формате ЧЧ:ММ"
            else -> null
        }
        val length = minutes.toIntOrNull()
        minutesError = if (type != EntryType.STEPS) null else when {
            minutes.isEmpty() -> if (required) "Введите длительность" else null
            length == null || length !in 1..1440 -> "Длительность от 1 до 1440 мин"
            else -> null
        }
        dateError = null
        val date = LocalDate.parse(day)
        if (date > LocalDate.now(zone)) {
            dateError = "Дата не может быть в будущем"
        } else if (clock != null) {
            val start = date.atTime(clock).atZone(zone).toInstant()
            val now = Instant.now()
            when {
                start > now -> timeError = "Время не может быть в будущем"
                type == EntryType.STEPS && length != null && length in 1..1440 &&
                    start.plus(length.toLong(), ChronoUnit.MINUTES) > now ->
                    minutesError = "Запись не может заканчиваться в будущем"
            }
        }
    }

    fun submit() {
        refreshErrors(required = true)
        if (valueError != null || dateError != null || timeError != null || minutesError != null) return
        val number = value.replace(',', '.').toDouble()
        val clock = parsedTime() ?: return
        val length = if (type == EntryType.STEPS) minutes.toLong() else 0L
        val old = entry?.data
        val start = if (old != null && day == initialDay && time == initialTime) old.start
            else LocalDate.parse(day).atTime(clock).atZone(zone).toInstant()
        val end = if (old != null && minutes == initialMinutes) start.plus(Duration.between(old.start, old.end))
            else start.plus(length, ChronoUnit.MINUTES)
        val exact = if (old != null && value == format(old.value)) old.value else number
        val draft = EntryDraft(exact, start, end)
        change {
            app.saveEntry(app.repositories.getValue(type), type, entry?.id, draft)
        }
    }

    fun delete() {
        val id = entry?.id ?: return
        change {
            app.repositories.getValue(type).delete(id)
        }
    }

    private fun change(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            if (attempt(action)) done = true
            busy = false
        }
    }

    private suspend fun attempt(block: suspend () -> Unit): Boolean = try {
        error = null
        block()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        error = e.message ?: "Ошибка Health Connect"
        false
    }
}
