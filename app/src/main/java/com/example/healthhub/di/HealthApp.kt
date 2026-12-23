package com.example.healthhub.di

import android.app.Application
import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import com.example.healthhub.data.*
import com.example.healthhub.domain.*

class AppContainer(private val context: Context) {
    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    val repositories: Map<EntryType, HealthRepository> = mapOf(
        EntryType.STEPS to StepsRepository({ client }, context.packageName),
        EntryType.WEIGHT to WeightRepository({ client }, context.packageName),
    )
    val saveEntry = SaveEntry()
    val permissions = listOf(StepsRecord::class, WeightRecord::class).flatMap {
        listOf(HealthPermission.getReadPermission(it), HealthPermission.getWritePermission(it))
    }.toSet()

    fun isAvailable() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    suspend fun hasPermissions() = client.permissionController.getGrantedPermissions().containsAll(permissions)
}

class HealthApp : Application() {
    val container by lazy { AppContainer(this) }
}
