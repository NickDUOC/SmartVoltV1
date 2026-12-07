package com.example.smartvolt.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.smartvolt.data.Sesion
import com.example.smartvolt.model.Rol
import com.example.smartvolt.ui.component.AvatarIniciales
import com.example.smartvolt.ui.theme.AzulVolt

private enum class Pestana(
    val ruta: String,
    val etiqueta: String,
    val titulo: String,
    val icono: ImageVector,
    val soloSupervisor: Boolean = false
) {
    MARCAR("marcar", "Marcar", "Control de asistencia", Icons.Filled.CheckCircle),
    EQUIPO("equipo", "Equipo", "Mi equipo en faena", Icons.Filled.Groups, soloSupervisor = true),
    HISTORIAL("historial", "Historial", "Historial de asistencias", Icons.AutoMirrored.Filled.List),
    HORAS_EXTRA("horas_extra", "Horas extra", "Horas extras", Icons.Filled.MoreTime),
    PERFIL("perfil", "Perfil", "Mi perfil", Icons.Filled.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContainerView(onCerrarSesion: () -> Unit, onGestionarEquipos: (() -> Unit)? = null) {
    val subNavController = rememberNavController()
    val navBackStackEntry by subNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val pestanaActual = Pestana.entries.firstOrNull { it.ruta == currentRoute } ?: Pestana.MARCAR
    val usuario by Sesion.usuarioActual.collectAsState()

    Scaffold(
        topBar = {
            // color del perfil
            if (pestanaActual != Pestana.PERFIL) {
                TopAppBar(
                    title = {
                        Column {
                            Text(pestanaActual.titulo, style = MaterialTheme.typography.titleLarge)
                            usuario?.let {
                                Text(
                                    "${it.nombre} · ${it.faena}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    },
                    actions = {
                        usuario?.let {
                            IconButton(onClick = { irA(subNavController, Pestana.PERFIL.ruta) }) {
                                AvatarIniciales(it.iniciales, tamano = 36.dp)
                            }
                        }
                    },
                    // azul de marca en modo claro y oscuro (igual que login y perfil)
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AzulVolt,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            }
        },
        bottomBar = {
            NavigationBar {
                val esSupervisor = usuario?.rol == Rol.SUPERVISOR
                Pestana.entries.filter { !it.soloSupervisor || esSupervisor }.forEach { pestana ->
                    NavigationBarItem(
                        selected = pestana == pestanaActual,
                        onClick = { irA(subNavController, pestana.ruta) },
                        label = { Text(pestana.etiqueta) },
                        icon = { Icon(imageVector = pestana.icono, contentDescription = pestana.etiqueta) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = subNavController,
            startDestination = Pestana.MARCAR.ruta,
            // se quita la topbar y se añade el mini circulito
            modifier = Modifier.padding(
                top = if (pestanaActual == Pestana.PERFIL) 0.dp else innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding()
            )
        ) {
            composable(Pestana.MARCAR.ruta) { AsistenciaView() }
            composable(Pestana.EQUIPO.ruta) { EquipoView() }
            composable(Pestana.HISTORIAL.ruta) { ListaAsistenciasView() }
            composable(Pestana.HORAS_EXTRA.ruta) { HorasExtrasView() }
            composable(Pestana.PERFIL.ruta) {
                PerfilView(onCerrarSesion = onCerrarSesion, onGestionarEquipos = onGestionarEquipos)
            }
        }
    }
}

private fun irA(navController: NavHostController, ruta: String) {
    navController.navigate(ruta) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
