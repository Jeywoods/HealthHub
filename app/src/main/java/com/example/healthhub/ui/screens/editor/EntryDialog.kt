package com.example.healthhub.ui.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.healthhub.di.AppContainer
import com.example.healthhub.domain.EntryType
import com.example.healthhub.ui.components.DateButton
import java.time.LocalDate

@Composable
fun EntryDialog(editor: Editor, container: AppContainer, onClose: () -> Unit) {
    val model: EntryEditorViewModel = viewModel(
        key = "editor-${editor.session}",
        factory = viewModelFactory { initializer { EntryEditorViewModel(container, editor) } },
    )
    LaunchedEffect(model.done) {
        if (model.done) onClose()
    }
    val type = model.type
    val editable = model.editable

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                when {
                    model.entry == null -> "Новая запись: ${type.title}"
                    editable -> "Редактировать: ${type.title}"
                    else -> "${type.title}: только просмотр"
                }
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    model.value, { model.value = it }, enabled = editable,
                    label = { Text(type.unit) },
                    singleLine = true,
                    isError = model.inputError != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (type == EntryType.STEPS) KeyboardType.Number else KeyboardType.Decimal
                    ),
                )
                DateButton("Дата", LocalDate.parse(model.day), editable) { model.day = it.toString() }
                OutlinedTextField(
                    model.time, { model.time = it }, enabled = editable,
                    label = { Text("Время (ЧЧ:ММ)") },
                    singleLine = true,
                    isError = model.inputError != null,
                )
                if (type == EntryType.STEPS) OutlinedTextField(
                    model.minutes, { model.minutes = it }, enabled = editable,
                    label = { Text("Длительность, мин") },
                    singleLine = true,
                    isError = model.inputError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (!editable) {
                    Text(
                        "Создано другим приложением: только просмотр",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                (model.inputError ?: model.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (model.entry != null && editable) TextButton(
                    { if (model.confirmDelete) model.delete() else model.confirmDelete = true },
                    enabled = !model.busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(if (model.confirmDelete) "Подтвердить удаление" else "Удалить") }
            }
        },
        confirmButton = {
            if (editable) Button(model::submit, enabled = !model.busy) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClose) { Text("Закрыть") } },
    )
}
