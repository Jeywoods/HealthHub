package com.example.healthhub.ui.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.healthhub.di.AppContainer
import com.example.healthhub.domain.EntryType
import com.example.healthhub.ui.components.DateButton
import java.time.LocalDate

private val timeTransformation = VisualTransformation { text ->
    val raw = text.text
    val formatted = if (raw.length <= 2) raw else "${raw.take(2)}:${raw.drop(2)}"
    TransformedText(
        AnnotatedString(formatted),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                if (offset <= 2) offset else offset + 1

            override fun transformedToOriginal(offset: Int): Int =
                if (offset <= 2) offset else offset - 1
        },
    )
}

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
    val valueError = model.valueError
    val dateError = model.dateError
    val timeError = model.timeError
    val minutesError = model.minutesError

    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.widthIn(min = 340.dp),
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
                    model.value, model::changeValue, enabled = editable,
                    label = { Text(type.unit) },
                    singleLine = true,
                    isError = valueError != null,
                    supportingText = if (valueError != null) { { Text(valueError) } } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (type == EntryType.STEPS) KeyboardType.Number else KeyboardType.Decimal
                    ),
                )
                OutlinedTextField(
                    model.time, model::changeTime, enabled = editable,
                    label = { Text("Время (ЧЧ:ММ)") },
                    singleLine = true,
                    visualTransformation = timeTransformation,
                    isError = timeError != null,
                    supportingText = if (timeError != null) { { Text(timeError) } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (type == EntryType.STEPS) OutlinedTextField(
                    model.minutes, model::changeMinutes, enabled = editable,
                    label = { Text("Длительность, мин") },
                    singleLine = true,
                    isError = minutesError != null,
                    supportingText = if (minutesError != null) { { Text(minutesError) } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                DateButton("Дата", LocalDate.parse(model.day), editable, model::changeDay)
                if (dateError != null) Text(
                    dateError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!editable) {
                    Text(
                        "Создано другим приложением: только просмотр",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                model.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                if (model.entry != null && editable) TextButton(
                    { model.confirmDelete = true },
                    enabled = !model.busy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Удалить") }
                TextButton(
                    onClose,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) { Text("Закрыть") }
                if (editable) Button(
                    model::submit,
                    enabled = !model.busy,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) { Text("Сохранить") }
            }
        },
    )
    if (model.confirmDelete) AlertDialog(
        onDismissRequest = { model.confirmDelete = false },
        title = { Text("Удалить запись?") },
        text = { Text("Запись будет удалена из Health Connect") },
        confirmButton = {
            TextButton(
                {
                    model.confirmDelete = false
                    model.delete()
                },
                enabled = !model.busy,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Удалить") }
        },
        dismissButton = {
            TextButton({ model.confirmDelete = false }) { Text("Отмена") }
        },
    )
}
