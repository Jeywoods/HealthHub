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
    private val initialTime = "%02d:%02d".format(local.hour, local.minute)
    private val initialMinutes = entry?.data?.let { Duration.between(it.start, it.end).toMinutes().toString() } ?: "30"

    var value by mutableStateOf(entry?.let { format(it.data.value) } ?: "")
    var day by mutableStateOf(initialDay)
    var time by mutableStateOf(initialTime)
    var minutes by mutableStateOf(initialMinutes)
    var confirmDelete by mutableStateOf(false)
    var inputError by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var done by mutableStateOf(false)
        private set

    fun submit() {
        val number = value.replace(',', '.').toDoubleOrNull()
        val clock = runCatching { LocalTime.parse(time) }.getOrNull()
        val length = if (type == EntryType.STEPS) minutes.toLongOrNull() else 0L
        if (number == null || clock == null || length == null || length !in 0..1440) {
            inputError = "Проверьте значение, время (ЧЧ:ММ) и длительность (до 1440 мин)"
            return
        }
        inputError = null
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
