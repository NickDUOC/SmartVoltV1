package com.example.smartvolt.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// marcas de un dia, con las horas trabajadas
data class DiaAsistencia(
    val fecha: String,                 // "yyyy-mm-dd"
    val marcas: List<Asistencia>,      // de la mas nueva a la mas antigua
    val minutosTrabajados: Long,       // suma de los turnos completos (entrada -> salida)
    val turnoAbierto: Boolean          // hay una entrada sin salida
)

// calculos del historial
object ResumenHoras {

    private val LOCALE_CL: Locale = Locale.forLanguageTag("es-CL")
    private const val FORMATO_FECHA_HORA = "yyyy-MM-dd HH:mm:ss"
    private const val FORMATO_FECHA = "yyyy-MM-dd"

    private fun formato(patron: String) = SimpleDateFormat(patron, LOCALE_CL).apply { isLenient = false }

    fun minutosEntre(desde: String, hasta: String): Long {
        val f = formato(FORMATO_FECHA_HORA)
        val a = runCatching { f.parse(desde) }.getOrNull() ?: return 0
        val b = runCatching { f.parse(hasta) }.getOrNull() ?: return 0
        return ((b.time - a.time) / 60_000).coerceAtLeast(0)
    }

    fun formatearDuracion(minutos: Long): String {
        val h = minutos / 60
        val m = minutos % 60
        return when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
    }

    // agrupar marcas x día
    fun agruparPorDia(asistencias: List<Asistencia>): List<DiaAsistencia> {
        val ordenadas = asistencias.sortedWith(compareBy({ it.fechaHora }, { it.id }))
        val minutosPorDia = mutableMapOf<String, Long>()
        val diasConTurnoAbierto = mutableSetOf<String>()

        var entradaPendiente: Asistencia? = null
        for (marca in ordenadas) {
            if (marca.tipoMarca == "ENTRADA") {
                entradaPendiente = marca
            } else if (marca.tipoMarca == "SALIDA" && entradaPendiente != null) {
                val dia = entradaPendiente.fechaHora.take(10)
                minutosPorDia[dia] = (minutosPorDia[dia] ?: 0) +
                    minutosEntre(entradaPendiente.fechaHora, marca.fechaHora)
                entradaPendiente = null
            }
        }
        entradaPendiente?.let { diasConTurnoAbierto.add(it.fechaHora.take(10)) }

        return ordenadas
            .groupBy { it.fechaHora.take(10) }
            .toSortedMap(reverseOrder())
            .map { (dia, marcas) ->
                DiaAsistencia(
                    fecha = dia,
                    marcas = marcas.reversed(),
                    minutosTrabajados = minutosPorDia[dia] ?: 0,
                    turnoAbierto = dia in diasConTurnoAbierto
                )
            }
    }

    fun minutosUltimos7Dias(dias: List<DiaAsistencia>, hoy: String): Long {
        val desde = sumarDias(hoy, -6) ?: return 0
        return dias.filter { it.fecha in desde..hoy }.sumOf { it.minutosTrabajados }
    }

    fun etiquetaDia(fecha: String, hoy: String): String = when (fecha) {
        hoy -> "Hoy"
        sumarDias(hoy, -1) -> "Ayer"
        else -> {
            val d = runCatching { formato(FORMATO_FECHA).parse(fecha) }.getOrNull()
            if (d == null) fecha
            else SimpleDateFormat("EEE d MMM", LOCALE_CL).format(d).replace(".", "")
        }
    }

    fun sumarDias(fecha: String, dias: Int): String? {
        val f = formato(FORMATO_FECHA)
        val d = runCatching { f.parse(fecha) }.getOrNull() ?: return null
        val cal = Calendar.getInstance().apply {
            time = d
            add(Calendar.DAY_OF_MONTH, dias)
        }
        return f.format(cal.time)
    }
}
