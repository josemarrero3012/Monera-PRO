package com.josemanuel.monera.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [OperacionEntity::class], version = 2, exportSchema = false)
abstract class MoneraDatabase : RoomDatabase() {

    abstract fun operacionDao(): OperacionDao

    companion object {
        @Volatile

        private var INSTANCE: MoneraDatabase? = null

        /** Versión 2: añade el saldo inicial sin perder las operaciones que ya había guardadas. */
        val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE operaciones ADD COLUMN esSaldoInicial INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE operaciones ADD COLUMN precioMedioConocido INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getDatabase(context: Context): MoneraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MoneraDatabase::class.java,
                    "monera_room.db"
                ).addMigrations(MIGRACION_1_2).build()
                INSTANCE = instance
                instance
            }
        }
    }
}