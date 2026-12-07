package com.example.smartvolt.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartvolt.data.AuthRepositorio
import com.example.smartvolt.data.AuthRepositorioLocal
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.CalculoHora
import com.example.smartvolt.model.AsistenciaDAO
import com.example.smartvolt.model.AppDatabase
import com.example.smartvolt.model.PresenciaEquipo
import com.example.smartvolt.model.PresenciaOperario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

// presencia del equipo a partir de las marcas locales
@OptIn(ExperimentalCoroutinesApi::class)
class EquipoViewModel internal constructor(
    dao: AsistenciaDAO,
    repositorio: AuthRepositorio,
    ahoraMs: () -> Long
) : ViewModel() {
    constructor(application: Application) : this(
        AppDatabase.getDatabase(application).asistenciaDAO(),
        AuthRepositorioLocal,
        RelojConfiable::ahoraMs
    )

    // tic falso pa q las horas internas guardadas avancen
    private val reloj = flow {
        while (true) {
            emit(ahoraMs())
            delay(30_000)
        }
    }

    val equipo: StateFlow<List<PresenciaOperario>> = Sesion.usuarioActual.filterNotNull()
        .flatMapLatest { supervisor ->
            val operarios = repositorio.operariosDeFaena(supervisor.faena)
            combine(dao.listarAsistenciasDeFaena(supervisor.faena), reloj) { marcas, ahora ->
                PresenciaEquipo.calcular(
                    operarios,
                    marcas,
                    hoy = CalculoHora.formatoLocal(ahora).take(10),
                    ahora = CalculoHora.formatoLocal(ahora)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
