package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.NetworkMode

class NetRouteTypeConverters {
    @TypeConverter
    fun fromNetworkMode(mode: NetworkMode): String = mode.name

    @TypeConverter
    fun toNetworkMode(value: String): NetworkMode =
        runCatching { NetworkMode.valueOf(value) }.getOrDefault(NetworkMode.AUTO)
}

@Database(
    entities = [
        AppRuleEntity::class,
        TrafficEventEntity::class,
        NetworkProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(NetRouteTypeConverters::class)
abstract class NetRouteDatabase : RoomDatabase() {
    abstract fun appRuleDao(): AppRuleDao
    abstract fun trafficEventDao(): TrafficEventDao
    abstract fun networkProfileDao(): NetworkProfileDao

    companion object {
        @Volatile
        private var INSTANCE: NetRouteDatabase? = null

        fun getInstance(context: Context): NetRouteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NetRouteDatabase::class.java,
                    "netroute_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
