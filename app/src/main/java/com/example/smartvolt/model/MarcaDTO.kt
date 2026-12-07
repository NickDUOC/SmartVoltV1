package com.example.smartvolt.model

data class MarcaDTO(
    val id: Int? = null,
    val idLocal: Int,
    val operarioId: String,
    val faena: String,
    val tipoMarca: String,
    val fechaHora: String,
    val latitud: Double,
    val longitud: Double,
    val fechaHoraUtc: String,
    val fuenteHora: String,
    val desfaseRelojSeg: Long,
    val claveEnvio: String? = null
)

fun Asistencia.aDTO() = MarcaDTO(
    idLocal = id,
    operarioId = operarioId,
    faena = faena,
    tipoMarca = tipoMarca,
    fechaHora = fechaHora,
    latitud = latitud,
    longitud = longitud,
    fechaHoraUtc = fechaHoraUtc,
    fuenteHora = fuenteHora,
    desfaseRelojSeg = desfaseRelojSeg
)
