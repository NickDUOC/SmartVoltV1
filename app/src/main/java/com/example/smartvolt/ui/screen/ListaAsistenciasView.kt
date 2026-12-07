package com.example.smartvolt.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.model.ResumenHoras
import com.example.smartvolt.ui.component.ChipEstado
import com.example.smartvolt.ui.component.ComponenteTarjetaAsistencia
import com.example.smartvolt.ui.theme.SmartVoltTema
import com.example.smartvolt.viewmodel.FormularioViewModel

@Composable
fun ListaAsistenciasView(viewModel: FormularioViewModel = viewModel { FormularioViewModel(checkNotNull(this[APPLICATION_KEY])) }) {
    val asistencias by viewModel.listaAsistencias.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val hoy = remember { RelojConfiable.hoy() }
    val dias = remember(asistencias) { ResumenHoras.agruparPorDia(asistencias) }
    val minutosSemana = remember(dias) { ResumenHoras.minutosUltimos7Dias(dias, hoy) }
    val pendientes = asistencias.count { !it.sincronizado }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // resumen
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TarjetaResumen(
                    icono = Icons.Filled.Timer,
                    valor = ResumenHoras.formatearDuracion(minutosSemana),
                    etiqueta = "Últimos 7 días",
                    fondo = MaterialTheme.colorScheme.primaryContainer,
                    texto = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                TarjetaResumen(
                    icono = Icons.Filled.CloudSync,
                    valor = "$pendientes",
                    etiqueta = if (pendientes == 1) "Marca por enviar" else "Marcas por enviar",
                    fondo = if (pendientes > 0) SmartVoltTema.estado.pendienteContenedor
                    else SmartVoltTema.estado.positivoContenedor,
                    texto = if (pendientes > 0) SmartVoltTema.estado.enPendienteContenedor
                    else SmartVoltTema.estado.enPositivoContenedor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // sincronizacion
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { viewModel.sincronizarConServidor() },
                enabled = !uiState.isSincronizandoServidor && pendientes > 0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isSincronizandoServidor) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Enviando…")
                } else {
                    Icon(Icons.Filled.CloudSync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (pendientes > 0) "Enviar datos al servidor" else "Todo sincronizado")
                }
            }
            // mantiene el mensaje durante la animacion de salida
            var ultimoMensaje by remember { mutableStateOf("") }
            var ultimoEsError by remember { mutableStateOf(false) }
            uiState.mensajeSincronizacion?.let {
                ultimoMensaje = it
                ultimoEsError = uiState.errorSincronizacion
            }
            AnimatedVisibility(visible = uiState.mensajeSincronizacion != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    MensajeSincronizacion(ultimoMensaje, ultimoEsError)
                }
            }
        }

        if (dias.isEmpty()) {
            item { HistorialVacio() }
        }

        // marcas agrupadas por dia
        dias.forEach { dia ->
            item(key = "dia-${dia.fecha}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ResumenHoras.etiquetaDia(dia.fecha, hoy).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    when {
                        dia.turnoAbierto && dia.minutosTrabajados == 0L -> ChipEstado(
                            texto = "Turno en curso",
                            fondo = SmartVoltTema.estado.positivoContenedor,
                            contenido = SmartVoltTema.estado.enPositivoContenedor,
                            icono = Icons.Filled.Timer
                        )
                        else -> ChipEstado(
                            texto = ResumenHoras.formatearDuracion(dia.minutosTrabajados) +
                                if (dia.turnoAbierto) " + en curso" else "",
                            fondo = MaterialTheme.colorScheme.surfaceVariant,
                            contenido = MaterialTheme.colorScheme.onSurfaceVariant,
                            icono = Icons.Filled.Timer
                        )
                    }
                }
            }
            items(dia.marcas, key = { it.id }) { asistencia ->
                ComponenteTarjetaAsistencia(asistencia = asistencia)
            }
        }
    }
}

@Composable
private fun TarjetaResumen(
    icono: ImageVector,
    valor: String,
    etiqueta: String,
    fondo: Color,
    texto: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = fondo)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icono, contentDescription = null, tint = texto)
            Spacer(modifier = Modifier.height(8.dp))
            Text(valor, style = MaterialTheme.typography.headlineSmall, color = texto)
            Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = texto.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun HistorialVacio() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.EventBusy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No hay asistencias registradas aún",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tus marcas de entrada y salida aparecerán aquí.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// resultado del envio: verde si llego, rojo si no
@Composable
private fun MensajeSincronizacion(texto: String, esError: Boolean) {
    val estado = SmartVoltTema.estado
    val fondo = if (esError) estado.negativoContenedor else estado.positivoContenedor
    val contenido = if (esError) estado.enNegativoContenedor else estado.enPositivoContenedor
    Surface(color = fondo, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (esError) Icons.Filled.CloudOff else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = contenido,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(texto, color = contenido, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
