package com.example.smartvolt.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "asistencias")
data class Asistencia(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val operarioId: String,
    val faena: String,
    val tipoMarca: String,
    val fechaHora: String,
    val latitud: Double,
    val longitud: Double,
    val sincronizado: Boolean = false,

    @ColumnInfo(defaultValue = "")
    val fechaHoraUtc: String = "",
    // de donde salio la hora: servidor, fue corregida o telefono
    @ColumnInfo(defaultValue = "TELEFONO")
    val fuenteHora: String = "TELEFONO",
    @ColumnInfo(defaultValue = "0")
    val desfaseRelojSeg: Long = 0,
    // reloj interno del telefono al marcar
    @ColumnInfo(defaultValue = "0")
    val tiempoArranqueMs: Long = 0,
    @ColumnInfo(defaultValue = "-1")
    val arranque: Int = -1,
    val fotoEntrada: String? = null
)