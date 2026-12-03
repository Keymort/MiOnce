package com.kevs.mionce.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kevs.mionce.data.*
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.ui.theme.mezclar
import kotlin.math.roundToInt

/** Dibuja una cancha de fútbol con franjas de pasto y líneas blancas. */
fun DrawScope.dibujarCancha() {
    val w = size.width
    val h = size.height
    val franjas = 10
    for (i in 0 until franjas) {
        drawRect(if (i % 2 == 0) Tonos.pasto else Tonos.pastoClaro, Offset(0f, h / franjas * i), Size(w, h / franjas + 1f))
    }
    val linea = Color.White.copy(alpha = 0.75f)
    val trazo = Stroke(width = 3f)
    val m = w * 0.04f
    drawRect(linea, Offset(m, m), Size(w - 2 * m, h - 2 * m), style = trazo)
    drawLine(linea, Offset(m, h / 2), Offset(w - m, h / 2), strokeWidth = 3f)
    drawCircle(linea, radius = w * 0.13f, center = Offset(w / 2, h / 2), style = trazo)
    drawCircle(linea, radius = 5f, center = Offset(w / 2, h / 2))
    val areaW = w * 0.56f
    val areaH = h * 0.15f
    val chicaW = w * 0.28f
    val chicaH = h * 0.06f
    drawRect(linea, Offset((w - areaW) / 2, m), Size(areaW, areaH), style = trazo)
    drawRect(linea, Offset((w - chicaW) / 2, m), Size(chicaW, chicaH), style = trazo)
    drawRect(linea, Offset((w - areaW) / 2, h - m - areaH), Size(areaW, areaH), style = trazo)
    drawRect(linea, Offset((w - chicaW) / 2, h - m - chicaH), Size(chicaW, chicaH), style = trazo)
    drawCircle(linea, radius = 5f, center = Offset(w / 2, m + areaH * 0.72f))
    drawCircle(linea, radius = 5f, center = Offset(w / 2, h - m - areaH * 0.72f))
}

/**
 * Cancha con la alineación. Si es editable: toca una posición para elegir jugador,
 * o arrastra un jugador encima de otra posición para intercambiarlos.
 */
@Composable
fun CanchaAlineacion(
    formacion: String,
    asignacion: Map<Int, Long>,
    jugadores: List<Jugador>,
    editable: Boolean,
    onTocar: (Int) -> Unit,
    onIntercambiar: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    suspendidos: Set<Long> = emptySet()
) {
    val puestos = Cat.puestos(formacion)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.7f)
            .clip(RoundedCornerShape(20.dp))
    ) {
        val densidad = LocalDensity.current
        val anchoPx = with(densidad) { maxWidth.toPx() }
        val altoPx = with(densidad) { maxHeight.toPx() }
        val fichaAncho = 70.dp
        val circulo = 42.dp
        val fichaAnchoPx = with(densidad) { fichaAncho.toPx() }
        val circuloPx = with(densidad) { circulo.toPx() }

        Canvas(Modifier.fillMaxSize()) { dibujarCancha() }

        puestos.forEachIndexed { i, p ->
            val jugador = asignacion[i]?.let { id -> jugadores.find { it.id == id } }
            var arrastre by remember(i, formacion) { mutableStateOf(Offset.Zero) }
            var arrastrando by remember(i, formacion) { mutableStateOf(false) }
            val cx = p.x * anchoPx
            val cy = p.y * altoPx
            Column(
                Modifier
                    .zIndex(if (arrastrando) 1f else 0f)
                    .offset { IntOffset((cx - fichaAnchoPx / 2 + arrastre.x).roundToInt(), (cy - circuloPx / 2 + arrastre.y).roundToInt()) }
                    .width(fichaAncho)
                    .pointerInput(i, formacion, editable, anchoPx, asignacion) {
                        if (!editable) return@pointerInput
                        detectDragGestures(
                            onDragStart = { arrastrando = true },
                            onDragEnd = {
                                val tx = cx + arrastre.x
                                val ty = cy + arrastre.y
                                val destino = puestos.indices.minByOrNull { k ->
                                    val dx = puestos[k].x * anchoPx - tx
                                    val dy = puestos[k].y * altoPx - ty
                                    dx * dx + dy * dy
                                } ?: i
                                arrastre = Offset.Zero
                                arrastrando = false
                                if (destino != i) onIntercambiar(i, destino)
                            },
                            onDragCancel = { arrastre = Offset.Zero; arrastrando = false }
                        ) { cambio, delta ->
                            cambio.consume()
                            arrastre += delta
                        }
                    }
                    .clickable(enabled = editable) { onTocar(i) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (jugador != null) {
                    FotoJugador(jugador, circulo, borde = if (jugador.id in suspendidos || jugador.estado != "Disponible") Tonos.roja else Color.White)
                } else {
                    Box(
                        Modifier.size(circulo).clip(CircleShape).background(Color.Black.copy(alpha = 0.25f))
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("+", color = Color.White, fontSize = 20.sp) }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    jugador?.let { it.apodo.ifBlank { it.nombre.substringBefore(" ") } } ?: p.rol,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/** Tarjeta de jugador estilo videojuego. */
@Composable
fun TarjetaFifa(j: Jugador, e: Estadisticas, calificacion: Int, modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.primary
    val dorado = Color(0xFFFBBF24)
    Column(
        modifier
            .width(240.dp)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 48.dp, bottomEnd = 48.dp))
            .background(Brush.verticalGradient(listOf(mezclar(base, Color.Black, 0.1f), Color(0xFF05070D))))
            .franjas()
            .border(2.dp, dorado.copy(alpha = 0.7f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 48.dp, bottomEnd = 48.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column {
                Text(calificacion.toString(), color = dorado, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(Cat.abreviatura[j.posicion] ?: j.posicion, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Text(j.numero?.let { "#$it" } ?: "", color = Color.White.copy(alpha = 0.8f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        FotoJugador(j, 110.dp, borde = dorado)
        Spacer(Modifier.height(10.dp))
        Text(j.apodo.ifBlank { j.nombre }.uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        HorizontalDivider(color = dorado.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
        Row(Modifier.fillMaxWidth()) {
            StatFifa("PJ", e.pj, Modifier.weight(1f))
            StatFifa("GOL", e.goles, Modifier.weight(1f))
            StatFifa("ASI", e.asistencias, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            StatFifa("MVP", e.mvps, Modifier.weight(1f))
            StatFifa("TA", e.amarillas, Modifier.weight(1f))
            StatFifa("TR", e.rojas, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatFifa(etiqueta: String, valor: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(valor.toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.width(4.dp))
        Text(etiqueta, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}
