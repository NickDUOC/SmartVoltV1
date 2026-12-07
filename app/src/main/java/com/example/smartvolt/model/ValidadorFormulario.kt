package com.example.smartvolt.model

//formulariosssss
object ValidadorFormulario {
    val DOMINIOS_PERMITIDOS = listOf(
        "gmail.com",
        "duocuc.cl",
        "yahoo.cl",
        "yahoo.com",
        "hotmail.com",
        "outlook.com"
    )
    const val LARGO_MINIMO_CLAVE = 8
    private val REGEX_CORREO = Regex("^[A-Za-z0-9._%+-]+@([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}$")
    private val REGEX_MAYUSCULA = Regex("[A-ZÁÉÍÓÚÑ]")
    private val REGEX_NUMERO = Regex("\\d")

    fun validarCorreo(correo: String): String? {
        val limpio = correo.trim()
        if (limpio.isEmpty()) return "Ingresa tu correo"
        if (!REGEX_CORREO.matches(limpio)) return "El correo no tiene un formato válido (usuario@dominio.cl)"

        val dominio = limpio.substringAfter("@").lowercase()
        if (dominio !in DOMINIOS_PERMITIDOS) {
            return "Dominio no permitido. Usa: " + DOMINIOS_PERMITIDOS.joinToString(", ") { "@$it" }
        }
        return null
    }

    fun validarClave(clave: String): String? {
        if (clave.isEmpty()) return "Ingresa tu contraseña"

        val faltantes = mutableListOf<String>()
        if (clave.length < LARGO_MINIMO_CLAVE) faltantes.add("al menos $LARGO_MINIMO_CLAVE caracteres")
        if (!REGEX_MAYUSCULA.containsMatchIn(clave)) faltantes.add("una mayúscula")
        if (!REGEX_NUMERO.containsMatchIn(clave)) faltantes.add("un número")

        return if (faltantes.isEmpty()) null
        else "La contraseña debe tener " + faltantes.joinToString(", ")
    }
}
