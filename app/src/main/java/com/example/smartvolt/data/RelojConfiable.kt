package com.example.smartvolt.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.example.smartvolt.model.Ancla
import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.CalculoHora
import com.example.smartvolt.model.SelloHora
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// hora del servidor
object RelojConfiable {

    private val _ancla = MutableStateFlow<Ancla?>(null)
    val ancla: StateFlow<Ancla?> = _ancla.asStateFlow()

    // contador para revisar si se reinicio el telefono entre horarios
    private var arranque = -1

    fun iniciar(context: Context) {
        arranque = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
        }.getOrDefault(-1)
    }

    fun registrarHoraServidor(utcMs: Long) {
        _ancla.value = Ancla(utcMs, SystemClock.elapsedRealtime(), arranque)
    }

    // hora actual en milisegundos (confiable si ya hubo conexion)
    fun ahoraMs(): Long =
        _ancla.value?.let { CalculoHora.utcEn(it, SystemClock.elapsedRealtime()) }
            ?: System.currentTimeMillis()

    // fecha de hoy en chile
    fun hoy(): String = CalculoHora.formatoLocal(ahoraMs()).take(10)

    // fecha + hora + segundos de ahora en chile
    fun ahoraTexto(): String = CalculoHora.formatoLocal(ahoraMs())

    // hora para una marca nueva
    fun sellar(): Triple<SelloHora, Long, Int> {
        val elapsed = SystemClock.elapsedRealtime()
        return Triple(CalculoHora.sellar(System.currentTimeMillis(), elapsed, _ancla.value), elapsed, arranque)
    }

    fun corregir(marca: Asistencia): Asistencia? = _ancla.value?.let { CalculoHora.corregir(marca, it) }
}
