package com.example.smartvolt

import com.example.smartvolt.data.HashClave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HashClaveTest {

    @Test
    fun claveCorrecta_seVerifica() {
        val sal = HashClave.generarSal()
        val hash = HashClave.calcularHash("Ejemplo123", sal)
        assertTrue(HashClave.verificar("Ejemplo123", sal, hash))
    }

    @Test
    fun claveIncorrecta_noSeVerifica() {
        val sal = HashClave.generarSal()
        val hash = HashClave.calcularHash("Ejemplo123", sal)
        assertFalse(HashClave.verificar("ejemplo123", sal, hash))
        assertFalse(HashClave.verificar("Ejemplo124", sal, hash))
        assertFalse(HashClave.verificar("", sal, hash))
    }

    @Test
    fun mismaClaveYSal_daSiempreElMismoHash() {
        val sal = HashClave.generarSal()
        assertEquals(HashClave.calcularHash("Muestra2026", sal), HashClave.calcularHash("Muestra2026", sal))
    }

    @Test
    fun mismaClaveConDistintaSal_daHashDistinto() {
        assertNotEquals(
            HashClave.calcularHash("Muestra2026", HashClave.generarSal()),
            HashClave.calcularHash("Muestra2026", HashClave.generarSal())
        )
    }

    @Test
    fun elHashNoContieneLaClave() {
        val hash = HashClave.calcularHash("Ejemplo123", HashClave.generarSal())
        assertFalse(hash.contains("Ejemplo123"))
        assertEquals(64, hash.length) // 256 bits en hexadecimal
    }

    @Test
    fun hashCoincideConValorDeReferencia() {
        assertEquals(
            REFERENCIA,
            HashClave.calcularHash("Ejemplo123", "00".repeat(16))
        )
    }

    companion object {
        const val REFERENCIA = "2b8b53e14539166d086308d42d47b239ea8acc9043e99bfe598cad609cf52779"
    }
}
