package com.example.smartvolt.model

// estado del formulario y la pantalla de horas extras
data class SolicitudFormModel(
    val mostrandoFormulario: Boolean = false,
    val fecha: String? = null,
    val horas: String = "",
    val motivo: String = "",
    val errorFecha: String? = null,
    val errorHoras: String? = null,
    val errorMotivo: String? = null,
    val enviando: Boolean = false,
    val mensaje: String? = null
)
