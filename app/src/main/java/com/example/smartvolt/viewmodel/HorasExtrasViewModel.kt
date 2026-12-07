package com.example.smartvolt.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.SolicitudDAO
import com.example.smartvolt.model.AppDatabase
import com.example.smartvolt.model.EstadoSolicitud
import com.example.smartvolt.model.Rol
import com.example.smartvolt.model.SolicitudFormModel
import com.example.smartvolt.model.SolicitudHoraExtra
import com.example.smartvolt.model.ValidadorSolicitud
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HorasExtrasViewModel internal constructor(
    private val dao: SolicitudDAO,
    private val hoy: () -> String,
    private val ahoraTexto: () -> String
) : ViewModel() {
    constructor(application: Application) : this(
        AppDatabase.getDatabase(application).solicitudDAO(),
        RelojConfiable::hoy,
        RelojConfiable::ahoraTexto
    )

    val esSupervisor: StateFlow<Boolean> = MutableStateFlow(
        Sesion.usuarioActual.value?.rol == Rol.SUPERVISOR
    )

    private fun <T> listaDelUsuario(consulta: (String) -> kotlinx.coroutines.flow.Flow<List<T>>) =
        Sesion.usuarioActual.filterNotNull()
            .flatMapLatest { consulta(it.operarioId) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // solicitudes propias
    val misSolicitudes: StateFlow<List<SolicitudHoraExtra>> = listaDelUsuario(dao::listarSolicitudesDe)

    // supervisores
    val porRevisar: StateFlow<List<SolicitudHoraExtra>> = listaDelUsuario(dao::listarPendientesParaRevisar)
    val revisadas: StateFlow<List<SolicitudHoraExtra>> = listaDelUsuario(dao::listarRevisadas)

    private val _uiState = MutableStateFlow(SolicitudFormModel())
    val uiState: StateFlow<SolicitudFormModel> = _uiState.asStateFlow()

    // formulario
    fun abrirFormulario() {
        _uiState.update { SolicitudFormModel(mostrandoFormulario = true, mensaje = it.mensaje) }
    }

    fun cerrarFormulario() {
        _uiState.update { it.copy(mostrandoFormulario = false) }
    }

    fun onFechaChange(fecha: String) {
        _uiState.update { it.copy(fecha = fecha, errorFecha = null) }
    }

    fun onHorasChange(horas: String) {
        _uiState.update { it.copy(horas = horas, errorHoras = null) }
    }

    fun onMotivoChange(motivo: String) {
        _uiState.update { it.copy(motivo = motivo, errorMotivo = null) }
    }

    // validaciones
    fun enviarSolicitud(): Boolean {
        val f = _uiState.value
        val usuario = Sesion.usuarioActual.value ?: return false
        if (f.enviando) return false

        val errorFecha = ValidadorSolicitud.validarFecha(f.fecha, hoy())
        val errorHoras = ValidadorSolicitud.validarHoras(f.horas)
        val errorMotivo = ValidadorSolicitud.validarMotivo(f.motivo)
        if (errorFecha != null || errorHoras != null || errorMotivo != null) {
            _uiState.update {
                it.copy(errorFecha = errorFecha, errorHoras = errorHoras, errorMotivo = errorMotivo)
            }
            return false
        }

        _uiState.update { it.copy(enviando = true) }
        viewModelScope.launch {
            try {
                val fecha = f.fecha!!
                if (dao.contarSolicitudesActivas(usuario.operarioId, fecha) > 0) {
                    _uiState.update { it.copy(errorFecha = "Ya tienes una solicitud para ese día") }
                    return@launch
                }
                dao.agregarSolicitud(
                    SolicitudHoraExtra(
                        operarioId = usuario.operarioId,
                        nombreOperario = usuario.nombre,
                        faena = usuario.faena,
                        fecha = fecha,
                        horas = ValidadorSolicitud.leerHoras(f.horas)!!,
                        motivo = f.motivo.trim(),
                        creadaEn = ahoraTexto()
                    )
                )
                _uiState.update {
                    SolicitudFormModel(mensaje = "Solicitud enviada. Queda pendiente de aprobación.")
                }
            } finally {
                _uiState.update { it.copy(enviando = false) }
            }
        }
        return true
    }

    // supervisor
    fun aprobar(solicitud: SolicitudHoraExtra) {
        val supervisor = Sesion.usuarioActual.value ?: return
        if (supervisor.rol != Rol.SUPERVISOR) return
        viewModelScope.launch {
            dao.actualizarEstado(solicitud.id, EstadoSolicitud.APROBADA.name, null, supervisor.nombre)
            _uiState.update { it.copy(mensaje = "Solicitud de ${solicitud.nombreOperario} aprobada") }
        }
    }

    // devuelve el error del comentario, o null si rechazado
    fun rechazar(solicitud: SolicitudHoraExtra, comentario: String): String? {
        val supervisor = Sesion.usuarioActual.value ?: return null
        if (supervisor.rol != Rol.SUPERVISOR) return null
        ValidadorSolicitud.validarComentarioRechazo(comentario)?.let { return it }
        viewModelScope.launch {
            dao.actualizarEstado(solicitud.id, EstadoSolicitud.RECHAZADA.name, comentario.trim(), supervisor.nombre)
            _uiState.update { it.copy(mensaje = "Solicitud de ${solicitud.nombreOperario} rechazada") }
        }
        return null
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
