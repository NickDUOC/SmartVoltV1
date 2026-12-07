package com.example.smartvolt

import com.example.smartvolt.model.Ancla
import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.CalculoHora
import com.example.smartvolt.model.FuenteHora
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculoHoraTest {

    // 30-11-2026 19:00:00 utc = 16:00:00 en chile (horario de verano, utc-3)
    private val utcReal = CalculoHora.leerUtc("2026-11-30T19:00:00Z")!!
    private val ancla = Ancla(utcMs = utcReal, elapsedMs = 1_000_000, arranque = 7)

    @Test
    fun formatos_utcYHoraDeChile() {
        assertEquals("2026-11-30T19:00:00Z", CalculoHora.formatoUtc(utcReal))
        assertEquals("2026-11-30 16:00:00", CalculoHora.formatoLocal(utcReal))
    }

    @Test
    fun leerFechaHttp_cabeceraDate() {
        assertEquals(utcReal, CalculoHora.leerFechaHttp("Mon, 30 Nov 2026 19:00:00 GMT"))
        assertNull(CalculoHora.leerFechaHttp(null))
        assertNull(CalculoHora.leerFechaHttp("  "))
        assertNull(CalculoHora.leerFechaHttp("no es fecha"))
    }

    @Test
    fun conAncla_laHoraSaleDelRelojInterno_noDelTelefono() {
        // pasaron 90 s en el reloj interno; el usuario adelanto el telefono 1 hora
        val telefono = utcReal + 90_000 + 3_600_000
        val sello = CalculoHora.sellar(telefono, elapsedMs = 1_090_000, ancla = ancla)
        assertEquals(utcReal + 90_000, sello.utcMs)
        assertEquals(FuenteHora.SERVIDOR, sello.fuente)
        assertEquals(3600L, sello.desfaseSeg)
        assertTrue(CalculoHora.relojAlterado(sello.desfaseSeg))
    }

    @Test
    fun sinAncla_usaElTelefonoSinVerificar() {
        val sello = CalculoHora.sellar(telefonoMs = 123_000, elapsedMs = 5, ancla = null)
        assertEquals(123_000L, sello.utcMs)
        assertEquals(FuenteHora.TELEFONO, sello.fuente)
    }

    @Test
    fun desfasePequeno_noEsAlteracion() {
        assertFalse(CalculoHora.relojAlterado(30))
        assertFalse(CalculoHora.relojAlterado(-120))
        assertTrue(CalculoHora.relojAlterado(-121))
    }

    // marca hecha sin conexion con el telefono atrasado 2 horas
    private fun marcaOffline(arranque: Int, fuente: String = "TELEFONO"): Asistencia {
        val telefono = utcReal - 600_000 - 7_200_000 // real: 10 min antes del ancla; telefono: -2 h mas
        return Asistencia(
            id = 1, operarioId = "OP-1", faena = "F", tipoMarca = "ENTRADA",
            fechaHora = CalculoHora.formatoLocal(telefono), latitud = 0.0, longitud = 0.0,
            fechaHoraUtc = CalculoHora.formatoUtc(telefono), fuenteHora = fuente,
            tiempoArranqueMs = 400_000, arranque = arranque
        )
    }

    @Test
    fun corregir_marcaOfflineDelMismoEncendido() {
        val corregida = CalculoHora.corregir(marcaOffline(arranque = 7), ancla)!!
        assertEquals("2026-11-30 15:50:00", corregida.fechaHora) // 16:00 - 10 min
        assertEquals("2026-11-30T18:50:00Z", corregida.fechaHoraUtc)
        assertEquals(FuenteHora.CORREGIDA.name, corregida.fuenteHora)
        assertEquals(-7200L, corregida.desfaseRelojSeg)
    }

    @Test
    fun corregir_noSePuedeSiElTelefonoSeReinicio() {
        assertNull(CalculoHora.corregir(marcaOffline(arranque = 6), ancla))
        assertNull(CalculoHora.corregir(marcaOffline(arranque = -1), ancla))
    }

    @Test
    fun corregir_noTocaMarcasYaVerificadas() {
        assertNull(CalculoHora.corregir(marcaOffline(arranque = 7, fuente = "SERVIDOR"), ancla))
    }
    @Test
    fun corregir_conservaMarcasAntiguasSinFechaUtc() {
        assertNull(CalculoHora.corregir(marcaOffline(arranque = 7).copy(fechaHoraUtc = ""), ancla))
    }
}
