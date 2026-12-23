package com.example.healthhub.domain

import java.time.Instant

enum class EntryType(
    val title: String,
    val unit: String,
    val range: ClosedFloatingPointRange<Double>,
    val whole: Boolean
) {
    STEPS("Шаги", "шагов", 1.0..1_000_000.0, true),
    WEIGHT("Вес", "кг", 1.0..1000.0, false)
}

data class EntryDraft(
    val value: Double,
    val start: Instant,
    val end: Instant
)

data class HealthEntry(
    val id: String,
    val data: EntryDraft,
    val isEditable: Boolean
)
