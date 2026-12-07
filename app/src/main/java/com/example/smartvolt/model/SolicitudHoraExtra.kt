package com.example.smartvolt.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// estados posibles de horas extras
enum class EstadoSolicitud(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada");

    companion object {
        fun desde(nombre: String): EstadoSolicitud =
            entries.firstOrNull { it.name == nombre } ?: PENDIENTE
    }
}

@Entity(tableName = "solicitudes_horas_extra")
data class SolicitudHoraExtra(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val operarioId: String,
    val nombreOperario: String,
    val faena: String,
    val fecha: String,                 // dia de las horas extras, "yyyy-mm-dd"
    val horas: Double,                 // 0,5 a 4 horas, en intervalos de media hora
    val motivo: String,
    val estado: String = EstadoSolicitud.PENDIENTE.name,
    val comentarioSupervisor: String? = null,
    val revisadaPor: String? = null,   // nombre del supervisor
    val creadaEn: String               // "yyyy-mm-dd hh:mm:ss"
) {
    val estadoSolicitud: EstadoSolicitud
        get() = EstadoSolicitud.desde(estado)
}
