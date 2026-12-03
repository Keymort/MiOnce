package com.kevs.mionce.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID

/** Guarda fotos (tickets, documentos, terreno) dentro de la app y las carga reducidas. */
object Fotos {

    private fun carpeta(ctx: Context): File = File(ctx.filesDir, "fotos").apply { mkdirs() }

    /** Copia la imagen elegida a la carpeta privada de la app y devuelve su ruta. */
    fun guardar(ctx: Context, uri: Uri): String? = try {
        val destino = File(carpeta(ctx), "${UUID.randomUUID()}.jpg")
        ctx.contentResolver.openInputStream(uri)?.use { entrada ->
            destino.outputStream().use { entrada.copyTo(it) }
        }
        if (destino.exists() && destino.length() > 0) destino.absolutePath else null
    } catch (_: Exception) {
        null
    }

    fun borrar(ruta: String) {
        try { File(ruta).delete() } catch (_: Exception) {}
    }

    /** Carga la foto reducida para no gastar memoria. */
    fun cargar(ruta: String, maxLado: Int = 1024): Bitmap? = try {
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(ruta, opciones)
        var muestra = 1
        while (opciones.outWidth / muestra > maxLado || opciones.outHeight / muestra > maxLado) muestra *= 2
        BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = muestra })
    } catch (_: Exception) {
        null
    }
}
