package com.example.smartvolt.model

enum class EstadoPresencia(val etiqueta: String) {
    EN_FAENA("En faena"),
    SALIO("Salió"),
    SIN_MARCAR("Sin marcar")
}

data class PresenciaOperario(
    val usuario: Usuario,
    val estado: EstadoPresencia,
    val ultimaMarca: Asistencia?,
    // la mas reciente, de cualquier dia
    val minutosHoy: Long,
    // turnos de hoy, incluido el actual
    val marcasPendientes: Int,
    // aun no enviadas al server
    val olvidoSalida: Boolean,
    // sigue con una entrada de otro dia
    val relojAlterado: Boolean = false
    // hoy marco con el reloj del telefono cambiado, sospechoso
)

data class ResumenEquipo(val enFaena: Int, val salieron: Int, val sinMarcar: Int, val pendientes: Int)

// funciones puras para testsss
object PresenciaEquipo {

    fun calcular(operarios: List<Usuario>, marcas: List<Asistencia>, hoy: String, ahora: String): List<PresenciaOperario> {
        val porOperario = marcas.groupBy { it.operarioId }
        return operarios.map { operario ->
            val suyas = (porOperario[operario.operarioId] ?: emptyList())
                .sortedWith(compareBy({ it.fechaHora }, { it.id }))
            val ultima = suyas.lastOrNull()
            val marcoHoy = suyas.any { it.fechaHora.startsWith(hoy) }
            val estado = when {
                ultima?.tipoMarca == "ENTRADA" -> EstadoPresencia.EN_FAENA
                marcoHoy -> EstadoPresencia.SALIO
                else -> EstadoPresencia.SIN_MARCAR
            }
            PresenciaOperario(
                usuario = operario,
                estado = estado,
                ultimaMarca = ultima,
                minutosHoy = minutosHoy(suyas, hoy, ahora),
                marcasPendientes = suyas.count { !it.sincronizado },
                olvidoSalida = estado == EstadoPresencia.EN_FAENA && ultima?.fechaHora?.startsWith(hoy) == false,
                relojAlterado = suyas.any { it.fechaHora.startsWith(hoy) && CalculoHora.relojAlterado(it.desfaseRelojSeg) }
            )
        }.sortedWith(compareBy({ it.estado.ordinal }, { it.usuario.nombre }))
    }

    fun resumen(presencias: List<PresenciaOperario>) = ResumenEquipo(
        enFaena = presencias.count { it.estado == EstadoPresencia.EN_FAENA },
        salieron = presencias.count { it.estado == EstadoPresencia.SALIO },
        sinMarcar = presencias.count { it.estado == EstadoPresencia.SIN_MARCAR },
        pendientes = presencias.sumOf { it.marcasPendientes }
    )

    private fun minutosHoy(ordenadas: List<Asistencia>, hoy: String, ahora: String): Long {
        val cerrados = ResumenHoras.agruparPorDia(ordenadas)
            .firstOrNull { it.fecha == hoy }?.minutosTrabajados ?: 0L
        val ultima = ordenadas.lastOrNull()
        val abierto = if (ultima?.tipoMarca == "ENTRADA" && ultima.fechaHora.startsWith(hoy))
            ResumenHoras.minutosEntre(ultima.fechaHora, ahora) else 0L
        return cerrados + abierto
    }
}
