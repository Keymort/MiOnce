package com.kevs.mionce.ui.liga

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.mionce.Ajustes
import com.kevs.mionce.data.*
import com.kevs.mionce.ui.*
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.vm.OnceViewModel

@Composable
fun LigaScreen(vm: OnceViewModel, ajustes: Ajustes) {
    var pestana by rememberSaveable { mutableStateOf("Tabla") }
    Column(Modifier.fillMaxSize()) {
        Encabezado("Liga", ajustes.equipo)
        Pestanas(listOf("Tabla", "Resultados", "Estadísticas"), pestana) { pestana = it }
        when (pestana) {
            "Tabla" -> Tabla(vm, ajustes)
            "Resultados" -> Resultados(vm, ajustes)
            else -> Estadisticas(vm, ajustes)
        }
    }
}

@Composable
private fun Tabla(vm: OnceViewModel, ajustes: Ajustes) {
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val resultados by vm.resultados.collectAsStateWithLifecycle()
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    var gestionar by remember { mutableStateOf(false) }
    val tabla = tablaPosiciones(ajustes.equipo, partidos, resultados, equipos)
    val pos = tabla.indexOfFirst { it.esNuestro } + 1
    val nuestro = tabla.firstOrNull { it.esNuestro }?.registro

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            TarjetaHeroe("Posición en la liga", if (pos > 0) "${pos}º de ${tabla.size}" else "—", subtitulo = nuestro?.let { "${it.puntos} puntos · efectividad ${it.efectividad}%" }) {
                Spacer(Modifier.height(12.dp))
                if (nuestro != null) Row {
                    DatoHeroe("PJ", nuestro.pj.toString(), Modifier.weight(1f))
                    DatoHeroe("G", nuestro.g.toString(), Modifier.weight(1f))
                    DatoHeroe("E", nuestro.e.toString(), Modifier.weight(1f))
                    DatoHeroe("P", nuestro.p.toString(), Modifier.weight(1f))
                    DatoHeroe("DG", (if (nuestro.dg > 0) "+" else "") + nuestro.dg, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(onClick = { gestionar = true }) { Text("Equipos de la liga (${equipos.size})") }
            }
        }
        item {
            Seccion("Tabla de posiciones") {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Encab("#", 24); Text("Equipo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Encab("PJ"); Encab("G"); Encab("E"); Encab("P"); Encab("DG"); Encab("PTS", 36)
                }
                tabla.forEachIndexed { i, f ->
                    val r = f.registro
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .then(if (f.esNuestro) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)) else Modifier)
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Celda("${i + 1}", 24, negrita = true)
                        Text(f.equipo, style = MaterialTheme.typography.bodyMedium, fontWeight = if (f.esNuestro) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Celda("${r.pj}"); Celda("${r.g}"); Celda("${r.e}"); Celda("${r.p}"); Celda((if (r.dg > 0) "+" else "") + r.dg); Celda("${r.puntos}", 36, negrita = true)
                    }
                }
                if (tabla.size <= 1) Vacio("Agrega los equipos de la liga y captura los resultados de cada jornada.")
            }
        }
        item {
            Text("Tus partidos de Liga marcados como jugados cuentan solos. Los demás resultados se capturan en Resultados.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    if (gestionar) {
        var nuevo by remember { mutableStateOf("") }
        var renombrar by remember { mutableStateOf<EquipoLiga?>(null) }
        AlertDialog(
            onDismissRequest = { gestionar = false },
            title = { Text("Equipos de la liga") },
            text = {
                Column(Modifier.heightIn(max = 460.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Campo(nuevo, { nuevo = it }, "Nuevo equipo", Modifier.weight(1f))
                        IconButton(enabled = nuevo.isNotBlank(), onClick = { vm.guardar(EquipoLiga(nombre = nuevo.trim())); nuevo = "" }) { Icon(Icons.Filled.Add, "Agregar") }
                    }
                    LazyColumn {
                        items(equipos, key = { it.id }) { e ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(e.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                IconButton(onClick = { renombrar = e }) { Icon(Icons.Filled.Edit, "Editar", Modifier.size(18.dp)) }
                            }
                        }
                    }
                    Text("Tu equipo (${ajustes.equipo}) ya está incluido automáticamente.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { gestionar = false }) { Text("Listo") } }
        )
        renombrar?.let { e ->
            var nombre by remember(e) { mutableStateOf(e.nombre) }
            FormularioDialogo(
                titulo = "Equipo", onDismiss = { renombrar = null }, puedeGuardar = nombre.isNotBlank(),
                onGuardar = { vm.guardar(e.copy(nombre = nombre.trim())); renombrar = null },
                onBorrar = { vm.borrar(e); renombrar = null }
            ) {
                Campo(nombre, { nombre = it }, "Nombre")
                Text("Si cambias el nombre, los resultados ya capturados conservan el nombre anterior.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RowScope.Encab(t: String, ancho: Int = 28) {
    Text(t, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(ancho.dp))
}

@Composable
private fun RowScope.Celda(t: String, ancho: Int = 28, negrita: Boolean = false) {
    Text(t, style = MaterialTheme.typography.bodyMedium, fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center, modifier = Modifier.width(ancho.dp))
}

@Composable
private fun Resultados(vm: OnceViewModel, ajustes: Ajustes) {
    val resultados by vm.resultados.collectAsStateWithLifecycle()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    var editando by remember { mutableStateOf<ResultadoLiga?>(null) }
    val nuestros = partidos.filter { it.jugado && it.tipo == "Liga" }

    data class Fila(val jornada: Int?, val fecha: Long, val local: String, val visitante: String, val gl: Int, val gv: Int, val res: ResultadoLiga?)
    val filas = (resultados.map { Fila(it.jornada, it.fecha, it.local, it.visitante, it.golesLocal, it.golesVisitante, it) } +
        nuestros.map { p ->
            if (p.local) Fila(p.jornada, p.fecha, ajustes.equipo, p.rival, p.golesFavor, p.golesContra, null)
            else Fila(p.jornada, p.fecha, p.rival, ajustes.equipo, p.golesContra, p.golesFavor, null)
        }).sortedWith(compareByDescending<Fila> { it.jornada ?: 0 }.thenByDescending { it.fecha })

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            OutlinedButton(onClick = {
                editando = ResultadoLiga(jornada = (filas.mapNotNull { it.jornada }.maxOrNull() ?: 1), fecha = Fmt.hoy(), local = "", visitante = "", golesLocal = 0, golesVisitante = 0)
            }, modifier = Modifier.fillMaxWidth()) { Text("+ Capturar resultado de otros equipos") }
        }
        if (filas.isEmpty()) item { Vacio("Aún no hay resultados de liga.") }
        filas.groupBy { it.jornada }.forEach { (jornada, lista) ->
            item(key = "j$jornada") {
                Seccion(jornada?.let { "Jornada $it" } ?: "Sin jornada") {
                    lista.forEach { f ->
                        val nuestro = f.res == null
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .then(if (!nuestro) Modifier.clickable { editando = f.res } else Modifier)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(f.local, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f),
                                fontWeight = if (f.local == ajustes.equipo) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${f.gl} - ${f.gv}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp))
                            Text(f.visitante, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                                fontWeight = if (f.visitante == ajustes.equipo) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    editando?.let { r ->
        var jornada by remember(r) { mutableStateOf(r.jornada?.toString() ?: "") }
        var fecha by remember(r) { mutableStateOf<Long?>(r.fecha) }
        var local by remember(r) { mutableStateOf(r.local) }
        var visitante by remember(r) { mutableStateOf(r.visitante) }
        var gl by remember(r) { mutableStateOf(r.golesLocal.toString()) }
        var gv by remember(r) { mutableStateOf(r.golesVisitante.toString()) }
        val nombres = equipos.map { it.nombre }
        FormularioDialogo(
            titulo = if (r.id == 0L) "Resultado de la jornada" else "Editar resultado",
            onDismiss = { editando = null },
            puedeGuardar = local.isNotBlank() && visitante.isNotBlank() && local != visitante,
            onGuardar = {
                vm.guardar(r.copy(jornada = jornada.toIntOrNull(), fecha = fecha ?: Fmt.hoy(), local = local.trim(), visitante = visitante.trim(),
                    golesLocal = gl.toIntOrNull() ?: 0, golesVisitante = gv.toIntOrNull() ?: 0))
                editando = null
            },
            onBorrar = if (r.id != 0L) ({ vm.borrar(r); editando = null }) else null
        ) {
            Campo(jornada, { v -> jornada = v.filter { it.isDigit() }.take(3) }, "Jornada", numerico = true)
            CampoFecha("Fecha", fecha, { fecha = it })
            if (nombres.isEmpty()) Text("Primero agrega los equipos de la liga en la pestaña Tabla.", color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
            Selector("Local", nombres, local.ifBlank { nombres.firstOrNull() ?: "" }, { it.ifBlank { "Elegir" } }, { local = it })
            Selector("Visitante", nombres, visitante.ifBlank { nombres.getOrNull(1) ?: "" }, { it.ifBlank { "Elegir" } }, { visitante = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(gl, { v -> gl = v.filter { it.isDigit() }.take(2) }, "Goles local", Modifier.weight(1f), numerico = true)
                Campo(gv, { v -> gv = v.filter { it.isDigit() }.take(2) }, "Goles visitante", Modifier.weight(1f), numerico = true)
            }
        }
        LaunchedEffect(r) {
            if (local.isBlank()) local = nombres.firstOrNull() ?: ""
            if (visitante.isBlank()) visitante = nombres.getOrNull(1) ?: ""
        }
    }
}

@Composable
private fun Estadisticas(vm: OnceViewModel, ajustes: Ajustes) {
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    var tipo by rememberSaveable { mutableStateOf("Todos") }
    var rival by rememberSaveable { mutableStateOf("") }
    val filtrados = partidos.filter { tipo == "Todos" || it.tipo == tipo }
    val ids = filtrados.filter { it.jugado }.map { it.id }.toSet()
    val ev = eventos.filter { it.partidoId in ids }
    val r = registro(filtrados)
    val jugados = filtrados.filter { it.jugado }.sortedBy { it.fecha }
    val porId = jugadores.associateBy { it.id }
    fun top(f: (EventoPartido) -> Long?): List<Pair<Jugador, Int>> =
        ev.mapNotNull(f).groupingBy { it }.eachCount().mapNotNull { (id, n) -> porId[id]?.let { it to n } }.sortedByDescending { it.second }.take(5)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item { ChipsSelector(listOf("Todos") + Cat.tiposPartido, tipo, { tipo = it }) }
        item {
            Seccion("Resultados") {
                if (r.pj == 0) Vacio("Sin partidos jugados.")
                else {
                    Dona(
                        listOf(Rebanada("Ganados", r.g.toDouble()), Rebanada("Empatados", r.e.toDouble()), Rebanada("Perdidos", r.p.toDouble())).filter { it.valor > 0 },
                        "Efectividad", "${r.efectividad}%", tamano = 130.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Dato("Goles a favor", r.gf.toString(), Modifier.weight(1f), Tonos.ganado())
                        Dato("En contra", r.gc.toString(), Modifier.weight(1f), Tonos.perdido())
                        Dato("Promedio", String.format(java.util.Locale.US, "%.1f", r.gf.toDouble() / r.pj), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Racha", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                        racha(filtrados).reversed().forEach { BolitaResultado(it) }
                    }
                }
            }
        }
        if (jugados.size >= 2) item {
            Seccion("Goles por partido") {
                BarrasDobles(
                    jugados.takeLast(8).map { it.rival.take(4) },
                    jugados.takeLast(8).map { it.golesFavor.toDouble() },
                    jugados.takeLast(8).map { it.golesContra.toDouble() },
                    Tonos.ganado(), Tonos.perdido()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Leyenda("A favor", Tonos.ganado()); Leyenda("En contra", Tonos.perdido()) }
            }
        }
        item {
            Seccion("Goleadores") {
                val g = top { if (it.tipo == "Gol") it.jugadorId else null }
                if (g.isEmpty()) Vacio("Sin goles registrados.")
                g.forEachIndexed { i, (j, n) -> FilaTop(i + 1, j, "$n ⚽") }
            }
        }
        item {
            Seccion("Asistencias") {
                val a = top { if (it.tipo == "Gol") it.asistenteId else null }
                if (a.isEmpty()) Vacio("Sin asistencias registradas.")
                a.forEachIndexed { i, (j, n) -> FilaTop(i + 1, j, "$n 🅰") }
            }
        }
        item {
            Seccion("Tarjetas") {
                val am = top { if (it.tipo == "Amarilla") it.jugadorId else null }
                val ro = top { if (it.tipo == "Roja") it.jugadorId else null }
                if (am.isEmpty() && ro.isEmpty()) Vacio("Equipo limpio, sin tarjetas. 👏")
                am.forEachIndexed { i, (j, n) -> FilaTop(i + 1, j, "$n 🟨") }
                ro.forEach { (j, n) -> FilaTop(null, j, "$n 🟥") }
            }
        }
        item {
            Seccion("Más partidos jugados") {
                jugadores.filter { it.activo }.map { j -> j to asistencias.count { it.jugadorId == j.id && it.asistio && it.partidoId in ids } }
                    .sortedByDescending { it.second }.take(5).forEachIndexed { i, (j, n) -> FilaTop(i + 1, j, "$n PJ") }
            }
        }
        val rivales = filtrados.filter { it.jugado }.map { it.rival }.distinct().sorted()
        if (rivales.isNotEmpty()) item {
            val elegido = rival.ifBlank { rivales.first() }
            val vs = filtrados.filter { it.jugado && it.rival == elegido }
            val rv = registro(vs)
            Seccion("Historial contra un rival") {
                Selector("Rival", rivales, elegido, { it }, { rival = it })
                Spacer(Modifier.height(8.dp))
                Text("G ${rv.g} · E ${rv.e} · P ${rv.p}   (${rv.gf}-${rv.gc})", style = MaterialTheme.typography.titleSmall)
                vs.sortedByDescending { it.fecha }.forEach { p ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        BolitaResultado(p.resultado(), 22.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("${Fmt.corta(p.fecha)} · ${p.golesFavor}-${p.golesContra} · ${p.tipo}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun FilaTop(pos: Int?, j: Jugador, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(pos?.toString() ?: "", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(22.dp))
        FotoJugador(j, 32.dp)
        Spacer(Modifier.width(10.dp))
        Text(j.apodo.ifBlank { j.nombre }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleSmall)
    }
}
