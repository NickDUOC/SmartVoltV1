package com.example.smartvolt

import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.EstadoPresencia
import com.example.smartvolt.model.PresenciaEquipo
import com.example.smartvolt.model.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresenciaEquipoTest {

    private val hoy = "2026-11-30"
    private val ahora = "2026-11-30 12:00:00"

    private fun operario(nombre: String, id: String) =
        Usuario("$id@duocuc.cl", "hash", "sal", nombre, id, "Smart-Volt Norte")

    private var siguienteId = 1
    private fun marca(id: String, tipo: String, fechaHora: String, sincronizado: Boolean = true) =
        Asistencia(siguienteId++, id, "Smart-Volt Norte", tipo, fechaHora, 0.0, 0.0, sincronizado)

    private val ana = operario("Ana", "OP-1")
    private val beto = operario("Beto", "OP-2")
    private val caro = operario("Caro", "OP-3")

    @Test
    fun estados_enFaenaSalioYSinMarcar() {
        val lista = PresenciaEquipo.calcular(
            listOf(ana, beto, caro),
            listOf(
                marca("OP-1", "ENTRADA", "2026-11-30 08:00:00"),
                marca("OP-2", "ENTRADA", "2026-11-30 07:00:00"),
                marca("OP-2", "SALIDA", "2026-11-30 11:00:00")
            ),
            hoy, ahora
        )
        val porNombre = lista.associateBy { it.usuario.nombre }
        assertEquals(EstadoPresencia.EN_FAENA, porNombre["Ana"]!!.estado)
        assertEquals(EstadoPresencia.SALIO, porNombre["Beto"]!!.estado)
        assertEquals(EstadoPresencia.SIN_MARCAR, porNombre["Caro"]!!.estado)
        assertNull(porNombre["Caro"]!!.ultimaMarca)
        // orden: en faena, salio, sin marcar
        assertEquals(listOf("Ana", "Beto", "Caro"), lista.map { it.usuario.nombre })
    }

    @Test
    fun minutosHoy_cuentaTurnosCerradosYElAbierto() {
        val lista = PresenciaEquipo.calcular(
            listOf(ana),
            listOf(
                marca("OP-1", "ENTRADA", "2026-11-30 06:00:00"),
                marca("OP-1", "SALIDA", "2026-11-30 08:00:00"),
                marca("OP-1", "ENTRADA", "2026-11-30 10:30:00")
            ),
            hoy, ahora
        )
        assertEquals(2 * 60L + 90, lista.single().minutosHoy)
    }

    @Test
    fun entradaDeAyerSinSalida_esOlvidoDeSalida() {
        val p = PresenciaEquipo.calcular(
            listOf(ana),
            listOf(marca("OP-1", "ENTRADA", "2026-11-29 08:00:00")),
            hoy, ahora
        ).single()
        assertEquals(EstadoPresencia.EN_FAENA, p.estado)
        assertTrue(p.olvidoSalida)
        assertEquals(0L, p.minutosHoy)
    }

    @Test
    fun salidaDeAyer_hoySinMarcar() {
        val p = PresenciaEquipo.calcular(
            listOf(ana),
            listOf(
                marca("OP-1", "ENTRADA", "2026-11-29 08:00:00"),
                marca("OP-1", "SALIDA", "2026-11-29 17:00:00")
            ),
            hoy, ahora
        ).single()
        assertEquals(EstadoPresencia.SIN_MARCAR, p.estado)
        assertFalse(p.olvidoSalida)
        assertEquals("2026-11-29 17:00:00", p.ultimaMarca!!.fechaHora)
    }

    @Test
    fun marcasDeOtrosOperarios_noSeMezclan() {
        val p = PresenciaEquipo.calcular(
            listOf(ana),
            listOf(marca("OP-9", "ENTRADA", "2026-11-30 08:00:00")),
            hoy, ahora
        ).single()
        assertEquals(EstadoPresencia.SIN_MARCAR, p.estado)
    }

    @Test
    fun relojAlterado_hoySeAvisa() {
        val p = PresenciaEquipo.calcular(
            listOf(ana),
            listOf(marca("OP-1", "ENTRADA", "2026-11-30 08:00:00").copy(desfaseRelojSeg = -3600)),
            hoy, ahora
        ).single()
        assertTrue(p.relojAlterado)
    }

    @Test
    fun resumen_cuentaEstadosYPendientes() {
        val lista = PresenciaEquipo.calcular(
            listOf(ana, beto, caro),
            listOf(
                marca("OP-1", "ENTRADA", "2026-11-30 08:00:00", sincronizado = false),
                marca("OP-2", "ENTRADA", "2026-11-30 07:00:00", sincronizado = false),
                marca("OP-2", "SALIDA", "2026-11-30 11:00:00", sincronizado = false)
            ),
            hoy, ahora
        )
        val r = PresenciaEquipo.resumen(lista)
        assertEquals(1, r.enFaena)
        assertEquals(1, r.salieron)
        assertEquals(1, r.sinMarcar)
        assertEquals(3, r.pendientes)
    }
}
