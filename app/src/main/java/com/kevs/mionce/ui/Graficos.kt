package com.kevs.mionce.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.util.Fmt

/* Gráficas dibujadas con Canvas (sin librerías externas). */

data class Rebanada(val etiqueta: String, val valor: Double)

/** Gráfica de dona animada con texto al centro y leyenda. */
@Composable
fun Dona(
    datos: List<Rebanada>,
    centroTitulo: String,
    centroValor: String,
    modifier: Modifier = Modifier,
    tamano: Dp = 150.dp,
    maxLeyenda: Int = 6
) {
    val colores = Tonos.serie()
    val total = datos.sumOf { it.valor }.takeIf { it > 0 } ?: 1.0
    var iniciado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciado = true }
    val progreso by animateFloatAsState(if (iniciado) 1f else 0f, animationSpec = tween(900), label = "dona")
    val pista = MaterialTheme.colorScheme.surfaceVariant

    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(tamano), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val grosor = size.minDimension * 0.16f
                val lado = size.minDimension - grosor
                val esquina = Offset((size.width - lado) / 2, (size.height - lado) / 2)
                drawArc(pista, 0f, 360f, false, esquina, Size(lado, lado), style = Stroke(grosor))
                var inicio = -90f
                datos.forEachIndexed { i, r ->
                    val barrido = (r.valor / total * 360f).toFloat() * progreso
                    drawArc(
                        colores[i % colores.size], inicio, (barrido - 1.5f).coerceAtLeast(0.5f), false,
                        esquina, Size(lado, lado), style = Stroke(grosor, cap = StrokeCap.Butt)
                    )
                    inicio += barrido
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centroTitulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(centroValor, style = MaterialTheme.typography.titleSmall, maxLines = 1, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            datos.take(maxLeyenda).forEachIndexed { i, r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(colores[i % colores.size]))
                    Spacer(Modifier.width(8.dp))
                    Text(r.etiqueta, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${(r.valor / total * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (datos.size > maxLeyenda) {
                Text("+${datos.size - maxLeyenda} más", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Barras verticales agrupadas (por ejemplo ingresos vs gastos por mes). */
@Composable
fun BarrasDobles(
    etiquetas: List<String>,
    serieA: List<Double>,
    serieB: List<Double>,
    colorA: Color,
    colorB: Color,
    modifier: Modifier = Modifier,
    alto: Dp = 160.dp
) {
    val maximo = (serieA + serieB).maxOrNull()?.takeIf { it > 0 } ?: 1.0
    var iniciado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciado = true }
    val progreso by animateFloatAsState(if (iniciado) 1f else 0f, animationSpec = tween(800), label = "barras")
    val guia = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(alto)) {
            val n = etiquetas.size.coerceAtLeast(1)
            val grupo = size.width / n
            val ancho = grupo * 0.28f
            drawLine(guia, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
            for (i in 0 until n) {
                val x0 = i * grupo + grupo * 0.18f
                val ha = (serieA.getOrElse(i) { 0.0 } / maximo * size.height * progreso).toFloat()
                val hb = (serieB.getOrElse(i) { 0.0 } / maximo * size.height * progreso).toFloat()
                drawRoundRect(colorA, Offset(x0, size.height - ha), Size(ancho, ha), CornerRadius(8f, 8f))
                drawRoundRect(colorB, Offset(x0 + ancho + grupo * 0.08f, size.height - hb), Size(ancho, hb), CornerRadius(8f, 8f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            etiquetas.forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
    }
}

/** Línea con área sombreada (evolución del patrimonio o del valor del terreno). */
@Composable
fun Linea(
    valores: List<Double>,
    etiquetas: List<String>,
    modifier: Modifier = Modifier,
    alto: Dp = 140.dp,
    color: Color = MaterialTheme.colorScheme.primary
) {
    if (valores.size < 2) {
        Vacio("Se necesitan al menos dos registros para la gráfica.")
        return
    }
    var iniciado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciado = true }
    val progreso by animateFloatAsState(if (iniciado) 1f else 0f, animationSpec = tween(900), label = "linea")
    val minimo = valores.min()
    val maximo = valores.max()
    val rango = (maximo - minimo).takeIf { it > 0 } ?: 1.0
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(alto)) {
            val paso = size.width / (valores.size - 1)
            val puntos = valores.mapIndexed { i, v ->
                val y = size.height - ((v - minimo) / rango * size.height * 0.8 + size.height * 0.1).toFloat() * progreso
                Offset(i * paso, y)
            }
            val area = Path().apply {
                moveTo(0f, size.height)
                puntos.forEach { lineTo(it.x, it.y) }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(area, color.copy(alpha = 0.15f))
            val linea = Path().apply {
                puntos.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
            }
            drawPath(linea, color, style = Stroke(width = 5f, cap = StrokeCap.Round))
            puntos.forEach { drawCircle(color, radius = 7f, center = it) }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(etiquetas.firstOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Máx. ${Fmt.compacto(maximo)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(etiquetas.lastOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
