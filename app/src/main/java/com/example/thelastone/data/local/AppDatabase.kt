package com.example.thelastone.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.thelastone.data.model.Trip

@Database(
    entities = [
        MessageEntity::class,
        SavedPlaceEntity::class,
        Trip::class
    ],
    version = 4, // 👈 保持版本 4
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun tripDao(): TripDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_places(
                        placeId TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        address TEXT,
                        lat REAL NOT NULL,
                        lng REAL NOT NULL,
                        rating REAL,
                        userRatingsTotal INTEGER,
                        photoUrl TEXT,
                        savedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_saved_places_placeId ON saved_places(placeId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_places ADD COLUMN openingHoursJson TEXT")
                db.execSQL("ALTER TABLE saved_places ADD COLUMN openNow INTEGER")
                db.execSQL("ALTER TABLE saved_places ADD COLUMN openStatusText TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trips` (
                        `id` TEXT NOT NULL, 
                        `createdBy` TEXT NOT NULL, 
                        `name` TEXT NOT NULL, 
                        `locations` TEXT NOT NULL, 
                        `photoUrl` TEXT,              -- 👈 加入這個欄位
                        `totalBudget` INTEGER,
                        `startDate` TEXT,
                        `endDate` TEXT,
                        `activityStart` TEXT,
                        `activityEnd` TEXT,
                        `avgAge` TEXT NOT NULL,
                        `transportPreferences` TEXT NOT NULL,
                        `useGmapsRating` INTEGER NOT NULL,
                        `styles` TEXT NOT NULL,
                        `visibility` TEXT NOT NULL,
                        `members` TEXT NOT NULL,
                        `days` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_trips_id` ON `trips`(`id`)")
            }
        }
    }
}