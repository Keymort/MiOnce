package com.kevs.mionce.ui.partidos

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.mionce.Ajustes
import com.kevs.mionce.data.*
import com.kevs.mionce.ui.*
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.vm.OnceViewModel

@Composable
fun PartidosScreen(vm: OnceViewModel, ajustes: Ajustes, onAbrir: (Long) -> Unit) {
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    var filtro by rememberSaveable { mutableStateOf("Próximos") }
    var nuevo by remember { mutableStateOf<Partido?>(null) }
    val hoy = Fmt.hoy()
    val proximos = partidos.filter { !it.jugado }.sortedWith(compareBy({ it.fecha }, { it.hora ?: 0 }))
    val jugados = partidos.filter { it.jugado }.sortedWith(compareByDescending<Partido> { it.fecha }.thenByDescending { it.hora ?: 0 })
    val r = registro(partidos)
    val siguiente = proximos.firstOrNull()

    Column(Modifier.fillMaxSize()) {
        Encabezado("Partidos", ajustes.equipo)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                if (siguiente != null) {
                    val dias = siguiente.fecha - hoy
                    TarjetaHeroe(
                        "Próximo partido · ${siguiente.tipo}${siguiente.jornada?.let { " · Jornada $it" } ?: ""}",
                        when { dias == 0L -> "¡Hoy!"; dias == 1L -> "Mañana"; dias > 1 -> "En $dias días"; else -> "Pendiente de resultado" },
                        subtitulo = fechaHora(siguiente.fecha, siguiente.hora) + if (siguiente.cancha.isNotBlank()) " · ${siguiente.cancha}" else ""
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Marcador(ajustes.equipo, siguiente.rival, null, null, siguiente.local)
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(onClick = { onAbrir(siguiente.id) }) { Text("Abrir partido") }
                    }
                } else {
                    TarjetaHeroe("Temporada", "${r.pj} partidos jugados", subtitulo = "G ${r.g} · E ${r.e} · P ${r.p}") {
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(onClick = {
                            nuevo = Partido(fecha = hoy, rival = "", arbitraje = ajustes.arbitraje, jornada = (partidos.mapNotNull { it.jornada }.maxOrNull() ?: 0) + 1)
                        }) { Text("Programar partido") }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChipsSelector(listOf("Próximos", "Jugados"), filtro, { filtro = it }, Modifier.weight(1f))
                    FilledTonalButton(onClick = {
                        nuevo = Partido(fecha = hoy, rival = "", arbitraje = ajustes.arbitraje, jornada = (partidos.mapNotNull { it.jornada }.maxOrNull() ?: 0) + 1)
                    }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Partido") }
                }
            }
            val lista = if (filtro == "Próximos") proximos else jugados
            if (lista.isEmpty()) item {
                Vacio(if (filtro == "Próximos") "No hay partidos programados." else "Aún no hay partidos jugados.")
            }
            items(lista, key = { it.id }) { p -> PartidoFila(p, ajustes.equipo) { onAbrir(p.id) } }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
    nuevo?.let { p ->
        PartidoDialogo(p, equipos, { nuevoP -> vm.crearPartido(nuevoP) { id -> onAbrir(id) } }, {}, { nuevo = null }, onNuevoEquipo = { vm.guardar(EquipoLiga(nombre = it)) })
    }
}

@Composable
fun PartidoFila(p: Partido, equipo: String, onClick: () -> Unit) {
    Tarjeta(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (p.jugado) BolitaResultado(p.resultado(), 34.dp) else IconoCirculo(Icons.Outlined.Event, tamano = 34.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (p.local) "$equipo vs ${p.rival}" else "${p.rival} vs $equipo", style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(p.tipo + (p.jornada?.let { " J$it" } ?: ""), fechaHora(p.fecha, p.hora), p.cancha.ifBlank { null }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (p.jugado) {
                val izq = if (p.local) p.golesFavor else p.golesContra
                val der = if (p.local) p.golesContra else p.golesFavor
                Text("$izq - $der", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
fun PartidoDialogo(
    inicial: Partido,
    equipos: List<EquipoLiga>,
    onGuardar: (Partido) -> Unit,
    onBorrar: (Partido) -> Unit,
    onDismiss: () -> Unit,
    onNuevoEquipo: (String) -> Unit
) {
    var tipo by remember { mutableStateOf(inicial.tipo) }
    var jornada by remember { mutableStateOf(inicial.jornada?.toString() ?: "") }
    var fecha by remember { mutableStateOf<Long?>(inicial.fecha) }
    var hora by remember { mutableStateOf(inicial.hora) }
    var rival by remember { mutableStateOf(inicial.rival) }
    var cancha by remember { mutableStateOf(inicial.cancha) }
    var local by remember { mutableStateOf(inicial.local) }
    var arbitraje by remember { mutableStateOf(if (inicial.arbitraje > 0) inicial.arbitraje.toString() else "") }
    var jugado by remember { mutableStateOf(inicial.jugado) }
    var gf by remember { mutableStateOf(inicial.golesFavor.toString()) }
    var gc by remember { mutableStateOf(inicial.golesContra.toString()) }
    var notas by remember { mutableStateOf(inicial.notas) }
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo partido" else "Datos del partido",
        onDismiss = onDismiss,
        puedeGuardar = rival.isNotBlank(),
        onGuardar = {
            val nombreRival = rival.trim()
            if (tipo == "Liga" && equipos.none { it.nombre.equals(nombreRival, true) }) onNuevoEquipo(nombreRival)
            onGuardar(inicial.copy(
                tipo = tipo, jornada = jornada.toIntOrNull(), fecha = fecha ?: Fmt.hoy(), hora = hora, rival = nombreRival,
                cancha = cancha.trim(), local = local, arbitraje = Fmt.numero(arbitraje) ?: 0.0, jugado = jugado,
                golesFavor = gf.toIntOrNull() ?: 0, golesContra = gc.toIntOrNull() ?: 0, notas = notas.trim()
            ))
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        ChipsSelector(Cat.tiposPartido, tipo, { tipo = it })
        Campo(rival, { rival = it }, "Rival")
        if (equipos.isNotEmpty()) {
            Selector("Elegir de la liga", listOf<EquipoLiga?>(null) + equipos, equipos.find { it.nombre == rival }, { it?.nombre ?: "—" }, { if (it != null) rival = it.nombre })
        }
        ChipsSelector(listOf("Local", "Visitante"), if (local) "Local" else "Visitante", { local = it == "Local" })
        if (tipo != "Amistoso") Campo(jornada, { v -> jornada = v.filter { it.isDigit() }.take(3) }, "Jornada", numerico = true)
        CampoFecha("Fecha", fecha, { fecha = it })
        CampoHora("Hora", hora, { hora = it })
        Campo(cancha, { cancha = it }, "Cancha")
        CampoDinero(arbitraje, { arbitraje = it }, "Arbitraje total")
        if (inicial.id != 0L) {
            Interruptor("Partido jugado", jugado) { jugado = it }
            if (jugado) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(gf, { v -> gf = v.filter { it.isDigit() }.take(2) }, "Goles a favor", Modifier.weight(1f), numerico = true)
                Campo(gc, { v -> gc = v.filter { it.isDigit() }.take(2) }, "Goles en contra", Modifier.weight(1f), numerico = true)
            }
        }
        Campo(notas, { notas = it }, "Notas", unaLinea = false)
    }
}
