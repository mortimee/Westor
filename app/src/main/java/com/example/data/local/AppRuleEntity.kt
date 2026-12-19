package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.NetworkMode

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val mode: NetworkMode,
    val updatedAt: Long = System.currentTimeMillis()
)
