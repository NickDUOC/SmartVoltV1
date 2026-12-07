package com.example.smartvolt.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.model.EstadoSolicitud
import com.example.smartvolt.model.ResumenHoras
import com.example.smartvolt.model.SolicitudHoraExtra
import com.example.smartvolt.model.ValidadorSolicitud
import com.example.smartvolt.ui.component.ChipEstado
import com.example.smartvolt.ui.theme.SmartVoltTema
import com.example.smartvolt.ui.theme.SmartVoltTheme
import com.example.smartvolt.viewmodel.HorasExtrasViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val LOCALE_CL: Locale = Locale.forLanguageTag("es-CL")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HorasExtrasView(viewModel: HorasExtrasViewModel = viewModel { HorasExtrasViewModel(checkNotNull(this[APPLICATION_KEY])) }) {
    val uiState by viewModel.uiState.collectAsState()
    val esSupervisor by viewModel.esSupervisor.collectAsState()
    val misSolicitudes by viewModel.misSolicitudes.collectAsState()
    val porRevisar by viewModel.porRevisar.collectAsState()
    val revisadas by viewModel.revisadas.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val hoy = remember { RelojConfiable.hoy() }

    // supervisor por revisar / revisadas / mias
    var filtroSupervisor by remember { mutableIntStateOf(0) }
    // solicitud que el supervisor esta rechazando (pide comentario)
    var rechazando by remember { mutableStateOf<SolicitudHoraExtra?>(null) }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (esSupervisor) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filtroSupervisor == 0,
                            onClick = { filtroSupervisor = 0 },
                            label = { Text("Por revisar (${porRevisar.size})") }
                        )
                        FilterChip(
                            selected = filtroSupervisor == 1,
                            onClick = { filtroSupervisor = 1 },
                            label = { Text("Revisadas") }
                        )
                        FilterChip(
                            selected = filtroSupervisor == 2,
                            onClick = { filtroSupervisor = 2 },
                            label = { Text("Mías") }
                        )
                    }
                }
            }

            val mostrandoMias = !esSupervisor || filtroSupervisor == 2
            if (mostrandoMias) {
                item { ResumenSolicitudes(misSolicitudes, hoy) }
            }

            val lista = when {
                mostrandoMias -> misSolicitudes
                filtroSupervisor == 0 -> porRevisar
                else -> revisadas
            }

            if (lista.isEmpty()) {
                item {
                    ListaVacia(
                        if (esSupervisor && filtroSupervisor == 0) "No hay solicitudes por revisar"
                        else "Aún no hay solicitudes de horas extras"
                    )
                }
            }

            items(lista, key = { it.id }) { solicitud ->
                TarjetaSolicitud(
                    solicitud = solicitud,
                    hoy = hoy,
                    mostrarOperario = !mostrandoMias,
                    onAprobar = if (esSupervisor && filtroSupervisor == 0) {
                        { viewModel.aprobar(solicitud) }
                    } else null,
                    onRechazar = if (esSupervisor && filtroSupervisor == 0) {
                        { rechazando = solicitud }
                    } else null
                )
            }
        }

        if (!esSupervisor || filtroSupervisor == 2) {
            ExtendedFloatingActionButton(
                onClick = { viewModel.abrirFormulario() },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Solicitar horas extras") },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (uiState.mostrandoFormulario) {
        FormularioSolicitud(
            estado = uiState,
            hoy = hoy,
            onFecha = viewModel::onFechaChange,
            onHoras = viewModel::onHorasChange,
            onMotivo = viewModel::onMotivoChange,
            onEnviar = { viewModel.enviarSolicitud() },
            onCerrar = viewModel::cerrarFormulario
        )
    }

    rechazando?.let { solicitud ->
        DialogoRechazo(
            solicitud = solicitud,
            onConfirmar = { comentario -> viewModel.rechazar(solicitud, comentario).also { if (it == null) rechazando = null } },
            onCancelar = { rechazando = null }
        )
    }
}

// resumen del operario
@Composable
private fun ResumenSolicitudes(solicitudes: List<SolicitudHoraExtra>, hoy: String) {
    val mes = hoy.take(7)
    val aprobadasMes = solicitudes
        .filter { it.estadoSolicitud == EstadoSolicitud.APROBADA && it.fecha.startsWith(mes) }
        .sumOf { it.horas }
    val pendientes = solicitudes.count { it.estadoSolicitud == EstadoSolicitud.PENDIENTE }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CuadroResumen(
            icono = Icons.Filled.MoreTime,
            valor = ValidadorSolicitud.formatearHoras(aprobadasMes),
            etiqueta = "Aprobadas este mes",
            fondo = SmartVoltTema.estado.positivoContenedor,
            texto = SmartVoltTema.estado.enPositivoContenedor,
            modifier = Modifier.weight(1f)
        )
        CuadroResumen(
            icono = Icons.Filled.HourglassTop,
            valor = "$pendientes",
            etiqueta = if (pendientes == 1) "Pendiente" else "Pendientes",
            fondo = SmartVoltTema.estado.pendienteContenedor,
            texto = SmartVoltTema.estado.enPendienteContenedor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CuadroResumen(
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

// tarjeta de una solicitud
@Composable
private fun TarjetaSolicitud(
    solicitud: SolicitudHoraExtra,
    hoy: String,
    mostrarOperario: Boolean,
    onAprobar: (() -> Unit)?,
    onRechazar: (() -> Unit)?
) {
    val estado = SmartVoltTema.estado
    val (fondoChip, textoChip, iconoChip) = when (solicitud.estadoSolicitud) {
        EstadoSolicitud.PENDIENTE -> Triple(estado.pendienteContenedor, estado.enPendienteContenedor, Icons.Filled.HourglassTop)
        EstadoSolicitud.APROBADA -> Triple(estado.positivoContenedor, estado.enPositivoContenedor, Icons.Filled.CheckCircle)
        EstadoSolicitud.RECHAZADA -> Triple(estado.negativoContenedor, estado.enNegativoContenedor, Icons.Filled.Cancel)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ValidadorSolicitud.formatearHoras(solicitud.horas),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ResumenHoras.etiquetaDia(solicitud.fecha, hoy)
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (mostrarOperario) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Person, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${solicitud.nombreOperario} · ${solicitud.operarioId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                ChipEstado(solicitud.estadoSolicitud.etiqueta, fondoChip, textoChip, iconoChip)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.AutoMirrored.Filled.Notes, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    solicitud.motivo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // respuesta del supervisor
            if (solicitud.revisadaPor != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${solicitud.estadoSolicitud.etiqueta} por ${solicitud.revisadaPor}" +
                        (solicitud.comentarioSupervisor?.let { ": \"$it\"" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = textoChip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(fondoChip)
                        .padding(10.dp)
                )
            }

            if (onAprobar != null && onRechazar != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onRechazar,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = estado.negativo),
                        modifier = Modifier.weight(1f)
                    ) { Text("Rechazar") }
                    Button(
                        onClick = onAprobar,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = estado.positivo,
                            contentColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text("Aprobar") }
                }
            }
        }
    }
}

@Composable
private fun ListaVacia(texto: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.MoreTime, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            texto,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// formulario
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormularioSolicitud(
    estado: com.example.smartvolt.model.SolicitudFormModel,
    hoy: String,
    onFecha: (String) -> Unit,
    onHoras: (String) -> Unit,
    onMotivo: (String) -> Unit,
    onEnviar: () -> Unit,
    onCerrar: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mostrarCalendario by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Solicitar horas extras", style = MaterialTheme.typography.titleLarge)
            Text(
                "Tu supervisor revisará la solicitud.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            // fecha: se abre el calendariooo
            Box {
                OutlinedTextField(
                    value = estado.fecha?.let { formatearFechaLarga(it) } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Día") },
                    placeholder = { Text("Elige una fecha") },
                    leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                    isError = estado.errorFecha != null,
                    supportingText = estado.errorFecha?.let { { Text(it) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                // capa transparente para que todo el campo abra el calendario
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { mostrarCalendario = true }
                )
            }

            // atajos + campo de horas
            Text("Horas", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "2", "3", "4").forEach { h ->
                    FilterChip(
                        selected = estado.horas == h,
                        onClick = { onHoras(h) },
                        label = { Text("$h h") }
                    )
                }
            }
            OutlinedTextField(
                value = estado.horas,
                onValueChange = onHoras,
                label = { Text("Cantidad de horas") },
                leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null) },
                singleLine = true,
                isError = estado.errorHoras != null,
                supportingText = { Text(estado.errorHoras ?: "Entre 0,5 y 4 horas (ej: 1,5)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estado.motivo,
                onValueChange = onMotivo,
                label = { Text("Motivo") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                minLines = 3,
                isError = estado.errorMotivo != null,
                supportingText = {
                    Row {
                        Text(
                            estado.errorMotivo ?: "Ej: mantención de transformador en subestación",
                            modifier = Modifier.weight(1f)
                        )
                        Text("${estado.motivo.trim().length}/${ValidadorSolicitud.LARGO_MAXIMO_MOTIVO}")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onEnviar,
                enabled = !estado.enviando,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (estado.enviando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Enviar solicitud", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (mostrarCalendario) {
        // el calendario solo deja elegir desde hoy hasta 30 dias mas
        val hoyUtc = remember { fechaAMillisUtc(hoy) }
        val limiteUtc = remember {
            fechaAMillisUtc(ResumenHoras.sumarDias(hoy, ValidadorSolicitud.DIAS_ANTICIPACION_MAXIMA) ?: hoy)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = estado.fecha?.let { fechaAMillisUtc(it) },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in hoyUtc..limiteUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { onFecha(millisUtcAFecha(it)) }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DialogoRechazo(
    solicitud: SolicitudHoraExtra,
    onConfirmar: (String) -> String?,
    onCancelar: () -> Unit
) {
    var comentario by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCancelar,
        icon = { Icon(Icons.Filled.Cancel, contentDescription = null) },
        title = { Text("Rechazar solicitud") },
        text = {
            Column {
                Text(
                    "${solicitud.nombreOperario} pidió ${ValidadorSolicitud.formatearHoras(solicitud.horas)} " +
                        "para el ${formatearFechaLarga(solicitud.fecha)}."
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = comentario,
                    onValueChange = { comentario = it; error = null },
                    label = { Text("Motivo del rechazo") },
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { error = onConfirmar(comentario) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("Rechazar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

private fun formatearFechaLarga(fecha: String): String {
    val d = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha) }.getOrNull() ?: return fecha
    return SimpleDateFormat("EEEE d 'de' MMMM", LOCALE_CL).format(d)
}

// el datepicker trabaja en ms
private fun fechaAMillisUtc(fecha: String): Long {
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    return f.parse(fecha)?.time ?: 0L
}

private fun millisUtcAFecha(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(millis))

@Preview(showBackground = true)
@Composable
private fun TarjetaSolicitudPreview() {
    SmartVoltTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TarjetaSolicitud(
                SolicitudHoraExtra(1, "OP-8492", "Juan Pérez", "Smart-Volt Norte", "2026-12-02", 2.0,
                    "Mantención de transformador en subestación", creadaEn = "2026-11-30 10:00:00"),
                hoy = "2026-11-30", mostrarOperario = true, onAprobar = {}, onRechazar = {}
            )
            TarjetaSolicitud(
                SolicitudHoraExtra(2, "OP-8492", "Juan Pérez", "Smart-Volt Norte", "2026-11-28", 1.5,
                    "Cierre de turno por falla eléctrica", EstadoSolicitud.RECHAZADA.name,
                    "Ya hay personal asignado", "Carlos Rojas", "2026-11-27 09:00:00"),
                hoy = "2026-11-30", mostrarOperario = false, onAprobar = null, onRechazar = null
            )
        }
    }
}
