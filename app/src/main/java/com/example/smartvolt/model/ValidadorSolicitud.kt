package com.example.smartvolt.model

object ValidadorSolicitud {

    const val HORAS_MINIMAS = 0.5
    const val HORAS_MAXIMAS = 4.0
    const val DIAS_ANTICIPACION_MAXIMA = 30
    const val LARGO_MINIMO_MOTIVO = 10
    const val LARGO_MAXIMO_MOTIVO = 200
    const val LARGO_MINIMO_COMENTARIO_RECHAZO = 5

    fun validarFecha(fecha: String?, hoy: String): String? {
        if (fecha.isNullOrBlank()) return "Elige el día de las horas extras"
        if (fecha < hoy) return "No puedes pedir horas extras para un día pasado"
        val limite = ResumenHoras.sumarDias(hoy, DIAS_ANTICIPACION_MAXIMA)
        if (limite != null && fecha > limite) {
            return "Solo puedes pedir con hasta $DIAS_ANTICIPACION_MAXIMA días de anticipación"
        }
        return null
    }

    // "1,5" o "1.5" -> 1.5; null si no es un numero
    fun leerHoras(texto: String): Double? = texto.trim().replace(',', '.').toDoubleOrNull()

    fun validarHoras(texto: String): String? {
        if (texto.isBlank()) return "Ingresa la cantidad de horas"
        val horas = leerHoras(texto) ?: return "Ingresa un número (ej: 2 o 1,5)"
        if (horas < HORAS_MINIMAS || horas > HORAS_MAXIMAS) return "Debe ser entre 0,5 y 4 horas"
        if ((horas * 2) % 1.0 != 0.0) return "Usa intervalos de media hora (ej: 1,5)"
        return null
    }

    fun validarMotivo(motivo: String): String? {
        val limpio = motivo.trim()
        if (limpio.length < LARGO_MINIMO_MOTIVO) {
            return "Describe el motivo (mínimo $LARGO_MINIMO_MOTIVO caracteres)"
        }
        if (limpio.length > LARGO_MAXIMO_MOTIVO) return "Máximo $LARGO_MAXIMO_MOTIVO caracteres"
        return null
    }

    fun validarComentarioRechazo(comentario: String): String? =
        if (comentario.trim().length < LARGO_MINIMO_COMENTARIO_RECHAZO) {
            "Indica el motivo del rechazo (mínimo $LARGO_MINIMO_COMENTARIO_RECHAZO caracteres)"
        } else null

    // 1.5 -> "1,5 h", 2.0 -> "2 h"
    fun formatearHoras(horas: Double): String =
        (if (horas % 1.0 == 0.0) horas.toInt().toString() else horas.toString().replace('.', ',')) + " h"
}
