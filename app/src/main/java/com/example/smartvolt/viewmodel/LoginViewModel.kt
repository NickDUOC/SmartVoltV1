package com.example.smartvolt.viewmodel

import androidx.lifecycle.ViewModel
import com.example.smartvolt.data.AuthRepositorio
import com.example.smartvolt.data.AuthRepositorioLocal
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.LoginModel
import com.example.smartvolt.model.ValidadorFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LoginViewModel(
    private val repositorio: AuthRepositorio = AuthRepositorioLocal
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginModel())
    val uiState: StateFlow<LoginModel> = _uiState.asStateFlow()

    // al escribir se borra el error
    fun onCorreoChange(nuevoCorreo: String) {
        _uiState.update { it.copy(correo = nuevoCorreo, errorCorreo = null, errorLogin = null) }
    }

    fun onClaveChange(nuevaClave: String) {
        _uiState.update { it.copy(clave = nuevaClave, errorClave = null, errorLogin = null) }
    }

    // validacionn
    fun iniciarSesion(): Boolean {
        val f = _uiState.value

        val errorCorreo = ValidadorFormulario.validarCorreo(f.correo)
        val errorClave = ValidadorFormulario.validarClave(f.clave)
        if (errorCorreo != null || errorClave != null) {
            _uiState.update { it.copy(errorCorreo = errorCorreo, errorClave = errorClave) }
            return false
        }

        val usuario = repositorio.autenticar(f.correo, f.clave)
        if (usuario == null) {
            _uiState.update { it.copy(errorLogin = "Correo o contraseña incorrectos") }
            return false
        }

        Sesion.iniciar(usuario)
        // limpia el campo
        _uiState.value = LoginModel()
        return true
    }
}
