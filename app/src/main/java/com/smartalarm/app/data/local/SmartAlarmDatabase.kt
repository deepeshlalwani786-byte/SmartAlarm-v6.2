package com.smartalarm.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.data.model.DefaultCategories
import com.smartalarm.app.data.model.MissedAlarmEntity
import com.smartalarm.app.data.model.TaskEntity
import com.smartalarm.app.data.model.WaterLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        AlarmEntity::class,
        MissedAlarmEntity::class,
        WaterLogEntity::class,
        TaskEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SmartAlarmDatabase : RoomDatabase() {

    abstract fun dao(): SmartAlarmDao

    companion object {
        @Volatile
        private var INSTANCE: SmartAlarmDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amountMl` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `missed_alarms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `alarmId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `scheduledTimeMillis` INTEGER NOT NULL,
                        `loggedAtMillis` INTEGER NOT NULL,
                        `acknowledged` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `alarms` ADD COLUMN `volumePercent` INTEGER")
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `defaultVolumePercent` INTEGER NOT NULL DEFAULT 80")
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `showInEvents` INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): SmartAlarmDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SmartAlarmDatabase::class.java,
                    "smartalarm.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    database.dao().upsertCategories(DefaultCategories.seed)
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
