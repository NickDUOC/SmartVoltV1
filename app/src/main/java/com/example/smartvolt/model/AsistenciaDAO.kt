package com.example.smartvolt.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDAO {
    @Insert
    suspend fun agregarAsistencia(asistencia: Asistencia)

    @Query("SELECT * FROM asistencias ORDER BY id DESC")
    fun listarAsistencias(): Flow<List<Asistencia>>

    // historial de un solo operario
    @Query("SELECT * FROM asistencias WHERE operarioId = :operarioId ORDER BY id DESC")
    fun listarAsistenciasDe(operarioId: String): Flow<List<Asistencia>>

    // todas las marcas (para el supervisor)
    @Query("SELECT * FROM asistencias WHERE faena = :faena ORDER BY fechaHora DESC, id DESC")
    fun listarAsistenciasDeFaena(faena: String): Flow<List<Asistencia>>

    // estado actual
    @Query("SELECT * FROM asistencias WHERE operarioId = :operarioId ORDER BY id DESC LIMIT 1")
    fun obtenerUltimaAsistencia(operarioId: String): Flow<Asistencia?>

    @Query("SELECT * FROM asistencias WHERE sincronizado = 0 AND operarioId = :operarioId ORDER BY fechaHora, id")
    suspend fun listarPendientes(operarioId: String): List<Asistencia>

    // hora corregida de una marca hecha sin conexion
    @Update
    suspend fun actualizarAsistencia(asistencia: Asistencia)

    // confirmación marca
    @Query("UPDATE asistencias SET sincronizado = 1 WHERE id = :id")
    suspend fun marcarSincronizada(id: Int)
}