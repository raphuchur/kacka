package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        SituationEntity::class,
        FriendGroupEntity::class,
        GroupMemberEntity::class,
        PingLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(KackaConverters::class)
abstract class KackaDatabase : RoomDatabase() {
    abstract fun kackaDao(): KackaDao

    companion object {
        @Volatile
        private var INSTANCE: KackaDatabase? = null

        fun getInstance(context: Context): KackaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KackaDatabase::class.java,
                    "kacka_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
