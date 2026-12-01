package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TestEntity::class, AttemptEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun testDao(): TestDao
    abstract fun attemptDao(): AttemptDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tests ADD COLUMN resultVisibility TEXT NOT NULL DEFAULT 'HIDDEN'")
                db.execSQL("ALTER TABLE attempts ADD COLUMN resultVisibility TEXT NOT NULL DEFAULT 'HIDDEN'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tests ADD COLUMN testCategory TEXT NOT NULL DEFAULT 'WEEKEND'")
                db.execSQL("ALTER TABLE tests ADD COLUMN scheduledDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tests ADD COLUMN syllabusNotes TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE attempts ADD COLUMN studentId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attempts ADD COLUMN studentName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attempts ADD COLUMN studentSection TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attempts ADD COLUMN studentState TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attempts ADD COLUMN studentRollNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attempts ADD COLUMN studentPhotoBase64 TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medprep_neetpg.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
