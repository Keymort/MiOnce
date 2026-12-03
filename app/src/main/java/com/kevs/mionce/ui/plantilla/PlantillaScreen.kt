package com.kevs.mionce.ui.plantilla

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
fun PlantillaScreen(vm: OnceViewModel, ajustes: Ajustes, onAbrirJugador: (Long) -> Unit) {
    var pestana by rememberSaveable { mutableStateOf("Jugadores") }
    Column(Modifier.fillMaxSize()) {
        Encabezado("Plantilla", ajustes.equipo)
        Pestanas(listOf("Jugadores", "Entrenamientos"), pestana) { pestana = it }
        if (pestana == "Jugadores") ListaJugadores(vm, ajustes, onAbrirJugador) else ListaEntrenamientos(vm)
    }
}

@Composable
private fun ListaJugadores(vm: OnceViewModel, ajustes: Ajustes, onAbrir: (Long) -> Unit) {
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    var nuevo by remember { mutableStateOf<Jugador?>(null) }
    var verBajas by remember { mutableStateOf(false) }

    val activos = jugadores.filter { it.activo }
    val susp = suspendidos(activos, partidos, eventos, ajustes.amarillas)
    val pjEquipo = partidos.count { it.jugado }
    val lista = activos.filter { filtro == "Todos" || it.posicion == filtro }
        .sortedWith(compareBy({ Cat.posiciones.indexOf(it.posicion) }, { it.numero ?: 999 }))

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            TarjetaHeroe("Jugadores en plantilla", activos.size.toString()) {
                Spacer(Modifier.height(12.dp))
                Row {
                    DatoHeroe("Disponibles", activos.count { it.estado == "Disponible" && it.id !in susp }.toString(), Modifier.weight(1f))
                    DatoHeroe("Lesionados", activos.count { it.estado == "Lesionado" }.toString(), Modifier.weight(1f))
                    DatoHeroe("Suspendidos", activos.count { it.estado == "Suspendido" || it.id in susp }.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = { nuevo = Jugador(nombre = "", alta = Fmt.hoy()) }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Agregar jugador")
                }
            }
        }
        item { ChipsSelector(listOf("Todos") + Cat.posiciones, filtro, { filtro = it }) }
        if (activos.isEmpty()) item { Vacio("Agrega a los jugadores de tu equipo con su foto, número y posición.") }
        items(lista, key = { it.id }) { j ->
            val e = estadisticas(j, partidos, asistencias, eventos)
            val cal = calificacion(e, pjEquipo, j.posicion)
            Tarjeta(onClick = { onAbrir(j.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoJugador(j, 50.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            (j.numero?.let { "#$it  " } ?: "") + j.nombre,
                            style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            listOfNotNull(j.posicion, j.apodo.ifBlank { null }, "${e.goles} goles · ${e.pj} PJ").joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val estado = when {
                            j.id in susp -> "Suspendido: ${susp[j.id]}"
                            j.estado != "Disponible" -> j.estado
                            else -> null
                        }
                        if (estado != null) Text(estado, style = MaterialTheme.typography.labelSmall, color = Tonos.perdido())
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(cal.toString(), style = MaterialTheme.typography.titleLarge, color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
                        Text(Cat.abreviatura[j.posicion] ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        val bajas = jugadores.filter { !it.activo }
        if (bajas.isNotEmpty()) item {
            TextButton(onClick = { verBajas = !verBajas }) { Text(if (verBajas) "Ocultar bajas" else "Ver jugadores dados de baja (${bajas.size})") }
        }
        if (verBajas) items(bajas, key = { "b${it.id}" }) { j ->
            Tarjeta(onClick = { onAbrir(j.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoJugador(j, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(j.nombre, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
    nuevo?.let { j -> JugadorDialogo(j, { vm.guardar(it) }, { vm.borrar(it) }, { nuevo = null }) }
}

@Composable
fun JugadorDialogo(inicial: Jugador, onGuardar: (Jugador) -> Unit, onBorrar: (Jugador) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var apodo by remember { mutableStateOf(inicial.apodo) }
    var numero by remember { mutableStateOf(inicial.numero?.toString() ?: "") }
    var posicion by remember { mutableStateOf(inicial.posicion) }
    var posicion2 by remember { mutableStateOf(inicial.posicion2.ifBlank { "Ninguna" }) }
    var pie by remember { mutableStateOf(inicial.pie) }
    var telefono by remember { mutableStateOf(inicial.telefono) }
    var foto by remember { mutableStateOf(inicial.foto) }
    var estado by remember { mutableStateOf(inicial.estado) }
    var activo by remember { mutableStateOf(inicial.activo) }
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo jugador" else "Editar jugador",
        onDismiss = onDismiss,
        puedeGuardar = nombre.isNotBlank(),
        onGuardar = {
            onGuardar(inicial.copy(
                nombre = nombre.trim(), apodo = apodo.trim(), numero = numero.toIntOrNull(), posicion = posicion,
                posicion2 = if (posicion2 == "Ninguna") "" else posicion2, pie = pie, telefono = telefono.trim(),
                foto = foto, estado = estado, activo = activo
            ))
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        CampoFoto("Foto del jugador", foto) { foto = it }
        Campo(nombre, { nombre = it }, "Nombre completo")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Campo(apodo, { apodo = it }, "Apodo", Modifier.weight(1f))
            Campo(numero, { v -> numero = v.filter { it.isDigit() }.take(2) }, "Número", Modifier.weight(0.6f), numerico = true)
        }
        Subtitulo("Posición principal")
        ChipsSelector(Cat.posiciones, posicion, { posicion = it })
        OpcionSelector("Posición secundaria", listOf("Ninguna") + Cat.posiciones, posicion2, { posicion2 = it })
        Subtitulo("Pie hábil")
        ChipsSelector(Cat.pies, pie, { pie = it })
        Campo(telefono, { telefono = it }, "Teléfono (WhatsApp)", numerico = true)
        Subtitulo("Estado")
        ChipsSelector(Cat.estadosJugador, estado, { estado = it })
        if (inicial.id != 0L) {
            Interruptor("Activo en la plantilla", activo) { activo = it }
            Text("Si lo das de baja se conserva su historial. Eliminarlo borra también sus estadísticas en los partidos.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ============================ ENTRENAMIENTOS ============================

@Composable
private fun ListaEntrenamientos(vm: OnceViewModel) {
    val entrenos by vm.entrenamientos.collectAsStateWithLifecycle()
    val asist by vm.asistenciaEntreno.collectAsStateWithLifecycle()
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    var editando by remember { mutableStateOf<Entrenamiento?>(null) }
    val activos = jugadores.filter { it.activo }
    val promedio = if (entrenos.isNotEmpty() && activos.isNotEmpty())
        (asist.size * 100 / (entrenos.size * activos.size)).coerceAtMost(100) else 0

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            TarjetaHeroe("Entrenamientos", entrenos.size.toString(), subtitulo = "Asistencia promedio $promedio%") {
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = { editando = Entrenamiento(fecha = Fmt.hoy()) }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Registrar entrenamiento")
                }
            }
        }
        if (activos.isNotEmpty() && entrenos.isNotEmpty()) item {
            Seccion("Los más constantes") {
                activos.map { j -> j to asist.count { it.jugadorId == j.id } }.sortedByDescending { it.second }.take(5).forEach { (j, n) ->
                    BarraValor(j.apodo.ifBlank { j.nombre }, "$n de ${entrenos.size}", n.toFloat() / entrenos.size)
                }
            }
        }
        if (entrenos.isEmpty()) item { Vacio("Registra cada entrenamiento y marca quién fue.") }
        items(entrenos, key = { it.id }) { e ->
            val n = asist.count { it.entrenamientoId == e.id }
            Tarjeta(onClick = { editando = e }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoCirculo(Icons.Outlined.SportsSoccer)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Fmt.larga(e.fecha), style = MaterialTheme.typography.titleSmall)
                        Text(listOfNotNull(e.hora?.let { Fmt.hora(it) }, e.lugar.ifBlank { null }).joinToString(" · ").ifBlank { "Entrenamiento" },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("$n asistentes", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    editando?.let { e ->
        var fecha by remember(e) { mutableStateOf<Long?>(e.fecha) }
        var hora by remember(e) { mutableStateOf(e.hora) }
        var lugar by remember(e) { mutableStateOf(e.lugar) }
        var notas by remember(e) { mutableStateOf(e.notas) }
        var presentes by remember(e) { mutableStateOf(asist.filter { it.entrenamientoId == e.id }.map { it.jugadorId }.toSet()) }
        FormularioDialogo(
            titulo = if (e.id == 0L) "Nuevo entrenamiento" else "Entrenamiento",
            onDismiss = { editando = null },
            onGuardar = {
                vm.guardarEntrenamiento(e.copy(fecha = fecha ?: Fmt.hoy(), hora = hora, lugar = lugar.trim(), notas = notas.trim()), presentes.toList())
                editando = null
            },
            onBorrar = if (e.id != 0L) ({ vm.borrar(e); editando = null }) else null
        ) {
            CampoFecha("Fecha", fecha, { fecha = it })
            CampoHora("Hora", hora, { hora = it })
            Campo(lugar, { lugar = it }, "Lugar")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Subtitulo("Asistieron (${presentes.size})")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { presentes = activos.map { it.id }.toSet() }) { Text("Todos") }
            }
            activos.forEach { j ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = j.id in presentes, onCheckedChange = { presentes = if (it) presentes + j.id else presentes - j.id })
                    FotoJugador(j, 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(j.nombre, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Campo(notas, { notas = it }, "Notas (ejercicios, observaciones)", unaLinea = false)
        }
    }
}
