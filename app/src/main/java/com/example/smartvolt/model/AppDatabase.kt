package com.example.smartvolt.model


import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Asistencia::class, SolicitudHoraExtra::class], version = 5, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {

    abstract fun asistenciaDAO(): AsistenciaDAO
    abstract fun solicitudDAO(): SolicitudDAO

    companion object {
        @Volatile
        private var INSTANCIA: AppDatabase? = null

        // tabla horas extras
        val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `solicitudes_horas_extra` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`operarioId` TEXT NOT NULL, " +
                        "`nombreOperario` TEXT NOT NULL, " +
                        "`faena` TEXT NOT NULL, " +
                        "`fecha` TEXT NOT NULL, " +
                        "`horas` REAL NOT NULL, " +
                        "`motivo` TEXT NOT NULL, " +
                        "`estado` TEXT NOT NULL, " +
                        "`comentarioSupervisor` TEXT, " +
                        "`revisadaPor` TEXT, " +
                        "`creadaEn` TEXT NOT NULL)"
                )
            }
        }

        val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `asistencias` ADD COLUMN `fechaHoraUtc` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `asistencias` ADD COLUMN `fuenteHora` TEXT NOT NULL DEFAULT 'TELEFONO'")
                db.execSQL("ALTER TABLE `asistencias` ADD COLUMN `desfaseRelojSeg` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `asistencias` ADD COLUMN `tiempoArranqueMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `asistencias` ADD COLUMN `arranque` INTEGER NOT NULL DEFAULT -1")
            }
        }

        val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `asistencias` ADD COLUMN `fotoEntrada` TEXT")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCIA ?: synchronized(this) {
                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "base_smartvolt_asistencia"
                )
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1)
                    .addMigrations(MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                    .build()
                INSTANCIA = instancia
                instancia
            }
        }
    }
}
