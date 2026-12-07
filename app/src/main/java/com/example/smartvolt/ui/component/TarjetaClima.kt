package com.example.smartvolt.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartvolt.service.ClienteClima
import kotlinx.coroutines.CancellationException
import kotlin.math.round
import kotlin.math.roundToInt

@Composable
fun TarjetaClima(latitud: Double, longitud: Double) {
    // para el clima se usa una ubi aprox
    val latitudZona = round(latitud * 20) / 20
    val longitudZona = round(longitud * 20) / 20
    var intento by remember { mutableIntStateOf(0) }
    var datos by remember(latitudZona, longitudZona) { mutableStateOf<String?>(null) }
    var consultando by remember(latitudZona, longitudZona) { mutableStateOf(true) }

    LaunchedEffect(latitudZona, longitudZona, intento) {
        consultando = true
        try {
            val clima = ClienteClima.api.actual(latitudZona, longitudZona).current
            val temperatura = clima?.temperatura
            val viento = clima?.viento
            datos = if (temperatura != null && viento != null) {
                "${temperatura.roundToInt()} °C · Viento ${viento.roundToInt()} km/h"
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            datos = null
        } finally {
            consultando = false
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Clima de la zona", style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    consultando -> "Consultando…"
                    else -> datos ?: "Clima no disponible"
                }
            )
            Text("Open-Meteo", style = MaterialTheme.typography.labelSmall)
            if (!consultando && datos == null) {
                TextButton(onClick = { intento++ }) { Text("Reintentar") }
            }
        }
    }
}
