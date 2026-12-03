package com.kevs.mionce.ui.partidos

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.mionce.Ajustes
import com.kevs.mionce.data.*
import com.kevs.mionce.ui.*
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.util.Compartir
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.vm.OnceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PartidoScreen(id: Long, vm: OnceViewModel, ajustes: Ajustes, onBack: () -> Unit) {
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    var pestana by rememberSaveable { mutableStateOf("Resumen") }
    var editar by remember { mutableStateOf(false) }
    val p = partidos.find { it.id == id }
    if (p == null) {
        Column(Modifier.fillMaxSize()) {
            Encabezado("Partido", onBack = onBack)
            Box(Modifier.padding(20.dp)) { Vacio("Este partido ya no existe.") }
        }
        return
    }
    val asist = asistencias.filter { it.partidoId == p.id }
    val ev = eventos.filter { it.partidoId == p.id }
    val plantilla = jugadores.filter { j -> j.activo || asist.any { it.jugadorId == j.id } }
    val susp = suspendidos(jugadores, partidos.filter { it.id != p.id || p.jugado }, eventos, ajustes.amarillas).keys

    Column(Modifier.fillMaxSize()) {
        Encabezado("vs ${p.rival}", "${p.tipo}${p.jornada?.let { " · Jornada $it" } ?: ""} · ${fechaHora(p.fecha, p.hora)}", onBack = onBack) {
            IconButton(onClick = { editar = true }) { Icon(Icons.Filled.Edit, "Editar") }
        }
        Pestanas(listOf("Resumen", "Alineación", "En vivo", "Arbitraje"), pestana) { pestana = it }
        when (pestana) {
            "Resumen" -> Resumen(vm, ajustes, p, plantilla, asist, ev)
            "Alineación" -> Alineacion(vm, ajustes, p, plantilla, partidos, asist, susp)
            "En vivo" -> EnVivo(vm, ajustes, p, plantilla, asist, ev)
            else -> Arbitraje(vm, ajustes, p, plantilla, asist)
        }
    }
    if (editar) PartidoDialogo(p, equipos, { vm.guardar(it) }, { vm.borrar(it); onBack() }, { editar = false },
        onNuevoEquipo = { vm.guardar(EquipoLiga(nombre = it)) })
}

private fun nombreCorto(j: Jugador?): String = j?.let { it.apodo.ifBlank { it.nombre } } ?: "—"

// ============================ RESUMEN ============================

@Composable
private fun Resumen(vm: OnceViewModel, ajustes: Ajustes, p: Partido, plantilla: List<Jugador>, asist: List<Asistencia>, ev: List<EventoPartido>) {
    val ctx = LocalContext.current
    var votar by remember { mutableStateOf(false) }
    val porId = plantilla.associateBy { it.id }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            TarjetaHeroe(
                if (p.jugado) when (p.resultado()) { "G" -> "¡Victoria!"; "E" -> "Empate"; else -> "Derrota" } else "Por jugar",
                if (p.local) "Local" else "Visitante",
                subtitulo = p.cancha.ifBlank { null }
            ) {
                Spacer(Modifier.height(12.dp))
                Marcador(ajustes.equipo, p.rival, if (p.jugado || ev.isNotEmpty()) p.golesFavor else null, if (p.jugado || ev.isNotEmpty()) p.golesContra else null, p.local)
                if (!p.jugado) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { vm.guardar(p.copy(jugado = true)); ajustes.pausar(p.id) }) { Text("Marcar como jugado") }
                }
            }
        }
        item {
            val goles = ev.filter { it.tipo == "Gol" }
            Seccion("Goles y tarjetas") {
                if (ev.isEmpty()) Vacio("Registra los goles y tarjetas en la pestaña En vivo (también después del partido).")
                goles.forEach { g ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("⚽", fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(nombreCorto(porId[g.jugadorId]) + (g.asistenteId?.let { " (asist. ${nombreCorto(porId[it])})" } ?: ""), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        g.minuto?.let { Text("$it'", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                ev.filter { it.tipo == "Amarilla" || it.tipo == "Roja" }.forEach { t ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        TarjetaColor(if (t.tipo == "Roja") Tonos.roja else Tonos.amarilla)
                        Spacer(Modifier.width(12.dp))
                        Text(nombreCorto(porId[t.jugadorId]), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        t.minuto?.let { Text("$it'", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                val rivales = ev.count { it.tipo == "Gol rival" }
                if (rivales > 0) Text("Goles del rival: $rivales", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            val mvp = porId[p.mvpId]
            Seccion("Mejor jugador del partido", accion = if (p.jugado) "Votar" else null, onAccion = { votar = true }) {
                if (mvp != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FotoJugador(mvp, 52.dp, borde = Color(0xFFFBBF24))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("⭐ ${nombreCorto(mvp)}", style = MaterialTheme.typography.titleMedium)
                            val votos = leerVotos(p.votos)[mvp.id]
                            if (votos != null) Text("$votos votos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else Vacio(if (p.jugado) "Toca \"Votar\" y registra los votos del equipo." else "Disponible al terminar el partido.")
            }
        }
        item {
            val va = asist.filter { it.convocatoria == "Va" }.mapNotNull { porId[it.jugadorId] }
            val duda = asist.filter { it.convocatoria == "Duda" }.mapNotNull { porId[it.jugadorId] }
            val noVa = asist.filter { it.convocatoria == "No va" }.mapNotNull { porId[it.jugadorId] }
            val sin = plantilla.filter { j -> j.activo && asist.none { it.jugadorId == j.id && it.convocatoria != "Sin respuesta" } }
            Seccion("Convocatoria", accion = "Compartir", onAccion = {
                Compartir.texto(ctx, buildString {
                    append("⚽ *${ajustes.equipo}* vs *${p.rival}*\n")
                    append("📅 ${Fmt.larga(p.fecha)}${p.hora?.let { " · " + Fmt.hora(it) } ?: ""}\n")
                    if (p.cancha.isNotBlank()) append("📍 ${p.cancha}\n")
                    append("\n✅ Confirmados (${va.size}): ${va.joinToString { nombreCorto(it) }.ifBlank { "—" }}\n")
                    append("❓ Duda (${duda.size}): ${duda.joinToString { nombreCorto(it) }.ifBlank { "—" }}\n")
                    append("❌ No van (${noVa.size}): ${noVa.joinToString { nombreCorto(it) }.ifBlank { "—" }}\n")
                    append("⏳ Sin responder: ${sin.joinToString { nombreCorto(it) }.ifBlank { "—" }}\n")
                    if (p.arbitraje > 0) append("\n💰 Arbitraje: ${Fmt.dinero(p.arbitraje)}")
                })
            }) {
                Row {
                    Dato("Van", va.size.toString(), Modifier.weight(1f), Tonos.ganado())
                    Dato("Duda", duda.size.toString(), Modifier.weight(1f), Tonos.empate())
                    Dato("No van", noVa.size.toString(), Modifier.weight(1f), Tonos.perdido())
                    Dato("Sin resp.", sin.size.toString(), Modifier.weight(1f))
                }
                Text("Marca quién va en la pestaña Arbitraje.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (p.notas.isNotBlank()) item { Seccion("Notas") { Text(p.notas, style = MaterialTheme.typography.bodyMedium) } }
        item { Spacer(Modifier.height(40.dp)) }
    }

    if (votar) {
        var votos by remember { mutableStateOf(leerVotos(p.votos)) }
        val candidatos = plantilla.filter { j -> asist.any { it.jugadorId == j.id && it.asistio } }.ifEmpty { plantilla.filter { it.activo } }
        FormularioDialogo(
            titulo = "Votación: mejor jugador",
            onDismiss = { votar = false },
            onGuardar = {
                val ganador = votos.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
                vm.guardar(p.copy(votos = escribirVotos(votos), mvpId = ganador ?: p.mvpId))
                votar = false
            }
        ) {
            Text("Toca + por cada voto. Gana el que tenga más.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            candidatos.forEach { j ->
                val n = votos[j.id] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoJugador(j, 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(nombreCorto(j), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { votos = votos + (j.id to (n - 1).coerceAtLeast(0)) }) { Text("−", fontSize = 20.sp) }
                    Text(n.toString(), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { votos = votos + (j.id to n + 1) }) { Text("+", fontSize = 20.sp) }
                }
            }
        }
    }
}

// ============================ ALINEACIÓN ============================

@Composable
private fun Alineacion(vm: OnceViewModel, ajustes: Ajustes, p: Partido, plantilla: List<Jugador>, partidos: List<Partido>, asist: List<Asistencia>, susp: Set<Long>) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var puesto by remember { mutableStateOf<Int?>(null) }
    val asignacion = leerAlineacion(p.alineacion)
    val colorPrincipal = MaterialTheme.colorScheme.primary.toArgb()
    val enCancha = asignacion.values.toSet()
    val banca = plantilla.filter { j -> j.id !in enCancha && asist.any { it.jugadorId == j.id && (it.asistio || it.convocatoria == "Va") } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            ChipsSelector(Cat.formaciones.keys.toList(), p.formacion, { f ->
                val cupos = Cat.puestos(f).size
                vm.guardar(p.copy(formacion = f, alineacion = escribirAlineacion(asignacion.filterKeys { it < cupos })))
            })
        }
        item {
            CanchaAlineacion(
                formacion = p.formacion, asignacion = asignacion, jugadores = plantilla, editable = true,
                onTocar = { puesto = it },
                onIntercambiar = { a, b ->
                    val m = asignacion.toMutableMap()
                    val ja = m[a]; val jb = m[b]
                    if (jb != null) m[a] = jb else m.remove(a)
                    if (ja != null) m[b] = ja else m.remove(b)
                    vm.guardar(p.copy(alineacion = escribirAlineacion(m)))
                },
                suspendidos = susp
            )
            Text("Toca una posición para elegir jugador o arrastra a un jugador sobre otro para intercambiarlos.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val anterior = partidos.filter { it.id != p.id && it.alineacion.isNotBlank() }.maxByOrNull { it.fecha }
                    if (anterior != null) vm.guardar(p.copy(formacion = anterior.formacion, alineacion = anterior.alineacion))
                    else Toast.makeText(ctx, "No hay alineaciones anteriores", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f)) { Text("Copiar anterior") }
                OutlinedButton(onClick = { vm.guardar(p.copy(alineacion = "")) }, modifier = Modifier.weight(1f)) { Text("Limpiar") }
            }
        }
        item {
            Button(onClick = {
                scope.launch {
                    val f = withContext(Dispatchers.IO) { Compartir.imagenAlineacion(ctx, ajustes.equipo, p, plantilla, colorPrincipal) }
                    if (f != null) Compartir.archivo(ctx, f, "image/png") else Toast.makeText(ctx, "No se pudo crear la imagen", Toast.LENGTH_SHORT).show()
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Compartir alineación por WhatsApp")
            }
        }
        item {
            Seccion("Banca (${banca.size})") {
                if (banca.isEmpty()) Vacio("Aquí aparecen los convocados que no están en el once.")
                banca.forEach { j ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        FotoJugador(j, 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("${j.numero?.let { "#$it " } ?: ""}${nombreCorto(j)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(j.posicion, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }

    puesto?.let { idx ->
        val rol = Cat.puestos(p.formacion).getOrNull(idx)?.rol ?: ""
        AlertDialog(
            onDismissRequest = { puesto = null },
            title = { Text("Posición: $rol") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(plantilla.filter { it.activo }.sortedWith(compareBy({ it.id in enCancha }, { Cat.posiciones.indexOf(it.posicion) })), key = { it.id }) { j ->
                        val ocupado = j.id in enCancha
                        val alerta = when {
                            j.id in susp -> "Suspendido"
                            j.estado != "Disponible" -> j.estado
                            ocupado -> "Ya está en la cancha"
                            else -> null
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                val m = asignacion.toMutableMap()
                                m.entries.removeAll { it.value == j.id }
                                m[idx] = j.id
                                vm.guardar(p.copy(alineacion = escribirAlineacion(m)))
                                puesto = null
                            }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FotoJugador(j, 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${j.numero?.let { "#$it " } ?: ""}${j.nombre}", style = MaterialTheme.typography.bodyMedium)
                                Text(j.posicion + (alerta?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodySmall,
                                    color = if (alerta != null && !ocupado) Tonos.perdido() else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { puesto = null }) { Text("Cerrar") } },
            dismissButton = {
                if (asignacion[idx] != null) TextButton(onClick = {
                    vm.guardar(p.copy(alineacion = escribirAlineacion(asignacion - idx))); puesto = null
                }) { Text("Dejar vacío") }
            }
        )
    }
}

// ============================ EN VIVO ============================

@Composable
private fun EnVivo(vm: OnceViewModel, ajustes: Ajustes, p: Partido, plantilla: List<Jugador>, asist: List<Asistencia>, ev: List<EventoPartido>) {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val corriendo = ajustes.corriendo(p.id)
    LaunchedEffect(corriendo) {
        while (corriendo) { ahora = System.currentTimeMillis(); delay(1000) }
    }
    val ms = ajustes.transcurrido(p.id, ahora)
    val minuto = (ms / 60_000).toInt() + 1
    var registrar by remember { mutableStateOf<String?>(null) }
    var terminar by remember { mutableStateOf(false) }
    val porId = plantilla.associateBy { it.id }
    val enJuego = plantilla.filter { j -> asist.any { it.jugadorId == j.id && it.asistio } || j.id in leerAlineacion(p.alineacion).values }
        .ifEmpty { plantilla.filter { it.activo } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            TarjetaHeroe(if (p.jugado) "Partido terminado" else if (corriendo) "En juego" else "Cronómetro",
                String.format(java.util.Locale.US, "%02d:%02d", ms / 60_000, (ms / 1000) % 60)) {
                Spacer(Modifier.height(10.dp))
                Marcador(ajustes.equipo, p.rival, p.golesFavor, p.golesContra, p.local)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { if (corriendo) ajustes.pausar(p.id) else ajustes.iniciar(p.id); ahora = System.currentTimeMillis() }) {
                        Text(if (corriendo) "Pausar" else if (ms > 0) "Reanudar" else "Iniciar")
                    }
                    FilledTonalButton(onClick = { ajustes.reiniciar(p.id, 45); ahora = System.currentTimeMillis() }) { Text("2º tiempo") }
                    FilledTonalButton(onClick = { ajustes.reiniciar(p.id, 0); ahora = System.currentTimeMillis() }) { Text("Reiniciar") }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonEvento("Gol nuestro", "⚽", Tonos.ganado(), Modifier.weight(1f)) { registrar = "Gol" }
                BotonEvento("Gol rival", "🥅", Tonos.perdido(), Modifier.weight(1f)) { registrar = "Gol rival" }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonEvento("Amarilla", "🟨", Tonos.amarilla, Modifier.weight(1f)) { registrar = "Amarilla" }
                BotonEvento("Roja", "🟥", Tonos.roja, Modifier.weight(1f)) { registrar = "Roja" }
                BotonEvento("Cambio", "🔄", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { registrar = "Cambio" }
            }
        }
        item {
            Seccion("Minuto a minuto") {
                if (ev.isEmpty()) Vacio("Aquí aparecerá cada gol, tarjeta y cambio.")
                ev.sortedByDescending { it.minuto ?: 0 }.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(e.minuto?.let { "$it'" } ?: "—", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(40.dp))
                        Text(
                            when (e.tipo) {
                                "Gol" -> "⚽ Gol de ${nombreCorto(porId[e.jugadorId])}" + (e.asistenteId?.let { " · asist. ${nombreCorto(porId[it])}" } ?: "")
                                "Gol rival" -> "🥅 Gol de ${p.rival}"
                                "Amarilla" -> "🟨 ${nombreCorto(porId[e.jugadorId])}"
                                "Roja" -> "🟥 ${nombreCorto(porId[e.jugadorId])}"
                                else -> "🔄 Sale ${nombreCorto(porId[e.jugadorId])} · entra ${nombreCorto(porId[e.entraId])}"
                            },
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.quitarEvento(e) }) { Icon(Icons.Filled.Close, "Quitar", Modifier.size(18.dp)) }
                    }
                }
            }
        }
        if (!p.jugado) item {
            Button(onClick = { terminar = true }, modifier = Modifier.fillMaxWidth()) { Text("Terminar partido") }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }

    registrar?.let { tipo ->
        if (tipo == "Gol rival") {
            LaunchedEffect(Unit) {
                vm.agregarEvento(EventoPartido(partidoId = p.id, minuto = if (ms > 0) minuto else null, tipo = "Gol rival"))
                registrar = null
            }
        } else {
            EventoDialogo(tipo, enJuego, if (ms > 0) minuto else null, { e -> vm.agregarEvento(e.copy(partidoId = p.id)) }, { registrar = null })
        }
    }
    if (terminar) {
        Confirmar(
            titulo = "Terminar partido",
            texto = "Resultado final: ${p.golesFavor} - ${p.golesContra}. Después podrás votar por el mejor jugador.",
            textoConfirmar = "Terminar",
            onConfirmar = { ajustes.pausar(p.id); vm.guardar(p.copy(jugado = true)); terminar = false },
            onDismiss = { terminar = false }
        )
    }
}

@Composable
private fun BotonEvento(texto: String, emoji: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.16f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 26.sp)
            Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EventoDialogo(tipo: String, jugadores: List<Jugador>, minutoInicial: Int?, onGuardar: (EventoPartido) -> Unit, onDismiss: () -> Unit) {
    var jugador by remember { mutableStateOf<Jugador?>(null) }
    var otro by remember { mutableStateOf<Jugador?>(null) }
    var minuto by remember { mutableStateOf(minutoInicial?.toString() ?: "") }
    FormularioDialogo(
        titulo = when (tipo) { "Gol" -> "⚽ Gol"; "Amarilla" -> "🟨 Tarjeta amarilla"; "Roja" -> "🟥 Tarjeta roja"; else -> "🔄 Cambio" },
        onDismiss = onDismiss,
        puedeGuardar = jugador != null && (tipo != "Cambio" || otro != null),
        onGuardar = {
            onGuardar(EventoPartido(
                partidoId = 0, minuto = minuto.toIntOrNull(), tipo = tipo, jugadorId = jugador?.id,
                asistenteId = if (tipo == "Gol") otro?.id else null, entraId = if (tipo == "Cambio") otro?.id else null
            ))
            onDismiss()
        }
    ) {
        Selector(
            when (tipo) { "Gol" -> "¿Quién anotó?"; "Cambio" -> "Sale"; else -> "Jugador" },
            listOf<Jugador?>(null) + jugadores, jugador, { it?.let { j -> (j.numero?.let { "#$it " } ?: "") + j.nombre } ?: "Elegir" }, { jugador = it }
        )
        if (tipo == "Gol" || tipo == "Cambio") {
            Selector(
                if (tipo == "Gol") "Asistencia (opcional)" else "Entra",
                listOf<Jugador?>(null) + jugadores.filter { it.id != jugador?.id }, otro,
                { it?.let { j -> (j.numero?.let { "#$it " } ?: "") + j.nombre } ?: if (tipo == "Gol") "Sin asistencia" else "Elegir" }, { otro = it }
            )
        }
        Campo(minuto, { v -> minuto = v.filter { it.isDigit() }.take(3) }, "Minuto (opcional)", numerico = true)
    }
}

// ============================ ARBITRAJE Y ASISTENCIA ============================

@Composable
private fun Arbitraje(vm: OnceViewModel, ajustes: Ajustes, p: Partido, plantilla: List<Jugador>, asist: List<Asistencia>) {
    val ctx = LocalContext.current
    var editarArbitraje by remember { mutableStateOf(false) }
    var aporte by remember { mutableStateOf<Jugador?>(null) }
    val asistentes = asist.filter { it.asistio }
    val cuota = cuotaPartido(p, asist)
    val recaudado = asistentes.sumOf { it.aporte }
    val falta = p.arbitraje - recaudado
    val registro: (Long) -> Asistencia = { jid -> asist.firstOrNull { it.jugadorId == jid } ?: Asistencia(p.id, jid) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            TarjetaHeroe("Arbitraje del partido", Fmt.dinero(p.arbitraje),
                subtitulo = "${asistentes.size} asistentes · ${if (p.cuotaPorJugador != null) "cuota fija" else "dividido entre asistentes"}") {
                Spacer(Modifier.height(12.dp))
                Row {
                    DatoHeroe("Cuota c/u", Fmt.dinero(cuota), Modifier.weight(1f))
                    DatoHeroe("Recaudado", Fmt.dinero(recaudado), Modifier.weight(1f))
                    DatoHeroe(if (falta >= 0) "Falta" else "Sobra", Fmt.dinero(kotlin.math.abs(falta)), Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { editarArbitraje = true }) { Text("Modificar cuota") }
                    FilledTonalButton(onClick = {
                        val porId = plantilla.associateBy { it.id }
                        Compartir.texto(ctx, buildString {
                            append("💰 *Arbitraje ${ajustes.equipo} vs ${p.rival}* (${Fmt.corta(p.fecha)})\n")
                            append("Total ${Fmt.dinero(p.arbitraje)} · cuota ${Fmt.dinero(cuota)} c/u\n\n")
                            asistentes.forEach { a ->
                                val n = nombreCorto(porId[a.jugadorId])
                                val pend = cuota - a.aporte
                                append(if (pend <= 0.009) "✅ $n\n" else "⏳ $n: debe ${Fmt.dinero(pend)}\n")
                            }
                        })
                    }) { Text("Compartir") }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Toca ✓ si fue y el monto para registrar lo que dio.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    asistentes.forEach { a -> if (a.aporte < cuota) vm.guardar(a.copy(aporte = cuota)) }
                }) { Text("Todos pagaron") }
            }
        }
        items(plantilla.sortedWith(compareBy({ j -> !(registro(j.id).asistio) }, { it.numero ?: 999 })), key = { it.id }) { j ->
            val a = registro(j.id)
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = a.asistio, onCheckedChange = { vm.guardar(a.copy(asistio = it, convocatoria = if (it) "Va" else a.convocatoria)) })
                    FotoJugador(j, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(nombreCorto(j), style = MaterialTheme.typography.bodyLarge)
                        if (!p.jugado || !a.asistio) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Cat.convocatorias.forEach { c ->
                                    val activa = a.convocatoria == c
                                    Text(
                                        c, style = MaterialTheme.typography.labelSmall,
                                        color = if (activa) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clip(RoundedCornerShape(50))
                                            .clickable { vm.guardar(a.copy(convocatoria = if (activa) "Sin respuesta" else c)) }
                                            .then(if (activa) Modifier.background(when (c) { "Va" -> Tonos.ganado(); "Duda" -> Tonos.empate(); else -> Tonos.perdido() }) else Modifier)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (a.asistio) {
                        val pendiente = cuota - a.aporte
                        Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable { aporte = j }.padding(6.dp), horizontalAlignment = Alignment.End) {
                            Text(Fmt.dinero(a.aporte), style = MaterialTheme.typography.titleSmall,
                                color = if (pendiente <= 0.009) Tonos.ganado() else MaterialTheme.colorScheme.onSurface)
                            Text(if (pendiente <= 0.009) "pagado" else "debe ${Fmt.dinero(pendiente)}", style = MaterialTheme.typography.labelSmall,
                                color = if (pendiente <= 0.009) Tonos.ganado() else Tonos.perdido())
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }

    if (editarArbitraje) {
        var total by remember { mutableStateOf(if (p.arbitraje > 0) p.arbitraje.toString() else "") }
        var fija by remember { mutableStateOf(p.cuotaPorJugador != null) }
        var cuotaTxt by remember { mutableStateOf(p.cuotaPorJugador?.toString() ?: "") }
        FormularioDialogo(
            titulo = "Arbitraje y cuota",
            onDismiss = { editarArbitraje = false },
            onGuardar = {
                vm.guardar(p.copy(arbitraje = Fmt.numero(total) ?: 0.0, cuotaPorJugador = if (fija) Fmt.numero(cuotaTxt) else null))
                editarArbitraje = false
            }
        ) {
            CampoDinero(total, { total = it }, "Total del arbitraje")
            Interruptor("Cuota fija por jugador", fija) { fija = it }
            if (fija) CampoDinero(cuotaTxt, { cuotaTxt = it }, "Cuota por jugador")
            else {
                val n = asistentes.size
                Text(
                    if (n > 0) "Se divide entre $n asistentes: ${Fmt.dinero((Fmt.numero(total) ?: 0.0) / n)} c/u" else "Marca a los asistentes para calcular la cuota.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    aporte?.let { j ->
        val a = registro(j.id)
        var monto by remember(j) { mutableStateOf(if (a.aporte > 0) a.aporte.toString() else "") }
        FormularioDialogo(
            titulo = "¿Cuánto dio ${nombreCorto(j)}?",
            onDismiss = { aporte = null },
            onGuardar = { vm.guardar(a.copy(aporte = Fmt.numero(monto) ?: 0.0)); aporte = null }
        ) {
            CampoDinero(monto, { monto = it }, "Monto que dio")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { monto = cuota.toString() }) { Text("Cuota completa (${Fmt.dinero(cuota)})") }
                OutlinedButton(onClick = { monto = "" }) { Text("Nada") }
            }
        }
    }
}
