package com.example.smartvolt.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

// de donde salio la hora de una marca
enum class FuenteHora(val etiqueta: String) {
    SERVIDOR("Hora verificada con el servidor"),
    CORREGIDA("Hora corregida con el servidor"), // marcada sin conexion, corregida al reconectar
    TELEFONO("Hora del teléfono (sin verificar)")
}

data class Ancla(val utcMs: Long, val elapsedMs: Long, val arranque: Int)

// hora asignada a una marca
data class SelloHora(val utcMs: Long, val fuente: FuenteHora, val desfaseSeg: Long)

// funciones puras para probarlas con los testssss
object CalculoHora {

    const val ZONA = "America/Santiago"

    // diferencia tolerada entre el reloj del telefono y la hora real (el desfase)
    const val DESFASE_MAXIMO_SEG = 120L

    private val LOCALE_CL: Locale = Locale.forLanguageTag("es-CL")

    fun formato(patron: String, zona: String = ZONA) =
        SimpleDateFormat(patron, LOCALE_CL).apply { timeZone = TimeZone.getTimeZone(zona) }

    fun utcEn(ancla: Ancla, elapsedMs: Long): Long = ancla.utcMs + (elapsedMs - ancla.elapsedMs)

    fun sellar(telefonoMs: Long, elapsedMs: Long, ancla: Ancla?): SelloHora {
        if (ancla == null) return SelloHora(telefonoMs, FuenteHora.TELEFONO, 0)
        val utc = utcEn(ancla, elapsedMs)
        return SelloHora(utc, FuenteHora.SERVIDOR, (telefonoMs - utc) / 1000)
    }

    fun relojAlterado(desfaseSeg: Long) = abs(desfaseSeg) > DESFASE_MAXIMO_SEG

    // fecha en utc
    fun formatoUtc(ms: Long): String = formato("yyyy-MM-dd'T'HH:mm:ss'Z'", "UTC").format(Date(ms))

    // formato chileno
    fun formatoLocal(ms: Long): String = formato("yyyy-MM-dd HH:mm:ss").format(Date(ms))

    fun leerUtc(texto: String): Long? =
        runCatching { formato("yyyy-MM-dd'T'HH:mm:ss'Z'", "UTC").parse(texto)?.time }.getOrNull()

    // lee la hora de http
    fun leerFechaHttp(texto: String?): Long? {
        if (texto.isNullOrBlank()) return null
        val f = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT")
        }
        return runCatching { f.parse(texto)?.time }.getOrNull()
    }

    fun corregir(marca: Asistencia, ancla: Ancla): Asistencia? {
        if (marca.fuenteHora != FuenteHora.TELEFONO.name) return null
        if (marca.arranque < 0 || marca.arranque != ancla.arranque) return null
        val utc = utcEn(ancla, marca.tiempoArranqueMs)
        val telefonoMs = leerUtc(marca.fechaHoraUtc) ?: return null
        return marca.copy(
            fechaHora = formatoLocal(utc),
            fechaHoraUtc = formatoUtc(utc),
            fuenteHora = FuenteHora.CORREGIDA.name,
            desfaseRelojSeg = (telefonoMs - utc) / 1000
        )
    }
}
