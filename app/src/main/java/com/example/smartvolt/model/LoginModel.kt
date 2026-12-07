package com.example.smartvolt.model

data class LoginModel(
    val correo: String = "",
    val clave: String = "",
    val errorCorreo: String? = null,
    val errorClave: String? = null,
    val errorLogin: String? = null
)
