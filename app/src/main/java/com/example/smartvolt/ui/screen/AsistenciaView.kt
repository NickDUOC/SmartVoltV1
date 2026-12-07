package com.example.smartvolt.ui.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.PhonelinkErase
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartvolt.model.ResumenHoras
import com.example.smartvolt.ui.component.ChipEstado
import com.example.smartvolt.data.FotosEntrada
import com.example.smartvolt.data.RelojConfiable
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.ui.component.TarjetaClima
import com.example.smartvolt.model.CalculoHora
import com.example.smartvolt.ui.theme.SmartVoltTema
import com.example.smartvolt.ui.theme.SmartVoltTheme
import com.example.smartvolt.viewmodel.FormularioViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.mapbox.geojson.Point
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.Marker
import kotlinx.coroutines.delay
import java.io.IOException
import kotlinx.coroutines.tasks.await
import java.util.Date


@OptIn(MapboxExperimental::class)
@SuppressLint("MissingPermission")
@Composable
fun AsistenciaView(viewModel: FormularioViewModel = viewModel { FormularioViewModel(checkNotNull(this[APPLICATION_KEY])) }) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // google fused location
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun tienePermisoUbicacion(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    var permisoConcedido by remember { mutableStateOf(tienePermisoUbicacion()) }
    // solo se guardarian ubis reales, si no null
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var buscandoUbicacion by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf("Obteniendo posición GPS...") }
    // aumenta cada vez que se pide reintentar el gps
    var intentoGps by remember { mutableIntStateOf(0) }
    // marca que espera confirmacion en el dialogo de entrada o salida
    var marcaPorConfirmar by remember { mutableStateOf<String?>(null) }

    var ahora by remember { mutableStateOf(Date(RelojConfiable.ahoraMs())) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = Date(RelojConfiable.ahoraMs())
            delay(1000)
        }
    }
    val horaVerificada = RelojConfiable.ancla.collectAsState().value != null

    // pide la ubi
    suspend fun fetchCurrentLocation() {
        buscandoUbicacion = true
        locationMessage = "Obteniendo posición GPS..."
        try {
            val location = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).await()

            if (location != null) {
                userLocation = Pair(location.latitude, location.longitude)
                locationMessage = "Ubicación obtenida"
            } else {
                userLocation = null
                locationMessage = "No se pudo obtener la ubicación. Revisa que el GPS esté activado."
            }
        } catch (e: Exception) {
            userLocation = null
            locationMessage = "Error al obtener la ubicación. Intenta de nuevo."
        } finally {
            buscandoUbicacion = false
        }
    }

    // permisos de ubi
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            permisoConcedido = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (!permisoConcedido) {
                userLocation = null
                locationMessage = "Permiso de ubicación denegado. Sin GPS no se puede marcar."
            }
        }
    )

    fun pedirPermisos() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // permisos si faltan
    LaunchedEffect(Unit) {
        if (!permisoConcedido) pedirPermisos()
    }

    // pedir la ubi solo cuando ya hay permiso
    LaunchedEffect(permisoConcedido, intentoGps) {
        if (permisoConcedido) fetchCurrentLocation()
    }

    DisposableEffect(permisoConcedido) {
        if (!permisoConcedido) return@DisposableEffect onDispose { }
        val solicitud = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(resultado: LocationResult) {
                resultado.lastLocation?.let {
                    userLocation = Pair(it.latitude, it.longitude)
                    locationMessage = "Ubicación obtenida"
                }
            }
        }
        fusedLocationClient.requestLocationUpdates(solicitud, callback, Looper.getMainLooper())
        onDispose { fusedLocationClient.removeLocationUpdates(callback) }
    }

    // recentrado de camara que me costo caleta
    val mapViewportState = rememberMapViewportState()
    LaunchedEffect(userLocation) {
        userLocation?.let { (lat, lon) ->
            mapViewportState.setCameraOptions {
                zoom(15.0)
                center(Point.fromLngLat(lon, lat))
            }
        }
    }

    // aviso despues de marcar
    LaunchedEffect(uiState.mensajeMarca) {
        uiState.mensajeMarca?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMarcaMostrado()
        }
    }

    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var operarioPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var latitudPendiente by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitudPendiente by rememberSaveable { mutableStateOf<Double?>(null) }
    var avisoCamara by remember { mutableStateOf<String?>(null) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val nombre = fotoPendiente
        val latitud = latitudPendiente
        val longitud = longitudPendiente
        val mismoOperario = operarioPendiente == Sesion.usuarioActual.value?.operarioId
        fotoPendiente = null
        operarioPendiente = null
        latitudPendiente = null
        longitudPendiente = null
        if (tomada && nombre != null && latitud != null && longitud != null && mismoOperario) {
            viewModel.registrarMarca("ENTRADA", latitud, longitud, nombre)
        } else {
            nombre?.let { FotosEntrada.archivo(context, it)?.delete() }
            avisoCamara = "Toma una foto para registrar la entrada."
        }
    }

    fun iniciarFoto(latitud: Double, longitud: Double) {
        val operario = Sesion.usuarioActual.value ?: return
        avisoCamara = null
        try {
            val foto = FotosEntrada.crear(context)
            fotoPendiente = foto.name
            operarioPendiente = operario.operarioId
            latitudPendiente = latitud
            longitudPendiente = longitud
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fotos", foto)
            camara.launch(uri)
            return
        } catch (_: ActivityNotFoundException) {
            avisoCamara = "El dispositivo no tiene una aplicación de cámara disponible."
        } catch (_: IOException) {
            avisoCamara = "No se pudo preparar la foto. Revisa el espacio disponible."
        } catch (_: SecurityException) {
            avisoCamara = "Android no pudo abrir la cámara para tomar la foto."
        }
        fotoPendiente?.let { FotosEntrada.archivo(context, it)?.delete() }
        fotoPendiente = null
        operarioPendiente = null
        latitudPendiente = null
        longitudPendiente = null
    }

    // dialogo de confirmacion antes de marcar
    marcaPorConfirmar?.let { tipo ->
        val esEntrada = tipo == "ENTRADA"
        AlertDialog(
            onDismissRequest = { marcaPorConfirmar = null },
            icon = {
                Icon(
                    if (esEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null
                )
            },
            title = { Text(if (esEntrada) "¿Marcar entrada?" else "¿Marcar salida?") },
            text = {
                Text(
                    "Se registrará tu ${if (esEntrada) "entrada" else "salida"} a las " +
                        CalculoHora.formato("HH:mm").format(ahora) +
                        " en ${uiState.faena}, con tu ubicación actual." +
                        if (esEntrada) " Toma una foto de la faena para completar la marca." else ""
                )
            },
            confirmButton = {
                Button(onClick = {
                    marcaPorConfirmar = null
                    userLocation?.let { (lat, lon) ->
                        if (esEntrada) iniciarFoto(lat, lon)
                        else viewModel.registrarMarca(tipo, lat, lon)
                    }
                }) { Text(if (esEntrada) "Tomar foto" else "Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { marcaPorConfirmar = null }) { Text("Cancelar") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TarjetaEstado(
                enFaena = uiState.estadoActual == "EN FAENA",
                fechaHoraUltimaMarca = uiState.fechaHoraUltimaMarca,
                ahora = ahora,
                horaVerificada = horaVerificada
            )

            // mapa
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    userLocation?.let { (lat, lon) ->
                        MapboxMap(
                            Modifier.fillMaxSize(),
                            mapViewportState = mapViewportState
                        ) {
                            Marker(point = Point.fromLngLat(lon, lat))
                        }
                        // chip sobre el mapa
                        Box(modifier = Modifier.padding(10.dp)) {
                            ChipEstado(
                                texto = "GPS activo",
                                fondo = SmartVoltTema.estado.positivoContenedor,
                                contenido = SmartVoltTema.estado.enPositivoContenedor,
                                icono = Icons.Filled.GpsFixed
                            )
                        }
                    } ?: SinUbicacion(
                        buscando = buscandoUbicacion,
                        mensaje = locationMessage,
                        permisoConcedido = permisoConcedido,
                        onReintentar = { if (permisoConcedido) intentoGps++ else pedirPermisos() }
                    )
                }
            }

            // botones de marca
            if (uiState.isVerificandoGps) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            "Guardando marca…",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else {
                val hayUbicacion = userLocation != null
                if (!hayUbicacion) {
                    Text(
                        text = "Se necesita tu ubicación GPS para marcar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
                // botones uno sobre otro y a el ancho: faciles de apretar con guantes
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    BotonMarca(
                        texto = "Entrada",
                        icono = Icons.AutoMirrored.Filled.Login,
                        color = SmartVoltTema.estado.positivo,
                        habilitado = hayUbicacion && fotoPendiente == null && uiState.proximoTipoMarcaPermitido == "ENTRADA",
                        onClick = { marcaPorConfirmar = "ENTRADA" },
                        modifier = Modifier.fillMaxWidth()
                    )
                    BotonMarca(
                        texto = "Salida",
                        icono = Icons.AutoMirrored.Filled.Logout,
                        color = SmartVoltTema.estado.negativo,
                        habilitado = hayUbicacion && uiState.proximoTipoMarcaPermitido == "SALIDA",
                        onClick = { marcaPorConfirmar = "SALIDA" },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            avisoCamara?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            userLocation?.let { (lat, lon) -> TarjetaClima(lat, lon) }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

// tarjeta superior: reloj en vivo + estado del operario
@Composable
private fun TarjetaEstado(enFaena: Boolean, fechaHoraUltimaMarca: String?, ahora: Date, horaVerificada: Boolean = true) {
    val estado = SmartVoltTema.estado
    val fondo = if (enFaena) estado.positivoContenedor else MaterialTheme.colorScheme.surfaceContainerHigh
    val texto = if (enFaena) estado.enPositivoContenedor else MaterialTheme.colorScheme.onSurface
    val acento = if (enFaena) estado.positivo else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = fondo)
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)) {
            Text(
                text = CalculoHora.formato("EEEE d 'de' MMMM").format(ahora)
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                color = texto.copy(alpha = 0.8f)
            )
            Text(
                text = CalculoHora.formato("HH:mm:ss").format(ahora),
                style = MaterialTheme.typography.displayMedium,
                color = texto
            )
            // de donde sale la hora: servidor (confiable) o telefono (sin conexion aun)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (horaVerificada) Icons.Filled.VerifiedUser else Icons.Filled.PhonelinkErase,
                    contentDescription = null,
                    tint = texto.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (horaVerificada) "Hora verificada con el servidor"
                    else "Hora del teléfono · se verificará al conectarse",
                    style = MaterialTheme.typography.bodySmall,
                    color = texto.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(acento.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (enFaena) Icons.Filled.Work else Icons.Filled.WorkOff,
                        contentDescription = null,
                        tint = acento
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (enFaena) "EN FAENA" else "FUERA DE FAENA",
                        style = MaterialTheme.typography.titleLarge,
                        color = acento
                    )
                    val detalle = when {
                        fechaHoraUltimaMarca == null -> "Aún no registras marcas"
                        enFaena -> {
                            val ahoraTexto = CalculoHora.formato("yyyy-MM-dd HH:mm:ss").format(ahora)
                            "Desde las ${fechaHoraUltimaMarca.substring(11, 16)} · " +
                                ResumenHoras.formatearDuracion(
                                    ResumenHoras.minutosEntre(fechaHoraUltimaMarca, ahoraTexto)
                                )
                        }
                        else -> "Última salida: ${fechaHoraUltimaMarca.substring(11, 16)}"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = texto.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(detalle, style = MaterialTheme.typography.bodyMedium, color = texto.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SinUbicacion(
    buscando: Boolean,
    mensaje: String,
    permisoConcedido: Boolean,
    onReintentar: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (buscando) {
            CircularProgressIndicator()
        } else {
            Icon(
                Icons.Filled.LocationOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!buscando) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onReintentar) {
                Text(if (permisoConcedido) "Reintentar GPS" else "Dar permiso de ubicación")
            }
        }
    }
}

@Composable
private fun BotonMarca(
    texto: String,
    icono: ImageVector,
    color: Color,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = MaterialTheme.colorScheme.surface
        ),
        modifier = modifier.height(96.dp)
    ) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(40.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text("Marcar", style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(texto, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TarjetaEstadoPreview() {
    SmartVoltTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaEstado(enFaena = true, fechaHoraUltimaMarca = "2026-11-30 08:02:00", ahora = Date())
            TarjetaEstado(enFaena = false, fechaHoraUltimaMarca = "2026-11-29 18:05:00", ahora = Date())
        }
    }
}
