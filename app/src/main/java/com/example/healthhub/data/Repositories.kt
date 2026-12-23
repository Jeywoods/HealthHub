package com.example.healthhub.data

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import com.example.healthhub.domain.EntryDraft
import java.time.Instant
import java.time.ZoneId

private fun offset(t: Instant) = ZoneId.systemDefault().rules.getOffset(t)

class StepsRepository(client: () -> HealthConnectClient, pkg: String) :
    HealthConnectRepository<StepsRecord>(client, pkg, StepsRecord::class) {
    override fun toDraft(record: StepsRecord) =
        EntryDraft(record.count.toDouble(), record.startTime, record.endTime)

    override fun toRecord(draft: EntryDraft, metadata: Metadata) = StepsRecord(
        startTime = draft.start, startZoneOffset = offset(draft.start),
        endTime = draft.end, endZoneOffset = offset(draft.end),
        count = draft.value.toLong(), metadata = metadata,
    )
}

class WeightRepository(client: () -> HealthConnectClient, pkg: String) :
    HealthConnectRepository<WeightRecord>(client, pkg, WeightRecord::class) {
    override fun toDraft(record: WeightRecord) =
        EntryDraft(record.weight.inKilograms, record.time, record.time)

    override fun toRecord(draft: EntryDraft, metadata: Metadata) = WeightRecord(
        time = draft.start, zoneOffset = offset(draft.start),
        weight = Mass.kilograms(draft.value), metadata = metadata,
    )
}
