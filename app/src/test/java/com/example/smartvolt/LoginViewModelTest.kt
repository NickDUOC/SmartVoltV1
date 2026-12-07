package com.example.smartvolt

import com.example.smartvolt.data.AuthRepositorio
import com.example.smartvolt.data.AuthRepositorioLocal
import com.example.smartvolt.data.HashClave
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.Usuario
import com.example.smartvolt.viewmodel.LoginViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LoginViewModelTest {

    private val salPrueba = HashClave.generarSal()
    private val usuarioPrueba = Usuario(
        correo = "prueba@duocuc.cl",
        claveHash = HashClave.calcularHash("Prueba2026", salPrueba),
        sal = salPrueba,
        nombre = "Usuario Prueba",
        operarioId = "OP-0001",
        faena = "Faena Test"
    )

    private val repositorioFalso = object : AuthRepositorio {
        override fun autenticar(correo: String, clave: String): Usuario? =
            usuarioPrueba.takeIf {
                it.correo.equals(correo.trim(), ignoreCase = true) &&
                    HashClave.verificar(clave, it.sal, it.claveHash)
            }
    }

    private lateinit var viewModel: LoginViewModel

    @Before
    fun preparar() {
        Sesion.cerrar()
        viewModel = LoginViewModel(repositorioFalso)
    }

    @After
    fun limpiar() {
        Sesion.cerrar()
    }

    @Test
    fun datosCorrectos_iniciaSesionConEseUsuario() {
        viewModel.onCorreoChange("prueba@duocuc.cl")
        viewModel.onClaveChange("Prueba2026")

        assertTrue(viewModel.iniciarSesion())
        assertEquals(usuarioPrueba, Sesion.usuarioActual.value)
        // la contrasena no queda guardada en el formulario
        assertEquals("", viewModel.uiState.value.clave)
    }

    @Test
    fun correoConDominioNoPermitido_noIniciaSesionYMarcaErrorEnCorreo() {
        viewModel.onCorreoChange("prueba@empresa.com")
        viewModel.onClaveChange("Prueba2026")

        assertFalse(viewModel.iniciarSesion())
        assertNotNull(viewModel.uiState.value.errorCorreo)
        assertNull(viewModel.uiState.value.errorClave)
        assertNull(Sesion.usuarioActual.value)
    }

    @Test
    fun claveQueNoCumpleReglas_noIniciaSesionYMarcaErrorEnClave() {
        viewModel.onCorreoChange("prueba@duocuc.cl")
        viewModel.onClaveChange("prueba")

        assertFalse(viewModel.iniciarSesion())
        assertNull(viewModel.uiState.value.errorCorreo)
        assertNotNull(viewModel.uiState.value.errorClave)
        assertNull(Sesion.usuarioActual.value)
    }

    @Test
    fun datosValidosPeroIncorrectos_muestraErrorGeneral() {
        // cumple las reglas, pero no es la clave del usuario
        viewModel.onCorreoChange("prueba@duocuc.cl")
        viewModel.onClaveChange("OtraClave99")

        assertFalse(viewModel.iniciarSesion())
        assertNull(viewModel.uiState.value.errorCorreo)
        assertNull(viewModel.uiState.value.errorClave)
        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.errorLogin)
        assertNull(Sesion.usuarioActual.value)
    }

    @Test
    fun alEscribirDeNuevo_seBorranLosErrores() {
        viewModel.onCorreoChange("malo")
        viewModel.onClaveChange("x")
        viewModel.iniciarSesion()

        viewModel.onCorreoChange("prueba@duocuc.cl")
        viewModel.onClaveChange("Prueba2026")

        assertNull(viewModel.uiState.value.errorCorreo)
        assertNull(viewModel.uiState.value.errorClave)
        assertNull(viewModel.uiState.value.errorLogin)
    }

    @Test
    fun usuariosInternos_tienenCorreoValidoYHashBienFormado() {
        AuthRepositorioLocal.usuarios.forEach { u ->
            assertNull("correo inválido: ${u.correo}",
                com.example.smartvolt.model.ValidadorFormulario.validarCorreo(u.correo))
            assertTrue("sal mal formada para ${u.correo}", u.sal.matches(Regex("^[0-9a-f]{32}$")))
            assertTrue("hash mal formado para ${u.correo}", u.claveHash.matches(Regex("^[0-9a-f]{64}$")))
        }
    }

    @Test
    fun usuarioInterno_conClaveEquivocada_noEntra() {
        val u = AuthRepositorioLocal.usuarios.first()
        assertNull(AuthRepositorioLocal.autenticar(u.correo, "ClaveFalsa123"))
    }
}
