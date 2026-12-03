package com.kevs.mionce

import android.content.Context
import android.net.Uri
import com.kevs.mionce.data.AppDatabase
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Respaldo completo en un .zip: base de datos + fotos. */
object Respaldo {

    fun exportar(ctx: Context, destino: Uri): Boolean = try {
        AppDatabase.get(ctx).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        val db = ctx.getDatabasePath(AppDatabase.NOMBRE)
        val fotos = File(ctx.filesDir, "fotos")
        ctx.contentResolver.openOutputStream(destino)?.use { salida ->
            ZipOutputStream(salida).use { zip ->
                zip.putNextEntry(ZipEntry(AppDatabase.NOMBRE))
                db.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                fotos.listFiles()?.forEach { f ->
                    zip.putNextEntry(ZipEntry("fotos/" + f.name))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        true
    } catch (_: Exception) {
        false
    }

    fun importar(ctx: Context, origen: Uri): Boolean = try {
        val temporal = File(ctx.cacheDir, "restaurar").apply { deleteRecursively(); mkdirs() }
        var hayBase = false
        ctx.contentResolver.openInputStream(origen)?.use { entrada ->
            ZipInputStream(entrada).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    val nombre = e.name
                    val valido = nombre == AppDatabase.NOMBRE || (nombre.startsWith("fotos/") && !nombre.contains(".."))
                    if (!e.isDirectory && valido) {
                        val f = File(temporal, nombre)
                        f.parentFile?.mkdirs()
                        f.outputStream().use { zip.copyTo(it) }
                        if (nombre == AppDatabase.NOMBRE) hayBase = true
                    }
                    e = zip.nextEntry
                }
            }
        }
        val base = File(temporal, AppDatabase.NOMBRE)
        val cabecera = if (hayBase) base.inputStream().use { s -> ByteArray(15).also { s.read(it) } } else null
        if (cabecera == null || String(cabecera, Charsets.US_ASCII) != "SQLite format 3") {
            false
        } else {
            AppDatabase.cerrar()
            val destino = ctx.getDatabasePath(AppDatabase.NOMBRE)
            base.copyTo(destino, overwrite = true)
            listOf("-wal", "-shm", "-journal").forEach { File(destino.path + it).delete() }
            val fotos = File(ctx.filesDir, "fotos").apply { mkdirs() }
            File(temporal, "fotos").listFiles()?.forEach { it.copyTo(File(fotos, it.name), overwrite = true) }
            temporal.deleteRecursively()
            true
        }
    } catch (_: Exception) {
        false
    }
}
