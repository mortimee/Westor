package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "traffic_events")
data class TrafficEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String,
    val appName: String,
    val protocol: String,
    val destinationIp: String,
    val destinationPort: Int,
    val action: String,
    val bytesCount: Int
)
