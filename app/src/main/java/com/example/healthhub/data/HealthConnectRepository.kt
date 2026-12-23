package com.example.healthhub.data

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.healthhub.domain.*
import java.time.Instant
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

abstract class HealthConnectRepository<R : Record>(
    private val client: () -> HealthConnectClient,
    private val ownPackage: String,
    private val recordClass: KClass<R>,
) : HealthRepository {
    private val version = MutableStateFlow(0)
    override val changes = version.asStateFlow()

    protected abstract fun toDraft(record: R): EntryDraft
    protected abstract fun toRecord(draft: EntryDraft, metadata: Metadata): R

    override suspend fun read(from: Instant, to: Instant): List<HealthEntry> {
        val result = mutableListOf<HealthEntry>()
        var token: String? = null
        do {
            val page = client().readRecords(
                ReadRecordsRequest(recordClass, TimeRangeFilter.between(from, to), ascendingOrder = false, pageToken = token)
            )
            page.records.forEach {
                result += HealthEntry(it.metadata.id, toDraft(it), it.metadata.dataOrigin.packageName == ownPackage)
            }
            token = page.pageToken
        } while (!token.isNullOrEmpty())
        return result
    }

    override suspend fun insert(draft: EntryDraft) {
        client().insertRecords(listOf(toRecord(draft, Metadata.manualEntry())))
        notifyChanged()
    }

    override suspend fun update(id: String, draft: EntryDraft) {
        client().updateRecords(listOf(toRecord(draft, Metadata.manualEntryWithId(id))))
        notifyChanged()
    }

    override suspend fun delete(id: String) {
        client().deleteRecords(recordClass, listOf(id), emptyList())
        notifyChanged()
    }

    private fun notifyChanged() = version.update { it + 1 }
}
