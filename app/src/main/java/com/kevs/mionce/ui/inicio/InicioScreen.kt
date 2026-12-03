package com.kevs.mionce.ui.inicio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.mionce.Ajustes
import com.kevs.mionce.data.*
import com.kevs.mionce.ui.*
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.vm.OnceViewModel

@Composable
fun Escudo(ajustes: Ajustes, tamano: androidx.compose.ui.unit.Dp = 64.dp) {
    val bmp = rememberFoto(ajustes.escudo, 400)
    Box(
        Modifier.size(tamano).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Text(ajustes.equipo.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() },
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = (tamano.value * 0.32f).sp)
    }
}

@Composable
fun InicioScreen(vm: OnceViewModel, ajustes: Ajustes, onIr: (String) -> Unit) {
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val resultados by vm.resultados.collectAsStateWithLifecycle()
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    val movs by vm.caja.collectAsStateWithLifecycle()
    val cuotas by vm.cuotas.collectAsStateWithLifecycle()
    val pagos by vm.pagosCuota.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()

    val r = registro(partidos)
    val tabla = tablaPosiciones(ajustes.equipo, partidos, resultados, equipos)
    val pos = tabla.indexOfFirst { it.esNuestro } + 1
    val siguiente = partidos.filter { !it.jugado }.minWithOrNull(compareBy({ it.fecha }, { it.hora ?: 0 }))
    val ultimo = partidos.filter { it.jugado }.maxWithOrNull(compareBy({ it.fecha }, { it.hora ?: 0 }))
    val activos = jugadores.filter { it.activo }
    val susp = suspendidos(activos, partidos, eventos, ajustes.amarillas)
    val bajas = activos.filter { it.estado == "Lesionado" || it.estado == "No disponible" }
    val caja = resumenCaja(movs, partidos, asistencias, pagos)
    val porCobrar = activos.sumOf { deudaJugador(it, partidos, asistencias, cuotas, pagos, movs).total.coerceAtLeast(0.0) }
    val ids = partidos.filter { it.jugado }.map { it.id }.toSet()
    val goleador = eventos.filter { it.tipo == "Gol" && it.partidoId in ids }.mapNotNull { it.jugadorId }
        .groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (id, n) -> jugadores.find { it.id == id }?.let { j -> j to n } }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Mi Once", Fmt.larga(hoy)) {
            IconButton(onClick = { onIr("ajustes") }) { Icon(Icons.Outlined.Settings, "Ajustes") }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
            item {
                TarjetaHeroe("Temporada", ajustes.equipo) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Escudo(ajustes, 64.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (pos > 0 && tabla.size > 1) "${pos}º lugar en la liga" else "Liga", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${r.puntos} pts · efectividad ${r.efectividad}%", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                                racha(partidos).reversed().forEach { BolitaResultado(it, 22.dp) }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row {
                        DatoHeroe("PJ", r.pj.toString(), Modifier.weight(1f))
                        DatoHeroe("G", r.g.toString(), Modifier.weight(1f))
                        DatoHeroe("E", r.e.toString(), Modifier.weight(1f))
                        DatoHeroe("P", r.p.toString(), Modifier.weight(1f))
                        DatoHeroe("GF", r.gf.toString(), Modifier.weight(1f))
                        DatoHeroe("GC", r.gc.toString(), Modifier.weight(1f))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth()) {
                    AccionRapida("Partido", Icons.Outlined.Stadium, Modifier.weight(1f)) { onIr("partidos") }
                    AccionRapida("Plantilla", Icons.Outlined.Groups, Modifier.weight(1f)) { onIr("plantilla") }
                    AccionRapida("Tabla", Icons.Outlined.EmojiEvents, Modifier.weight(1f)) { onIr("liga") }
                    AccionRapida("Caja", Icons.Outlined.Payments, Modifier.weight(1f)) { onIr("caja") }
                }
            }
            item {
                Seccion("Próximo partido", accion = if (siguiente != null) "Abrir" else "Programar", onAccion = {
                    onIr(if (siguiente != null) "partido/${siguiente.id}" else "partidos")
                }) {
                    if (siguiente == null) Vacio("No hay partidos programados.")
                    else {
                        val dias = siguiente.fecha - hoy
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconoCirculo(Icons.Outlined.Event, tamano = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("vs ${siguiente.rival}", style = MaterialTheme.typography.titleMedium)
                                Text(listOfNotNull(fechaHora(siguiente.fecha, siguiente.hora), siguiente.cancha.ifBlank { null }, if (siguiente.local) "Local" else "Visitante").joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(when { dias == 0L -> "HOY"; dias > 0 -> "${dias}d"; else -> "—" }, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        val va = asistencias.count { it.partidoId == siguiente.id && it.convocatoria == "Va" }
                        Text("$va confirmados · arbitraje ${Fmt.dinero(siguiente.arbitraje)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            if (susp.isNotEmpty() || bajas.isNotEmpty()) item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Bajas para el próximo partido", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        susp.forEach { (id, motivo) ->
                            val j = jugadores.find { it.id == id }
                            if (j != null) Text("🟥 ${j.apodo.ifBlank { j.nombre }}: suspendido ($motivo)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        bajas.forEach { j ->
                            Text("🩹 ${j.apodo.ifBlank { j.nombre }}: ${j.estado.lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
            if (ultimo != null) item {
                Seccion("Último resultado", accion = "Ver", onAccion = { onIr("partido/${ultimo.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BolitaResultado(ultimo.resultado(), 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("vs ${ultimo.rival}", style = MaterialTheme.typography.titleMedium)
                            Text("${Fmt.corta(ultimo.fecha)} · ${ultimo.tipo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${ultimo.golesFavor} - ${ultimo.golesContra}", style = MaterialTheme.typography.headlineSmall)
                    }
                    val mvp = jugadores.find { it.id == ultimo.mvpId }
                    if (mvp != null) Text("⭐ Mejor jugador: ${mvp.apodo.ifBlank { mvp.nombre }}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
            item {
                Seccion("Figuras") {
                    if (goleador == null) Vacio("Registra los goles de cada partido para ver al goleador.")
                    goleador?.let { (j, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FotoJugador(j, 52.dp, borde = Color(0xFFFBBF24))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Goleador del equipo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(j.apodo.ifBlank { j.nombre }, style = MaterialTheme.typography.titleMedium)
                            }
                            Text("$n ⚽", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            item {
                Seccion("Caja del equipo", accion = "Ver", onAccion = { onIr("caja") }) {
                    Row {
                        Dato("Saldo", Fmt.dinero(caja.saldo), Modifier.weight(1f), if (caja.saldo >= 0) Tonos.ganado() else Tonos.perdido())
                        Dato("Por cobrar", Fmt.dinero(porCobrar), Modifier.weight(1f), if (porCobrar > 0) Tonos.perdido() else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}
