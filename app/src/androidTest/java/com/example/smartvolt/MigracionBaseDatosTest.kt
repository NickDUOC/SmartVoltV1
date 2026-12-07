package com.example.smartvolt

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.smartvolt.model.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigracionBaseDatosTest {

    private val nombreBase = "migracion-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migracion2a3_conservaLasMarcasYCreaTablaDeSolicitudes() {
        helper.createDatabase(nombreBase, 2).apply {
            execSQL(
                "INSERT INTO asistencias (operarioId, faena, tipoMarca, fechaHora, latitud, longitud, sincronizado) " +
                    "VALUES ('OP-8492', 'Smart-Volt Norte', 'ENTRADA', '2026-11-30 08:00:00', -23.65, -70.39, 0)"
            )
            close()
        }

        // valida que el esquema resultante sea exactamente el que room espera
        val db = helper.runMigrationsAndValidate(nombreBase, 3, true, AppDatabase.MIGRACION_2_3)

        db.query("SELECT operarioId, tipoMarca FROM asistencias").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("OP-8492", c.getString(0))
            assertEquals("ENTRADA", c.getString(1))
        }

        db.execSQL(
            "INSERT INTO solicitudes_horas_extra (operarioId, nombreOperario, faena, fecha, horas, motivo, estado, creadaEn) " +
                "VALUES ('OP-8492', 'Juan Pérez', 'Smart-Volt Norte', '2026-12-01', 2.0, 'Mantención', 'PENDIENTE', '2026-11-30 10:00:00')"
        )
        db.query("SELECT COUNT(*) FROM solicitudes_horas_extra").use { c ->
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
        }
        db.close()
    }

    @Test
    fun migracion3a4_marcasAntiguasQuedanComoHoraDelTelefono() {
        helper.createDatabase(nombreBase, 3).apply {
            execSQL(
                "INSERT INTO asistencias (operarioId, faena, tipoMarca, fechaHora, latitud, longitud, sincronizado) " +
                    "VALUES ('OP-8492', 'Smart-Volt Norte', 'ENTRADA', '2026-11-30 08:00:00', -23.65, -70.39, 0)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(nombreBase, 4, true, AppDatabase.MIGRACION_3_4)

        db.query("SELECT operarioId, fuenteHora, desfaseRelojSeg, arranque FROM asistencias").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("OP-8492", c.getString(0))
            assertEquals("TELEFONO", c.getString(1))
            assertEquals(0, c.getInt(2))
            assertEquals(-1, c.getInt(3))
        }
        db.close()
    }

    @Test
    fun migracion2a4_enCadena() {
        helper.createDatabase(nombreBase, 2).close()
        helper.runMigrationsAndValidate(nombreBase, 4, true, AppDatabase.MIGRACION_2_3, AppDatabase.MIGRACION_3_4).close()
    }
    @Test
    fun migracion4a5_conservaLasMarcasSinExigirFotoAnterior() {
        val base = "migracion-foto-test"
        helper.createDatabase(base, 4).use { db ->
            db.execSQL(
                "INSERT INTO asistencias (operarioId, faena, tipoMarca, fechaHora, latitud, longitud, sincronizado) " +
                    "VALUES ('OP-8492', 'Norte', 'ENTRADA', '2026-11-30 08:00:00', -23.65, -70.39, 0)"
            )
        }
        helper.runMigrationsAndValidate(base, 5, true, AppDatabase.MIGRACION_4_5).use { db ->
            db.query("SELECT operarioId, fotoEntrada FROM asistencias").use { resultado ->
                assertEquals(1, resultado.count)
                resultado.moveToFirst()
                assertEquals("OP-8492", resultado.getString(0))
                assertEquals(true, resultado.isNull(1))
            }
        }
    }
}
