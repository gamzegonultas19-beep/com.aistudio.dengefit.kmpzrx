package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BodyMeasurementSnapshot
import com.example.data.model.CycleSettings
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodItem
import com.example.data.model.FoodLogEntry
import com.example.data.model.UserProfile
import com.example.data.model.WaterLogEntry

@Database(
    entities = [
        UserProfile::class,
        FoodItem::class,
        FoodLogEntry::class,
        WaterLogEntry::class,
        BodyMeasurementSnapshot::class,
        ExerciseLogEntry::class,
        CycleSettings::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DengeDatabase : RoomDatabase() {
    abstract fun dengeDao(): DengeDao

    companion object {
        @Volatile
        private var INSTANCE: DengeDatabase? = null

        fun getInstance(context: Context): DengeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DengeDatabase::class.java,
                    "denge_offline.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
