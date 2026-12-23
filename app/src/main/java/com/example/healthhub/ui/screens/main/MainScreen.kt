package com.example.healthhub.ui.screens.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.healthhub.di.AppContainer
import com.example.healthhub.domain.EntryType
import com.example.healthhub.ui.components.DateRangeButton
import com.example.healthhub.ui.components.EntryCard
import com.example.healthhub.ui.components.format
import com.example.healthhub.ui.screens.editor.EntryDialog
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel, container: AppContainer) {
    val request = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { vm.refresh() }
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose {} }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("HealthHub") },
                actions = {
                    if (vm.available && vm.granted) {
                        DateRangeButton(vm.from, vm.to, vm::setRange)
                    }
                },
            )
        },
        floatingActionButton = {
            if (vm.available && vm.granted) {
                FloatingActionButton({ vm.open(null) }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!vm.available) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Health Connect недоступен. Установите или обновите его.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                return@Column
            }
            if (!vm.granted) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Нужен доступ к шагам и весу",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button({ request.launch(vm.permissions) }) { Text("Разрешить доступ") }
                    vm.error?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
                return@Column
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                EntryType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = vm.type == type,
                        onClick = { vm.select(type) },
                        shape = SegmentedButtonDefaults.itemShape(index, EntryType.entries.size),
                        modifier = Modifier.height(48.dp),
                        icon = {},
                        label = { Text(type.title) },
                    )
                }
            }
            if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (vm.editor == null) vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (!vm.loading && vm.entries.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "За этот период записей нет",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    if (vm.type == EntryType.STEPS) {
                        vm.stepDays.forEach { (day, dayEntries) ->
                            item(key = "day-$day") {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        day.format(dayFormat),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        "${format(dayEntries.sumOf { it.data.value })} ${EntryType.STEPS.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            items(dayEntries, key = { it.id }) { entry ->
                                EntryCard(entry, vm.type) { vm.open(entry) }
                            }
                        }
                    } else {
                        items(vm.entries, key = { it.id }) { entry ->
                            EntryCard(entry, vm.type) { vm.open(entry) }
                        }
                    }
                }
            }
        }
    }
    vm.editor?.let { EntryDialog(it, container, vm::close) }
}
