package com.example.smartvolt.model

data class FormularioModel(
    val operarioId: String = "",
    val faena: String = "",
    val estadoActual: String = "FUERA DE FAENA",
    val proximoTipoMarcaPermitido: String = "ENTRADA",
    val isVerificandoGps: Boolean = false,
    val isSincronizandoServidor: Boolean = false,
    val mensajeSincronizacion: String? = null,
    val errorSincronizacion: Boolean = false,
    val fechaHoraUltimaMarca: String? = null,
    val mensajeMarca: String? = null
)

