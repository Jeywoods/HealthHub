package com.example.healthhub

import com.example.healthhub.domain.*
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class SaveEntryTest {
    private val now = Instant.parse("2026-01-01T12:00:00Z")
    private val save = SaveEntry { now }

    @Test fun validWeight() = assertNull(save.validate(EntryType.WEIGHT, EntryDraft(70.5, now, now)))
    @Test fun fractionalSteps() =
        assertNotNull(save.validate(EntryType.STEPS, EntryDraft(1.5, now.minusSeconds(60), now)))
    @Test fun future() =
        assertNotNull(save.validate(EntryType.WEIGHT, EntryDraft(70.0, now.plusSeconds(1), now.plusSeconds(1))))
}
