package com.example.smartvolt

import com.example.smartvolt.model.ValidadorFormulario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorFormularioTest {

    // correo

    @Test
    fun correo_conDominiosPermitidos_esValido() {
        assertNull(ValidadorFormulario.validarCorreo("operario@gmail.com"))
        assertNull(ValidadorFormulario.validarCorreo("ju.perez@duocuc.cl"))
        assertNull(ValidadorFormulario.validarCorreo("maria_g@yahoo.cl"))
    }

    @Test
    fun correo_ignoraMayusculasYEspacios() {
        assertNull(ValidadorFormulario.validarCorreo("  Operario@GMAIL.com  "))
    }

    @Test
    fun correo_vacio_daError() {
        assertEquals("Ingresa tu correo", ValidadorFormulario.validarCorreo(""))
        assertEquals("Ingresa tu correo", ValidadorFormulario.validarCorreo("   "))
    }

    @Test
    fun correo_sinFormato_daErrorDeFormato() {
        listOf("operario", "operario@", "@gmail.com", "operario@gmail", "ope rario@gmail.com").forEach {
            val error = ValidadorFormulario.validarCorreo(it)
            assertNotNull("debería fallar: $it", error)
            assertTrue(error!!.contains("formato"))
        }
    }

    @Test
    fun correo_conDominioNoPermitido_daErrorDeDominio() {
        val error = ValidadorFormulario.validarCorreo("operario@empresa.com")
        assertNotNull(error)
        assertTrue(error!!.startsWith("Dominio no permitido"))
    }

    @Test
    fun correo_conSubdominioParecido_noSeAcepta() {
        // "gmail.com.cl" no es "gmail.com"
        assertNotNull(ValidadorFormulario.validarCorreo("operario@gmail.com.cl"))
    }

    // contrasena

    @Test
    fun clave_conMayusculaNumeroY8Caracteres_esValida() {
        assertNull(ValidadorFormulario.validarClave("Ejemplo123"))
        assertNull(ValidadorFormulario.validarClave("Abcdefg1"))
    }

    @Test
    fun clave_vacia_daError() {
        assertEquals("Ingresa tu contraseña", ValidadorFormulario.validarClave(""))
    }

    @Test
    fun clave_corta_daError() {
        assertEquals(
            "La contraseña debe tener al menos 8 caracteres",
            ValidadorFormulario.validarClave("Abcde1")
        )
    }

    @Test
    fun clave_sinMayuscula_daError() {
        assertEquals(
            "La contraseña debe tener una mayúscula",
            ValidadorFormulario.validarClave("ejemplo123")
        )
    }

    @Test
    fun clave_sinNumero_daError() {
        assertEquals(
            "La contraseña debe tener un número",
            ValidadorFormulario.validarClave("EjemploSin")
        )
    }

    @Test
    fun clave_queIncumpleTodo_listaTodosLosRequisitos() {
        assertEquals(
            "La contraseña debe tener al menos 8 caracteres, una mayúscula, un número",
            ValidadorFormulario.validarClave("abc")
        )
    }
}
