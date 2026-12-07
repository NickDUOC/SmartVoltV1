package com.example.smartvolt.ui.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.smartvolt.data.FotosEntrada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun FotoEntradaHistorial(nombre: String) {
    var mostrar by remember { mutableStateOf(false) }
    TextButton(onClick = { mostrar = true }) { Text("Ver foto de entrada") }
    if (mostrar) {
        val context = LocalContext.current
        val foto by produceState<Pair<Boolean, Bitmap?>>(true to null, nombre) {
            value = false to withContext(Dispatchers.IO) {
                val archivo = FotosEntrada.archivo(context, nombre)
                if (archivo?.isFile != true) return@withContext null
                runCatching {
                    if (Build.VERSION.SDK_INT >= 28) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(archivo)) { decoder, info, _ ->
                            decoder.setTargetSampleSize((maxOf(info.size.width, info.size.height) / 1000).coerceAtLeast(1))
                        }
                    } else {
                        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(archivo.path, opciones)
                        opciones.inSampleSize = Integer.highestOneBit(
                            (maxOf(opciones.outWidth, opciones.outHeight) / 1000).coerceAtLeast(1)
                        )
                        opciones.inJustDecodeBounds = false
                        BitmapFactory.decodeFile(archivo.path, opciones)
                    }
                }.getOrNull()
            }
        }
        AlertDialog(
            onDismissRequest = { mostrar = false },
            title = { Text("Foto de entrada") },
            text = {
                val imagen = foto.second
                when {
                    foto.first -> Text("Cargando…")
                    imagen == null -> Text("La foto no está disponible en este teléfono.")
                    else -> Image(
                        imagen.asImageBitmap(),
                        contentDescription = "Evidencia fotográfica de la entrada",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { mostrar = false }) { Text("Cerrar") } }
        )
    }
}
