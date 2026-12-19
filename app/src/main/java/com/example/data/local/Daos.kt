package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules")
    suspend fun getAllRulesOnce(): List<AppRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AppRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<AppRuleEntity>)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)

    @Query("DELETE FROM app_rules")
    suspend fun clearAllRules()
}

@Dao
interface TrafficEventDao {
    @Query("SELECT * FROM traffic_events ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentEvents(): Flow<List<TrafficEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: TrafficEventEntity)

    @Query("DELETE FROM traffic_events")
    suspend fun clearEvents()

    @Query("DELETE FROM traffic_events WHERE id NOT IN (SELECT id FROM traffic_events ORDER BY timestamp DESC LIMIT 500)")
    suspend fun trimOldEvents()
}

@Dao
interface NetworkProfileDao {
    @Query("SELECT * FROM network_profiles ORDER BY createdAt DESC")
    fun observeProfiles(): Flow<List<NetworkProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: NetworkProfileEntity)

    @Query("DELETE FROM network_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)
}
