package com.example.healthhub.domain

import java.time.Instant

class SaveEntry(private val now: () -> Instant = Instant::now) {
    fun validate(type: EntryType, d: EntryDraft): String? = when {
        d.value !in type.range -> "Значение вне диапазона ${type.range.start.toInt()}–${type.range.endInclusive.toInt()}"
        type.whole && d.value % 1 != 0.0 -> "Нужно целое число"
        type == EntryType.STEPS && d.end <= d.start -> "Длительность должна быть больше нуля"
        d.end > now() -> "Время не может быть в будущем"
        else -> null
    }

    suspend operator fun invoke(writer: HealthWriter, type: EntryType, id: String?, draft: EntryDraft) {
        validate(type, draft)?.let { throw IllegalArgumentException(it) }
        if (id == null) writer.insert(draft) else writer.update(id, draft)
    }
}
