package com.example.smartvolt.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.smartvolt.service.ColorEquipo
import com.example.smartvolt.service.RetrofitClient
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.Rol
import com.example.smartvolt.model.Usuario
import com.example.smartvolt.ui.component.AvatarIniciales
import com.example.smartvolt.ui.component.ChipEstado
import com.example.smartvolt.ui.component.FilaDato
import com.example.smartvolt.ui.theme.AzulVolt
import com.example.smartvolt.ui.theme.AzulVoltOscuro
import com.example.smartvolt.ui.theme.SmartVoltTheme

@Composable
fun PerfilView(onCerrarSesion: () -> Unit, onGestionarEquipos: (() -> Unit)? = null) {
    val usuario by Sesion.usuarioActual.collectAsState()
    usuario?.let {
        ContenidoPerfil(it, onCerrarSesion, mostrarEquipo = true, onGestionarEquipos = onGestionarEquipos)
    }
}

@Composable
private fun ContenidoPerfil(
    usuario: Usuario,
    onCerrarSesion: () -> Unit,
    mostrarEquipo: Boolean = false,
    onGestionarEquipos: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // cabecera con avatar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(AzulVolt, AzulVoltOscuro)))
                .statusBarsPadding() // el degradado llega hasta arriba, bajo la barra de estado
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarIniciales(usuario.iniciales, tamano = 88.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = usuario.nombre,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                ChipEstado(
                    texto = usuario.rol.etiqueta,
                    fondo = Color.White.copy(alpha = 0.18f),
                    contenido = Color.White,
                    icono = Icons.Filled.Engineering
                )
            }
        }

        if (mostrarEquipo) EquipoDelTrabajador(usuario.operarioId)
        if (onGestionarEquipos != null) {
            OutlinedButton(
                onClick = onGestionarEquipos,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) { Text("Cambiar equipos del personal") }
        }

        // datos
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                FilaDato(Icons.Filled.Email, "Correo", usuario.correo)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato(Icons.Filled.Badge, "ID Operario", usuario.operarioId)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato(Icons.Filled.Factory, "Faena", usuario.faena)
            }
        }

        Text(
            text = "Smart-Volt SpA",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onCerrarSesion,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(50.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text("Cerrar sesión")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun PerfilPreview() {
    SmartVoltTheme {
        ContenidoPerfil(
            Usuario("juan.perez@duocuc.cl", "", "", "Juan Pérez", "OP-8492", "Smart-Volt Norte", Rol.OPERARIO),
            onCerrarSesion = {}
        )
    }
}

@Composable
private fun EquipoDelTrabajador(operarioId: String) {
    var equipo by remember(operarioId) { mutableStateOf<ColorEquipo?>(null) }
    var error by remember(operarioId) { mutableStateOf(false) }
    var cargando by remember(operarioId) { mutableStateOf(true) }
    var consulta by remember(operarioId) { mutableIntStateOf(0) }
    LaunchedEffect(operarioId, consulta) {
        cargando = true
        error = false
        try {
            equipo = RetrofitClient.api.equipo(operarioId).color
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = true
        } finally {
            cargando = false
        }
    }
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Mi equipo", style = MaterialTheme.typography.titleMedium)
            when {
                cargando -> Text("Consultando equipo…")
                error -> Text("No se pudo consultar tu equipo.")
                else -> {
                    val asignado = equipo
                    if (asignado == null) {
                        Text("Sin equipo asignado")
                    } else {
                        val (fondo, texto) = when (asignado) {
                            ColorEquipo.AMARILLO -> Color(0xFFFFE082) to Color(0xFF372600)
                            ColorEquipo.ROJO -> Color(0xFFFFCDD2) to Color(0xFF650D17)
                            ColorEquipo.AZUL -> Color(0xFFBBDEFB) to Color(0xFF07365B)
                        }
                        ChipEstado(texto = "Equipo ${asignado.etiqueta}", fondo = fondo, contenido = texto)
                    }
                }
            }
            TextButton(onClick = { consulta++ }, enabled = !cargando) { Text("Actualizar") }
        }
    }
}
