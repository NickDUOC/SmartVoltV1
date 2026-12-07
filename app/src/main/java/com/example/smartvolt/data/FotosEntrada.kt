package com.example.smartvolt.data

import android.content.Context
import android.graphics.BitmapFactory
import java.io.File

object FotosEntrada {
    private const val CARPETA = "fotos_entrada"
    private val nombreValido = Regex("entrada_[a-zA-Z0-9-]+\\.jpg")

    fun crear(context: Context): File {
        val carpeta = File(context.filesDir, CARPETA)
        carpeta.mkdirs()
        return File.createTempFile("entrada_", ".jpg", carpeta)
    }

    fun archivo(context: Context, nombre: String): File? =
        nombre.takeIf(nombreValido::matches)?.let { File(File(context.filesDir, CARPETA), it) }

    fun tieneImagen(context: Context, nombre: String): Boolean {
        val archivo = archivo(context, nombre) ?: return false
        if (!archivo.isFile || archivo.length() == 0L) return false
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.path, opciones)
        return opciones.outWidth > 0 && opciones.outHeight > 0
    }
}
