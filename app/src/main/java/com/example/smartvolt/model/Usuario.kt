package com.example.smartvolt.model

// rol del usuario
enum class Rol(val etiqueta: String) {
    OPERARIO("Operario"),
    SUPERVISOR("Supervisor")
}

// operario
data class Usuario(
    val correo: String,
    val claveHash: String,
    val sal: String,
    val nombre: String,
    val operarioId: String,
    val faena: String,
    val rol: Rol = Rol.OPERARIO
) {
    val puedeGestionarEquipos: Boolean
        get() = rol == Rol.SUPERVISOR && operarioId == "SU-1001"

    // iniciales del nombre
    val iniciales: String
        get() = nombre.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }
}
