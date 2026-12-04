package com.example.e_money_reader.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CardEntity::class, TransactionEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(TapSaldoConverters::class)
abstract class TapSaldoDatabase : RoomDatabase() {
    abstract fun dao(): TapSaldoDao

    companion object {
        @Volatile
        private var INSTANCE: TapSaldoDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN cardVariant TEXT NOT NULL DEFAULT 'DEFAULT'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN blockColorHex TEXT")
            }
        }

        fun getInstance(context: Context): TapSaldoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TapSaldoDatabase::class.java,
                    "tapsaldo_emoney.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
