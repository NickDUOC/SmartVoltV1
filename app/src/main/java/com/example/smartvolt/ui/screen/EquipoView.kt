package com.example.smartvolt.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartvolt.model.Asistencia
import com.example.smartvolt.model.EstadoPresencia
import com.example.smartvolt.model.PresenciaEquipo
import com.example.smartvolt.model.PresenciaOperario
import com.example.smartvolt.model.ResumenHoras
import com.example.smartvolt.model.Usuario
import com.example.smartvolt.ui.component.AvatarIniciales
import com.example.smartvolt.ui.component.ChipEstado
import com.example.smartvolt.ui.theme.SmartVoltTema
import com.example.smartvolt.ui.theme.SmartVoltTheme
import com.example.smartvolt.viewmodel.EquipoViewModel

// si el equipo esta o no en base a las marcas guardadas
@Composable
fun EquipoView(viewModel: EquipoViewModel = viewModel { EquipoViewModel(checkNotNull(this[APPLICATION_KEY])) }) {
    val equipo by viewModel.equipo.collectAsState()
    ContenidoEquipo(equipo)
}

@Composable
private fun ContenidoEquipo(equipo: List<PresenciaOperario>) {
    val resumen = PresenciaEquipo.resumen(equipo)
    val estado = SmartVoltTema.estado

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContadorEstado(
                    "${resumen.enFaena}", "En faena", Icons.Filled.Work,
                    estado.positivoContenedor, estado.enPositivoContenedor, Modifier.weight(1f)
                )
                ContadorEstado(
                    "${resumen.salieron}", if (resumen.salieron == 1) "Salió" else "Salieron",
                    Icons.AutoMirrored.Filled.Logout,
                    MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant,
                    Modifier.weight(1f)
                )
                ContadorEstado(
                    "${resumen.sinMarcar}", "Sin marcar", Icons.Filled.HourglassEmpty,
                    estado.negativoContenedor, estado.enNegativoContenedor, Modifier.weight(1f)
                )
            }
        }
        if (resumen.pendientes > 0) {
            item {
                ChipEstado(
                    texto = if (resumen.pendientes == 1) "1 marca del equipo aún no llega al servidor"
                    else "${resumen.pendientes} marcas del equipo aún no llegan al servidor",
                    fondo = estado.pendienteContenedor,
                    contenido = estado.enPendienteContenedor,
                    icono = Icons.Filled.CloudUpload
                )
            }
        }
        item {
            Text(
                "Operarios de la faena",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (equipo.isEmpty()) {
            item { EquipoVacio() }
        }
        items(equipo, key = { it.usuario.operarioId }) { TarjetaOperario(it) }
    }
}

@Composable
private fun ContadorEstado(
    valor: String,
    etiqueta: String,
    icono: ImageVector,
    fondo: Color,
    texto: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = fondo)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icono, contentDescription = null, tint = texto, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(valor, style = MaterialTheme.typography.headlineMedium, color = texto)
            Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = texto.copy(alpha = 0.85f), maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaOperario(p: PresenciaOperario) {
    val estado = SmartVoltTema.estado
    val (fondoChip, textoChip) = when (p.estado) {
        EstadoPresencia.EN_FAENA -> estado.positivoContenedor to estado.enPositivoContenedor
        EstadoPresencia.SALIO -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        EstadoPresencia.SIN_MARCAR -> estado.negativoContenedor to estado.enNegativoContenedor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarIniciales(p.usuario.iniciales, tamano = 44.dp, fondo = fondoChip, texto = textoChip)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(p.usuario.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(
                        p.usuario.operarioId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChipEstado(texto = p.estado.etiqueta, fondo = fondoChip, contenido = textoChip)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                detalle(p),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (p.olvidoSalida || p.marcasPendientes > 0 || p.relojAlterado) {
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (p.relojAlterado) {
                        ChipEstado(
                            texto = "Reloj del teléfono alterado",
                            fondo = estado.negativoContenedor,
                            contenido = estado.enNegativoContenedor,
                            icono = Icons.Filled.Warning
                        )
                    }
                    if (p.olvidoSalida) {
                        ChipEstado(
                            texto = "Sin salida desde ${fechaCorta(p.ultimaMarca!!)}",
                            fondo = estado.negativoContenedor,
                            contenido = estado.enNegativoContenedor,
                            icono = Icons.Filled.Warning
                        )
                    }
                    if (p.marcasPendientes > 0) {
                        ChipEstado(
                            texto = "${p.marcasPendientes} por enviar",
                            fondo = estado.pendienteContenedor,
                            contenido = estado.enPendienteContenedor,
                            icono = Icons.Filled.CloudUpload
                        )
                    }
                }
            }
        }
    }
}

// texto bajo el nombre segun el estado
private fun detalle(p: PresenciaOperario): String {
    val ultima = p.ultimaMarca
    val horasHoy = ResumenHoras.formatearDuracion(p.minutosHoy)
    return when {
        ultima == null -> "Sin marcas registradas"
        p.estado == EstadoPresencia.EN_FAENA && p.olvidoSalida -> "Entrada ${fechaCorta(ultima)} a las ${hora(ultima)}"
        p.estado == EstadoPresencia.EN_FAENA -> "Entrada a las ${hora(ultima)} · $horasHoy hoy"
        p.estado == EstadoPresencia.SALIO -> "Salida a las ${hora(ultima)} · $horasHoy hoy"
        else -> "Última marca: ${fechaCorta(ultima)}, ${hora(ultima)}"
    }
}

private fun hora(a: Asistencia) = a.fechaHora.substring(11, 16)

// "2026-11-29 ..." -> "29/11"
private fun fechaCorta(a: Asistencia) = "${a.fechaHora.substring(8, 10)}/${a.fechaHora.substring(5, 7)}"

@Composable
private fun EquipoVacio() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Text(
                "No hay operarios asignados a tu faena",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EquipoPreview() {
    fun u(n: String, id: String) = Usuario("$id@duocuc.cl", "", "", n, id, "Smart-Volt Norte")
    val marcas = listOf(
        Asistencia(1, "OP-1", "Smart-Volt Norte", "ENTRADA", "2026-11-30 08:02:00", 0.0, 0.0, false),
        Asistencia(2, "OP-2", "Smart-Volt Norte", "ENTRADA", "2026-11-30 07:00:00", 0.0, 0.0, true),
        Asistencia(3, "OP-2", "Smart-Volt Norte", "SALIDA", "2026-11-30 11:30:00", 0.0, 0.0, true),
        Asistencia(4, "OP-3", "Smart-Volt Norte", "ENTRADA", "2026-11-29 08:00:00", 0.0, 0.0, true)
    )
    val equipo = PresenciaEquipo.calcular(
        listOf(u("Juan Pérez", "OP-1"), u("Pedro Soto", "OP-2"), u("Ana Muñoz", "OP-3"), u("Luis Vera", "OP-4")),
        marcas, "2026-11-30", "2026-11-30 12:00:00"
    )
    SmartVoltTheme { ContenidoEquipo(equipo) }
}
