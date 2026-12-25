package com.splitcheck.app.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.splitcheck.app.data.local.dao.ExpenseDao
import com.splitcheck.app.data.local.dao.FriendDao
import com.splitcheck.app.data.local.dao.RateDao
import com.splitcheck.app.data.local.entity.ExpenseEntity
import com.splitcheck.app.data.local.entity.ExpenseShareEntity
import com.splitcheck.app.data.local.entity.FriendEntity
import com.splitcheck.app.data.local.entity.RateEntity

@Database(
    entities = [FriendEntity::class, ExpenseEntity::class, ExpenseShareEntity::class, RateEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun friendDao(): FriendDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun rateDao(): RateDao

    companion object {
        const val ME_NAME = "Я"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expenses ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("ALTER TABLE expenses ADD COLUMN is_settlement INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "splitcheck.db")
                .addMigrations(MIGRATION_1_2)
                .addCallback(SeedMeCallback)
                .build()
    }

    object SeedMeCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("INSERT INTO friends (name, is_me) VALUES (?, 1)", arrayOf(ME_NAME))
        }
    }
}
