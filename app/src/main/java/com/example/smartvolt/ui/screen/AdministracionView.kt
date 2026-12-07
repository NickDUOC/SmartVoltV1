package com.example.smartvolt.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartvolt.service.ColorEquipo
import com.example.smartvolt.service.RetrofitClient
import com.example.smartvolt.service.TrabajadorConEquipo
import com.example.smartvolt.viewmodel.AdministracionViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdministracionView(
    onCerrarSesion: () -> Unit,
    onVolver: (() -> Unit)? = null,
    modelo: AdministracionViewModel = viewModel { AdministracionViewModel(RetrofitClient.administracion) }
) {
    val estado by modelo.estado.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Administración") },
                navigationIcon = {
                    if (onVolver != null) TextButton(onClick = onVolver) { Text("Volver") }
                },
                actions = { TextButton(onClick = onCerrarSesion) { Text("Cerrar sesión") } }
            )
        }
    ) { margen ->
        LazyColumn(
            modifier = Modifier.padding(margen),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Equipos de trabajo", style = MaterialTheme.typography.headlineSmall)
                TextButton(
                    onClick = modelo::actualizar,
                    enabled = !estado.ocupado
                ) { Text("Actualizar") }
                if (estado.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
                estado.mensaje?.let {
                    Text(it, color = if (estado.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
                if (estado.trabajadores?.isEmpty() == true) Text("No hay trabajadores registrados.")
            }
            items(estado.trabajadores.orEmpty(), key = { it.id }) { trabajador ->
                TarjetaTrabajador(trabajador, habilitada = !estado.ocupado) { color ->
                    modelo.guardarEquipo(trabajador.id, color)
                }
            }
        }
    }
}

@Composable
private fun TarjetaTrabajador(
    trabajador: TrabajadorConEquipo,
    habilitada: Boolean,
    guardar: (ColorEquipo?) -> Unit
) {
    var seleccionado by remember(trabajador.color) { mutableStateOf(trabajador.color) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(trabajador.nombre, style = MaterialTheme.typography.titleMedium)
            Text(trabajador.faena, style = MaterialTheme.typography.bodySmall)
            Text(trabajador.color?.let { "Equipo ${it.etiqueta}" } ?: "Sin equipo asignado")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorEquipo.entries.forEach { color ->
                    FilterChip(
                        selected = seleccionado == color,
                        onClick = { seleccionado = color },
                        label = { Text(color.etiqueta) },
                        enabled = habilitada
                    )
                }
            }
            Button(
                onClick = { guardar(seleccionado) },
                enabled = habilitada && seleccionado != null && seleccionado != trabajador.color
            ) { Text("Guardar equipo") }
            if (trabajador.color != null) {
                TextButton(onClick = { guardar(null) }, enabled = habilitada) {
                    Text("Quitar equipo")
                }
            }
        }
    }
}
