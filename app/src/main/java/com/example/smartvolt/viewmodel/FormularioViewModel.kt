package com.example.smartvolt.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.data.FotosEntrada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.example.smartvolt.model.AsistenciaDAO
import com.example.smartvolt.model.SelloHora
import com.example.smartvolt.model.AppDatabase
import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.CalculoHora
import com.example.smartvolt.model.FormularioModel
import com.example.smartvolt.service.RetrofitClient
import com.example.smartvolt.service.SincronizadorMarcas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FormularioViewModel internal constructor(
    private val dao: AsistenciaDAO,
    private val sincronizador: SincronizadorMarcas,
    private val sellarHora: () -> Triple<SelloHora, Long, Int>,
    private val corregirHora: (Asistencia) -> Asistencia?,
    private val tieneFoto: suspend (String) -> Boolean,
    private val borrarFoto: (String) -> Unit
) : ViewModel() {
    constructor(application: Application) : this(
        AppDatabase.getDatabase(application).asistenciaDAO(),
        SincronizadorMarcas(RetrofitClient.api, RetrofitClient.instalacion),
        RelojConfiable::sellar,
        RelojConfiable::corregir,
        { nombre -> withContext(Dispatchers.IO) { FotosEntrada.tieneImagen(application, nombre) } },
        { nombre -> FotosEntrada.archivo(application, nombre)?.delete() }
    )

    // lista asistencias del operario con la sesion iniciada
    val listaAsistencias: StateFlow<List<Asistencia>> = Sesion.usuarioActual
        .filterNotNull()
        .flatMapLatest { usuario -> dao.listarAsistenciasDe(usuario.operarioId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(FormularioModel())
    val uiState: StateFlow<FormularioModel> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { sincronizador.actualizarHora() }

        // carga la ultima marca del usuario
        viewModelScope.launch {
            Sesion.usuarioActual.filterNotNull().collectLatest { usuario ->
                _uiState.update { it.copy(operarioId = usuario.operarioId, faena = usuario.faena) }
                vigilarUltimaMarca(usuario.operarioId)
            }
        }
    }

    private suspend fun vigilarUltimaMarca(operarioId: String) {
        dao.obtenerUltimaAsistencia(operarioId).collect { ultimaAsistencia ->
            _uiState.update { it.copy(fechaHoraUltimaMarca = ultimaAsistencia?.fechaHora) }
            if (ultimaAsistencia != null && ultimaAsistencia.tipoMarca == "ENTRADA") {
                _uiState.update {
                    it.copy(
                        estadoActual = "EN FAENA",
                        proximoTipoMarcaPermitido = "SALIDA"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        estadoActual = "FUERA DE FAENA",
                        proximoTipoMarcaPermitido = "ENTRADA"
                    )
                }
            }
        }
    }

    // registro con gps
    fun registrarMarca(tipoMarca: String, latitud: Double, longitud: Double, fotoEntrada: String? = null) {
        val estado = _uiState.value
        val usuario = Sesion.usuarioActual.value
        if (usuario?.operarioId != estado.operarioId || estado.operarioId.isBlank() ||
            estado.isVerificandoGps || tipoMarca != estado.proximoTipoMarcaPermitido
        ) {
            fotoEntrada?.let(borrarFoto)
            return
        }
        _uiState.update { it.copy(isVerificandoGps = true) }

        viewModelScope.launch {
            var guardada = false
            try {
                if (tipoMarca == "ENTRADA" && (fotoEntrada == null || !tieneFoto(fotoEntrada))) {
                    _uiState.update { it.copy(mensajeMarca = "Toma una foto para registrar la entrada.") }
                    return@launch
                }
                val (sello, relojInterno, arranque) = sellarHora()
                val fechaHoraActual = CalculoHora.formatoLocal(sello.utcMs)
                val nuevaAsistencia = Asistencia(
                    operarioId = estado.operarioId,
                    faena = estado.faena,
                    tipoMarca = tipoMarca,
                    fechaHora = fechaHoraActual,
                    latitud = latitud,
                    longitud = longitud,
                    sincronizado = false,
                    fechaHoraUtc = CalculoHora.formatoUtc(sello.utcMs),
                    fuenteHora = sello.fuente.name,
                    desfaseRelojSeg = sello.desfaseSeg,
                    tiempoArranqueMs = relojInterno,
                    arranque = arranque,
                    fotoEntrada = fotoEntrada
                )
                ensureActive()
                // conserva la foto si se cancela el guardado
                withContext(NonCancellable) {
                    dao.agregarAsistencia(nuevaAsistencia)
                    guardada = true
                }
                _uiState.update {
                    it.copy(
                        estadoActual = if (tipoMarca == "ENTRADA") "EN FAENA" else "FUERA DE FAENA",
                        proximoTipoMarcaPermitido = if (tipoMarca == "ENTRADA") "SALIDA" else "ENTRADA",
                        fechaHoraUltimaMarca = fechaHoraActual,
                        mensajeMarca = (if (tipoMarca == "ENTRADA") "Entrada" else "Salida") +
                            " registrada a las " + fechaHoraActual.substring(11, 16)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(mensajeMarca = "No se pudo guardar la marca. Intenta nuevamente.") }
            } finally {
                if (!guardada) fotoEntrada?.let(borrarFoto)
                _uiState.update { it.copy(isVerificandoGps = false) }
            }
        }
    }

    // la pantalla avisa que ya mostro el mensaje de marca
    fun mensajeMarcaMostrado() {
        _uiState.update { it.copy(mensajeMarca = null) }
    }

    // envia las marcas pendientes cuando hay conexion
    fun sincronizarConServidor() {
        val operarioId = Sesion.usuarioActual.value?.operarioId ?: return
        if (_uiState.value.isSincronizandoServidor) return
        _uiState.update {
            it.copy(isSincronizandoServidor = true, mensajeSincronizacion = null, errorSincronizacion = false)
        }
        viewModelScope.launch {
            try {
                sincronizador.actualizarHora()
                val pendientes = dao.listarPendientes(operarioId).map { marca ->
                    corregirHora(marca)?.also { dao.actualizarAsistencia(it) } ?: marca
                }
                val resultado = sincronizador.enviar(pendientes) { id -> dao.marcarSincronizada(id) }
                _uiState.update {
                    it.copy(
                        mensajeSincronizacion = SincronizadorMarcas.mensaje(resultado),
                        errorSincronizacion = resultado.error != null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        mensajeSincronizacion = "No se pudo completar la sincronización. Vuelve a intentar.",
                        errorSincronizacion = true
                    )
                }
            } finally {
                _uiState.update { it.copy(isSincronizandoServidor = false) }
            }
        }
    }
}