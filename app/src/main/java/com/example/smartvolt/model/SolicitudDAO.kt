package com.example.smartvolt.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SolicitudDAO {
    @Insert
    suspend fun agregarSolicitud(solicitud: SolicitudHoraExtra)

    // solicitudes de un operario ordenadas
    @Query("SELECT * FROM solicitudes_horas_extra WHERE operarioId = :operarioId ORDER BY fecha DESC, id DESC")
    fun listarSolicitudesDe(operarioId: String): Flow<List<SolicitudHoraExtra>>

    // supervisor, pendientes de otros trabajadores
    @Query("SELECT * FROM solicitudes_horas_extra WHERE estado = 'PENDIENTE' AND operarioId != :supervisorId ORDER BY fecha ASC, id ASC")
    fun listarPendientesParaRevisar(supervisorId: String): Flow<List<SolicitudHoraExtra>>

    // supervisor, ya aprobadas
    @Query("SELECT * FROM solicitudes_horas_extra WHERE estado != 'PENDIENTE' AND operarioId != :supervisorId ORDER BY fecha DESC, id DESC")
    fun listarRevisadas(supervisorId: String): Flow<List<SolicitudHoraExtra>>

    // revisa de solicitudes aprobadas
    @Query("SELECT COUNT(*) FROM solicitudes_horas_extra WHERE operarioId = :operarioId AND fecha = :fecha AND estado != 'RECHAZADA'")
    suspend fun contarSolicitudesActivas(operarioId: String, fecha: String): Int

    @Query("UPDATE solicitudes_horas_extra SET estado = :estado, comentarioSupervisor = :comentario, revisadaPor = :revisadaPor WHERE id = :id")
    suspend fun actualizarEstado(id: Int, estado: String, comentario: String?, revisadaPor: String)
}
