package com.example.data.repository

import com.example.data.local.AppRuleDao
import com.example.data.local.AppRuleEntity
import com.example.data.local.NetworkProfileDao
import com.example.data.local.NetworkProfileEntity
import com.example.data.local.TrafficEventDao
import com.example.data.local.TrafficEventEntity
import com.example.data.model.NetworkMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

class NetRouteRepository(
    private val appRuleDao: AppRuleDao,
    private val trafficEventDao: TrafficEventDao,
    private val networkProfileDao: NetworkProfileDao
) {
    val rulesMapFlow: Flow<Map<String, NetworkMode>> =
        appRuleDao.observeAllRules().map { list ->
            list.associate { it.packageName to it.mode }
        }

    val recentTrafficEvents: Flow<List<TrafficEventEntity>> =
        trafficEventDao.observeRecentEvents()

    val savedProfiles: Flow<List<NetworkProfileEntity>> =
        networkProfileDao.observeProfiles()

    suspend fun getRulesMapOnce(): Map<String, NetworkMode> =
        appRuleDao.getAllRulesOnce().associate { it.packageName to it.mode }

    suspend fun setAppMode(packageName: String, mode: NetworkMode) {
        if (mode == NetworkMode.AUTO) {
            appRuleDao.deleteRule(packageName)
        } else {
            appRuleDao.upsertRule(AppRuleEntity(packageName = packageName, mode = mode))
        }
    }

    suspend fun setBatchModes(updates: Map<String, NetworkMode>) {
        val toDelete = updates.filterValues { it == NetworkMode.AUTO }.keys
        val toUpsert = updates.filterValues { it != NetworkMode.AUTO }
            .map { (pkg, mode) -> AppRuleEntity(packageName = pkg, mode = mode) }
        toDelete.forEach { appRuleDao.deleteRule(it) }
        if (toUpsert.isNotEmpty()) {
            appRuleDao.upsertRules(toUpsert)
        }
    }

    suspend fun resetAllRules() {
        appRuleDao.clearAllRules()
    }

    suspend fun logTrafficEvent(event: TrafficEventEntity) {
        trafficEventDao.insertEvent(event)
        trafficEventDao.trimOldEvents()
    }

    suspend fun clearTrafficEvents() {
        trafficEventDao.clearEvents()
    }

    suspend fun saveCurrentRulesAsProfile(name: String, description: String) {
        val currentRules = getRulesMapOnce()
        val json = JSONObject()
        currentRules.forEach { (pkg, mode) -> json.put(pkg, mode.name) }
        networkProfileDao.insertProfile(
            NetworkProfileEntity(
                name = name.trim(),
                description = description.trim(),
                rulesJson = json.toString(),
                ruleCount = currentRules.size
            )
        )
    }

    suspend fun applyProfile(profile: NetworkProfileEntity) {
        val json = runCatching { JSONObject(profile.rulesJson) }.getOrNull() ?: return
        appRuleDao.clearAllRules()
        val rules = buildList {
            val keys = json.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val modeStr = json.optString(pkg, NetworkMode.AUTO.name)
                val mode = runCatching { NetworkMode.valueOf(modeStr) }.getOrDefault(NetworkMode.AUTO)
                if (mode != NetworkMode.AUTO) {
                    add(AppRuleEntity(packageName = pkg, mode = mode))
                }
            }
        }
        if (rules.isNotEmpty()) {
            appRuleDao.upsertRules(rules)
        }
    }

    suspend fun deleteProfile(profileId: Long) {
        networkProfileDao.deleteProfile(profileId)
    }
}
