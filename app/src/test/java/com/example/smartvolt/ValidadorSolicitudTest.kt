package com.example.smartvolt

import com.example.smartvolt.model.ValidadorSolicitud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorSolicitudTest {

    private val hoy = "2026-11-30"

    @Test
    fun fecha_hoyOFutura_esValida() {
        assertNull(ValidadorSolicitud.validarFecha("2026-11-30", hoy))
        assertNull(ValidadorSolicitud.validarFecha("2026-12-30", hoy)) // justo 30 dias
    }

    @Test
    fun fecha_vacia_pasada_oMuyLejana_daError() {
        assertEquals("Elige el día de las horas extras", ValidadorSolicitud.validarFecha(null, hoy))
        assertEquals("Elige el día de las horas extras", ValidadorSolicitud.validarFecha("  ", hoy))
        assertEquals(
            "No puedes pedir horas extras para un día pasado",
            ValidadorSolicitud.validarFecha("2026-11-29", hoy)
        )
        assertNotNull(ValidadorSolicitud.validarFecha("2026-12-31", hoy))
    }

    @Test
    fun horas_validas_conComaOPunto() {
        listOf("0,5", "1", "1.5", "2,5", "4", " 3 ").forEach {
            assertNull("debería ser válido: $it", ValidadorSolicitud.validarHoras(it))
        }
        assertEquals(1.5, ValidadorSolicitud.leerHoras("1,5")!!, 0.0)
    }

    @Test
    fun horas_invalidas() {
        assertEquals("Ingresa la cantidad de horas", ValidadorSolicitud.validarHoras(""))
        assertEquals("Ingresa un número (ej: 2 o 1,5)", ValidadorSolicitud.validarHoras("dos"))
        assertEquals("Debe ser entre 0,5 y 4 horas", ValidadorSolicitud.validarHoras("0"))
        assertEquals("Debe ser entre 0,5 y 4 horas", ValidadorSolicitud.validarHoras("4,5"))
        assertEquals("Usa intervalos de media hora (ej: 1,5)", ValidadorSolicitud.validarHoras("1,25"))
    }

    @Test
    fun motivo_largoMinimoYMaximo() {
        assertNull(ValidadorSolicitud.validarMotivo("Mantención de transformador"))
        assertNotNull(ValidadorSolicitud.validarMotivo("corto"))
        assertNotNull(ValidadorSolicitud.validarMotivo("          ")) // solo espacios
        assertNotNull(ValidadorSolicitud.validarMotivo("x".repeat(201)))
    }

    @Test
    fun comentarioRechazo_esObligatorio() {
        assertNotNull(ValidadorSolicitud.validarComentarioRechazo(""))
        assertNull(ValidadorSolicitud.validarComentarioRechazo("Sin presupuesto"))
    }

    @Test
    fun formatearHoras() {
        assertEquals("2 h", ValidadorSolicitud.formatearHoras(2.0))
        assertEquals("1,5 h", ValidadorSolicitud.formatearHoras(1.5))
    }
}
