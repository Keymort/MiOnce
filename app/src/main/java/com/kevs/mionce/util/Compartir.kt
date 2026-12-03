package com.kevs.mionce.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.kevs.mionce.data.*
import java.io.File

/** Compartir por WhatsApp (texto e imagen) y reporte PDF de la temporada. */
object Compartir {

    fun texto(ctx: Context, texto: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        ctx.startActivity(Intent.createChooser(intent, "Compartir con…").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun archivo(ctx: Context, f: File, tipo: String) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".archivos", f)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = tipo
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "Compartir con…").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun color(argb: Long): Int = argb.toInt()

    /** Genera la imagen de la alineación (PNG) lista para mandar al grupo del equipo. */
    fun imagenAlineacion(ctx: Context, equipo: String, p: Partido, jugadores: List<Jugador>, colorPrincipal: Int): File? = try {
        val ancho = 1080
        val alto = 1560
        val cabecera = 230
        val bmp = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)

        // Fondo negro con franjas del color principal (estilo uniforme)
        c.drawColor(color(0xFF05070DL))
        pintura.color = colorPrincipal
        pintura.alpha = 70
        var x = -alto.toFloat()
        while (x < ancho) {
            val franja = Path().apply {
                moveTo(x, alto.toFloat()); lineTo(x + 50, alto.toFloat()); lineTo(x + 50 + alto, 0f); lineTo(x + alto, 0f); close()
            }
            c.drawPath(franja, pintura)
            x += 160
        }
        pintura.alpha = 255

        // Encabezado
        val titulo = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0xFFFFFFFFL); textSize = 64f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0xFFBFDBFEL); textSize = 38f; textAlign = Paint.Align.CENTER }
        c.drawText(if (p.local) "$equipo vs ${p.rival}" else "${p.rival} vs $equipo", ancho / 2f, 100f, titulo)
        c.drawText("${Fmt.larga(p.fecha)}${p.hora?.let { " · " + Fmt.hora(it) } ?: ""} · ${p.formacion}", ancho / 2f, 165f, sub)

        // Cancha
        val m = 40f
        val campo = RectF(m, cabecera.toFloat(), ancho - m, alto - m)
        val franjas = 10
        val altoFranja = campo.height() / franjas
        for (i in 0 until franjas) {
            pintura.color = if (i % 2 == 0) color(0xFF1F7A3AL) else color(0xFF238C43L)
            c.drawRect(campo.left, campo.top + i * altoFranja, campo.right, campo.top + (i + 1) * altoFranja + 1, pintura)
        }
        val linea = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0xCCFFFFFFL); style = Paint.Style.STROKE; strokeWidth = 5f }
        val w = campo.width()
        val h = campo.height()
        c.drawRect(campo.left + 20, campo.top + 20, campo.right - 20, campo.bottom - 20, linea)
        c.drawLine(campo.left + 20, campo.centerY(), campo.right - 20, campo.centerY(), linea)
        c.drawCircle(campo.centerX(), campo.centerY(), w * 0.13f, linea)
        c.drawRect(campo.centerX() - w * 0.28f, campo.top + 20, campo.centerX() + w * 0.28f, campo.top + 20 + h * 0.15f, linea)
        c.drawRect(campo.centerX() - w * 0.28f, campo.bottom - 20 - h * 0.15f, campo.centerX() + w * 0.28f, campo.bottom - 20, linea)

        // Jugadores
        val asignacion = leerAlineacion(p.alineacion)
        val radio = 52f
        val numero = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0xFFFFFFFFL); textSize = 44f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val nombre = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0xFFFFFFFFL); textSize = 32f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val fondoNombre = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0x99000000L) }
        Cat.puestos(p.formacion).forEachIndexed { i, puesto ->
            val cx = campo.left + puesto.x * w
            val cy = campo.top + puesto.y * h
            val j = asignacion[i]?.let { id -> jugadores.find { it.id == id } }
            pintura.color = colorPrincipal
            c.drawCircle(cx, cy, radio, pintura)
            val foto = j?.foto?.let { Fotos.cargar(it, 200) }
            if (foto != null) {
                c.save()
                c.clipPath(Path().apply { addCircle(cx, cy, radio - 4, Path.Direction.CW) })
                c.drawBitmap(foto, null, RectF(cx - radio, cy - radio, cx + radio, cy + radio), null)
                c.restore()
            } else {
                c.drawText(j?.numero?.toString() ?: puesto.rol, cx, cy + 15, numero)
            }
            pintura.color = color(0xFFFFFFFFL)
            pintura.style = Paint.Style.STROKE
            pintura.strokeWidth = 5f
            c.drawCircle(cx, cy, radio, pintura)
            pintura.style = Paint.Style.FILL
            val texto = j?.let { it.apodo.ifBlank { it.nombre.substringBefore(" ") } } ?: "—"
            val anchoTexto = nombre.measureText(texto)
            c.drawRoundRect(RectF(cx - anchoTexto / 2 - 12, cy + radio + 8, cx + anchoTexto / 2 + 12, cy + radio + 52), 12f, 12f, fondoNombre)
            c.drawText(texto, cx, cy + radio + 42, nombre)
        }
        val marca = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color(0x88FFFFFFL); textSize = 26f; textAlign = Paint.Align.RIGHT }
        c.drawText("Mi Once", ancho - 60f, alto - 60f, marca)

        val carpeta = File(ctx.cacheDir, "compartir").apply { mkdirs() }
        val f = File(carpeta, "alineacion.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        f
    } catch (_: Exception) {
        null
    }

    /** Reporte PDF de la temporada. */
    fun pdfTemporada(
        ctx: Context, uri: Uri, equipo: String, partidos: List<Partido>, tabla: List<FilaTabla>,
        goleadores: List<Pair<String, Int>>, caja: ResumenCaja
    ): Boolean = try {
        val doc = PdfDocument()
        val ancho = 595
        val alto = 842
        val margen = 40f
        var n = 1
        var pagina = doc.startPage(PdfDocument.PageInfo.Builder(ancho, alto, n).create())
        var canvas = pagina.canvas
        var y = margen
        val titulo = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; this.color = color(0xFF1D4ED8L) }
        val sub = Paint().apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD; this.color = color(0xFF111827L) }
        val normal = Paint().apply { textSize = 11f; this.color = color(0xFF374151L) }
        fun linea(t: String, p: Paint, salto: Float = 16f) {
            if (y + salto > alto - margen) {
                doc.finishPage(pagina); n++
                pagina = doc.startPage(PdfDocument.PageInfo.Builder(ancho, alto, n).create())
                canvas = pagina.canvas; y = margen
            }
            y += salto
            canvas.drawText(t, margen, y, p)
        }
        val r = registro(partidos)
        linea("$equipo · Reporte de temporada", titulo, 24f)
        linea("PJ ${r.pj}   G ${r.g}   E ${r.e}   P ${r.p}   GF ${r.gf}   GC ${r.gc}   Efectividad ${r.efectividad}%", normal, 22f)
        linea("Tabla de posiciones", sub, 26f)
        tabla.forEachIndexed { i, f ->
            val g = f.registro
            linea("${i + 1}. ${f.equipo.take(24)}   PJ ${g.pj}  G ${g.g}  E ${g.e}  P ${g.p}  DG ${g.dg}  Pts ${g.puntos}" + if (f.esNuestro) "  ◄" else "", normal)
        }
        linea("Goleadores", sub, 26f)
        if (goleadores.isEmpty()) linea("Sin goles registrados", normal)
        goleadores.forEachIndexed { i, (nom, g) -> linea("${i + 1}. $nom — $g goles", normal) }
        linea("Resultados", sub, 26f)
        partidos.filter { it.jugado }.sortedBy { it.fecha }.forEach { p ->
            linea("${Fmt.corta(p.fecha)}  ${p.tipo}${p.jornada?.let { " J$it" } ?: ""}  ${if (p.local) "vs" else "en"} ${p.rival}:  ${p.golesFavor}-${p.golesContra} (${p.resultado()})", normal)
        }
        linea("Caja del equipo", sub, 26f)
        linea("Ingresos ${Fmt.dinero(caja.ingresos)}   Gastos ${Fmt.dinero(caja.gastos)}   Saldo ${Fmt.dinero(caja.saldo)}", normal)
        doc.finishPage(pagina)
        ctx.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
        doc.close()
        true
    } catch (_: Exception) {
        false
    }
}
