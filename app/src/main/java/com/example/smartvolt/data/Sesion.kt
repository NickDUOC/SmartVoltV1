package com.example.smartvolt.data

import com.example.smartvolt.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// sesion compartida entre pantallas
object Sesion {
    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    val usuarioActual: StateFlow<Usuario?> = _usuarioActual.asStateFlow()

    fun iniciar(usuario: Usuario) {
        _usuarioActual.value = usuario
    }

    fun cerrar() {
        _usuarioActual.value = null
    }
}
