package com.example.healthhub.domain

import java.time.Instant
import kotlinx.coroutines.flow.StateFlow

interface HealthReader {
    val changes: StateFlow<Int>
    suspend fun read(from: Instant, to: Instant): List<HealthEntry>
}

interface HealthWriter {
    suspend fun insert(draft: EntryDraft)
    suspend fun update(id: String, draft: EntryDraft)
    suspend fun delete(id: String)
}

interface HealthRepository : HealthReader, HealthWriter
