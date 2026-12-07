package com.example.smartvolt.service

import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.aDTO
import kotlinx.coroutines.CancellationException

data class ResultadoEnvio(
    val enviadas: Int,
    val fallidas: Int,
    val error: String? // null si todo salio bien
)

// envio de marcas pendientesss
class SincronizadorMarcas(private val api: ApiService, private val instalacion: String? = null) {

    // actualizar hora servidor
    suspend fun actualizarHora(): Boolean = try {
        api.consultarHora().isSuccessful
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun enviar(pendientes: List<Asistencia>, marcarEnviada: suspend (Int) -> Unit): ResultadoEnvio {
        var enviadas = 0
        for (marca in pendientes) {
            try {
                api.enviarMarca(marca.aDTO().copy(claveEnvio = instalacion?.let { "$it:${marca.id}" }))
                marcarEnviada(marca.id)
                enviadas++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // deja las marcas pendientes
                return ResultadoEnvio(enviadas, pendientes.size - enviadas, e.message ?: e.javaClass.simpleName)
            }
        }
        return ResultadoEnvio(enviadas, 0, null)
    }

    companion object {
        // texto para mostrar en pantalla
        fun mensaje(r: ResultadoEnvio): String = when {
            r.error == null && r.enviadas == 0 -> "No hay marcas pendientes."
            r.error == null && r.enviadas == 1 -> "1 marca enviada al servidor."
            r.error == null -> "${r.enviadas} marcas enviadas al servidor."
            r.enviadas > 0 -> "Se enviaron ${r.enviadas}. Sin conexión: ${r.fallidas} quedan guardadas en el teléfono."
            else -> "Sin conexión con el servidor. Tus marcas quedan guardadas en el teléfono; vuelve a intentar."
        }
    }
}
