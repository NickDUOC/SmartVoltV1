package com.example.smartvolt

import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.ResumenHoras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumenHorasTest {

    private var siguienteId = 1
    private fun marca(tipo: String, fechaHora: String, sincronizado: Boolean = false) =
        Asistencia(siguienteId++, "OP-1", "Faena", tipo, fechaHora, 0.0, 0.0, sincronizado)

    @Test
    fun minutosEntre_calculaLaDiferencia() {
        assertEquals(452, ResumenHoras.minutosEntre("2026-11-30 08:00:00", "2026-11-30 15:32:00"))
        assertEquals(0, ResumenHoras.minutosEntre("2026-11-30 10:00:00", "2026-11-30 09:00:00"))
        assertEquals(0, ResumenHoras.minutosEntre("fecha mala", "2026-11-30 09:00:00"))
    }

    @Test
    fun formatearDuracion_usaHorasYMinutos() {
        assertEquals("45 min", ResumenHoras.formatearDuracion(45))
        assertEquals("2 h", ResumenHoras.formatearDuracion(120))
        assertEquals("7 h 32 min", ResumenHoras.formatearDuracion(452))
        assertEquals("0 min", ResumenHoras.formatearDuracion(0))
    }

    @Test
    fun agruparPorDia_sumaLosTurnosDeCadaDia() {
        val dias = ResumenHoras.agruparPorDia(
            listOf(
                marca("ENTRADA", "2026-11-29 08:00:00"),
                marca("SALIDA", "2026-11-29 17:30:00"),
                marca("ENTRADA", "2026-11-30 08:00:00"),
                marca("SALIDA", "2026-11-30 12:00:00"),
                marca("ENTRADA", "2026-11-30 13:00:00"),
                marca("SALIDA", "2026-11-30 18:00:00")
            )
        )
        assertEquals(listOf("2026-11-30", "2026-11-29"), dias.map { it.fecha }) // mas nuevo primero
        assertEquals(9 * 60L, dias[0].minutosTrabajados)
        assertEquals(9 * 60L + 30, dias[1].minutosTrabajados)
        assertEquals(4, dias[0].marcas.size)
        assertEquals("2026-11-30 18:00:00", dias[0].marcas.first().fechaHora) // mas nueva primero
    }

    @Test
    fun agruparPorDia_turnoDeNocheCuentaEnElDiaDeEntrada() {
        val dias = ResumenHoras.agruparPorDia(
            listOf(
                marca("ENTRADA", "2026-11-29 22:00:00"),
                marca("SALIDA", "2026-11-30 06:00:00")
            )
        )
        assertEquals(8 * 60L, dias.first { it.fecha == "2026-11-29" }.minutosTrabajados)
        assertEquals(0L, dias.first { it.fecha == "2026-11-30" }.minutosTrabajados)
    }

    @Test
    fun agruparPorDia_marcaTurnoAbierto() {
        val dias = ResumenHoras.agruparPorDia(listOf(marca("ENTRADA", "2026-11-30 08:00:00")))
        assertTrue(dias.single().turnoAbierto)
        assertEquals(0L, dias.single().minutosTrabajados)
    }

    @Test
    fun agruparPorDia_listaVacia() {
        assertTrue(ResumenHoras.agruparPorDia(emptyList()).isEmpty())
    }

    @Test
    fun minutosUltimos7Dias_soloCuentaLaUltimaSemana() {
        val dias = ResumenHoras.agruparPorDia(
            listOf(
                marca("ENTRADA", "2026-11-20 08:00:00"), // fuera de la semana
                marca("SALIDA", "2026-11-20 16:00:00"),
                marca("ENTRADA", "2026-11-24 08:00:00"), // justo 6 dias antes
                marca("SALIDA", "2026-11-24 10:00:00"),
                marca("ENTRADA", "2026-11-30 08:00:00"),
                marca("SALIDA", "2026-11-30 09:30:00")
            )
        )
        assertEquals(3 * 60L + 30, ResumenHoras.minutosUltimos7Dias(dias, "2026-11-30"))
    }

    @Test
    fun etiquetaDia_hoyAyerYFecha() {
        assertEquals("Hoy", ResumenHoras.etiquetaDia("2026-11-30", "2026-11-30"))
        assertEquals("Ayer", ResumenHoras.etiquetaDia("2026-11-29", "2026-11-30"))
        val otra = ResumenHoras.etiquetaDia("2026-11-24", "2026-11-30")
        assertTrue(otra.contains("24"))
        assertFalse(otra.contains("."))
    }

    @Test
    fun sumarDias_cruzaMesesYAnios() {
        assertEquals("2026-12-01", ResumenHoras.sumarDias("2026-11-30", 1))
        assertEquals("2027-01-05", ResumenHoras.sumarDias("2026-12-31", 5))
        assertEquals("2026-11-24", ResumenHoras.sumarDias("2026-11-30", -6))
        assertEquals(null, ResumenHoras.sumarDias("no es fecha", 1))
    }
}
