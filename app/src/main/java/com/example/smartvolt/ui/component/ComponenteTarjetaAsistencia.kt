package com.example.smartvolt.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.CalculoHora
import com.example.smartvolt.model.FuenteHora
import com.example.smartvolt.ui.theme.SmartVoltTema
import com.example.smartvolt.ui.theme.SmartVoltTheme
import java.util.Locale

@Composable
fun ComponenteTarjetaAsistencia(asistencia: Asistencia) {
    val estado = SmartVoltTema.estado
    val esEntrada = asistencia.tipoMarca == "ENTRADA"
    val color = if (esEntrada) estado.positivo else estado.negativo
    val fondoIcono = if (esEntrada) estado.positivoContenedor else estado.negativoContenedor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(fondoIcono),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (esEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout,
                    contentDescription = if (esEntrada) "Entrada" else "Salida",
                    tint = color
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = asistencia.fechaHora.substring(11, 16),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (esEntrada) "Entrada" else "Salida",
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%.4f, %.4f", asistencia.latitud, asistencia.longitud),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                asistencia.fotoEntrada?.let { FotoEntradaHistorial(it) }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (asistencia.sincronizado) {
                    ChipEstado(
                        texto = "Servidor",
                        fondo = MaterialTheme.colorScheme.primaryContainer,
                        contenido = MaterialTheme.colorScheme.onPrimaryContainer,
                        icono = Icons.Filled.CloudDone
                    )
                } else {
                    ChipEstado(
                        texto = "Pendiente",
                        fondo = estado.pendienteContenedor,
                        contenido = estado.enPendienteContenedor,
                        icono = Icons.Filled.CloudUpload
                    )
                }
                // hora de la marca: alterada o sin verificar (ver calculohora)
                if (CalculoHora.relojAlterado(asistencia.desfaseRelojSeg)) {
                    ChipEstado(
                        texto = "Reloj alterado",
                        fondo = estado.negativoContenedor,
                        contenido = estado.enNegativoContenedor,
                        icono = Icons.Filled.Warning
                    )
                } else if (asistencia.fuenteHora == FuenteHora.TELEFONO.name) {
                    ChipEstado(
                        texto = "Hora sin verificar",
                        fondo = MaterialTheme.colorScheme.surfaceVariant,
                        contenido = MaterialTheme.colorScheme.onSurfaceVariant,
                        icono = Icons.Filled.Schedule
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TarjetaAsistenciaPreview() {
    SmartVoltTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            ComponenteTarjetaAsistencia(
                Asistencia(1, "OP-8492", "Smart-Volt Norte", "ENTRADA", "2026-11-30 08:02:11", -23.6509, -70.3975, true)
            )
            ComponenteTarjetaAsistencia(
                Asistencia(2, "OP-8492", "Smart-Volt Norte", "SALIDA", "2026-11-30 18:05:40", -23.6509, -70.3975, false, desfaseRelojSeg = -3600)
            )
        }
    }
}
