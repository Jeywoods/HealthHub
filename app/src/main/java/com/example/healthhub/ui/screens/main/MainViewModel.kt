package com.example.healthhub.ui.screens.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthhub.di.AppContainer
import com.example.healthhub.domain.EntryType
import com.example.healthhub.domain.HealthEntry
import com.example.healthhub.ui.screens.editor.Editor
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainViewModel(private val app: AppContainer) : ViewModel() {
    var type by mutableStateOf(EntryType.STEPS); private set
    var from by mutableStateOf(LocalDate.now().minusDays(6)); private set
    var to by mutableStateOf(LocalDate.now()); private set
    var entries by mutableStateOf(emptyList<HealthEntry>()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var granted by mutableStateOf(false); private set
    var editor by mutableStateOf<Editor?>(null); private set
    val stepDays: List<Pair<LocalDate, List<HealthEntry>>>
        get() = if (type != EntryType.STEPS) emptyList() else {
            val zone = ZoneId.systemDefault()
            entries.groupBy { it.data.start.atZone(zone).toLocalDate() }
                .toSortedMap(compareByDescending { it })
                .map { it.key to it.value }
        }
    val available get() = app.isAvailable()
    val permissions get() = app.permissions
    private var loadJob: Job? = null
    private var session = 0

    init {
        app.repositories.values.forEach { repo ->
            viewModelScope.launch { repo.changes.collect { if (it > 0) refresh() } }
        }
    }

    fun select(t: EntryType) { type = t; entries = emptyList(); refresh() }

    fun setRange(start: LocalDate, end: LocalDate) {
        from = minOf(start, end); to = maxOf(start, end); refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        if (!available) return
        loadJob = viewModelScope.launch {
            loading = true
            attempt {
                granted = app.hasPermissions()
                if (granted) {
                    val zone = ZoneId.systemDefault()
                    entries = app.repositories.getValue(type).read(
                        from.atStartOfDay(zone).toInstant(), to.plusDays(1).atStartOfDay(zone).toInstant()
                    )
                }
            }
            loading = false
        }
    }

    fun open(entry: HealthEntry?) {
        error = null
        editor = Editor(type, entry, ++session)
    }

    fun close() {
        editor = null
        error = null
    }

    private suspend fun attempt(block: suspend () -> Unit): Boolean = try {
        error = null; block(); true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        error = e.message ?: "Ошибка Health Connect"; false
    }
}
