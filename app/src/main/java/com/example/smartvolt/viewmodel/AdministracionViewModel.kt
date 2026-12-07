package com.example.smartvolt.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartvolt.service.AdministracionApi
import com.example.smartvolt.service.ColorEquipo
import com.example.smartvolt.service.EquipoAsignado
import com.example.smartvolt.service.TrabajadorConEquipo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdministracionEstado(
    val trabajadores: List<TrabajadorConEquipo>? = null,
    val ocupado: Boolean = false,
    val mensaje: String? = null,
    val error: Boolean = false
)

class AdministracionViewModel(private val api: AdministracionApi) : ViewModel() {
    private val _estado = MutableStateFlow(AdministracionEstado())
    val estado = _estado.asStateFlow()

    init {
        actualizar()
    }

    fun actualizar() = ejecutar {
        val trabajadores = api.trabajadores()
        _estado.update { it.copy(trabajadores = trabajadores) }
    }

    fun guardarEquipo(id: String, color: ColorEquipo?) = ejecutar {
        if (color == null) api.quitar(id)
        else api.asignar(id, EquipoAsignado(color))
        _estado.update { estado ->
            estado.copy(
                trabajadores = estado.trabajadores?.map {
                    if (it.id == id) it.copy(color = color) else it
                },
                mensaje = if (color == null) "Asignación eliminada." else "Equipo guardado."
            )
        }
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (_estado.value.ocupado) return
        _estado.update { it.copy(ocupado = true, mensaje = null, error = false) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _estado.update {
                    it.copy(
                        error = true,
                        mensaje = "No se pudo completar la operación. Revisa la conexión con el backend."
                    )
                }
            } finally {
                _estado.update { it.copy(ocupado = false) }
            }
        }
    }
}
