package com.kevs.mionce.ui.caja

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.mionce.Ajustes
import com.kevs.mionce.data.*
import com.kevs.mionce.ui.*
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.util.Compartir
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.vm.OnceViewModel

@Composable
fun CajaScreen(vm: OnceViewModel, ajustes: Ajustes) {
    val movs by vm.caja.collectAsStateWithLifecycle()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val pagos by vm.pagosCuota.collectAsStateWithLifecycle()
    var pestana by rememberSaveable { mutableStateOf("Deudas") }
    val r = resumenCaja(movs, partidos, asistencias, pagos)

    Column(Modifier.fillMaxSize()) {
        Encabezado("Caja del equipo", ajustes.equipo)
        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            TarjetaHeroe("Saldo en caja", Fmt.dinero(r.saldo)) {
                Spacer(Modifier.height(10.dp))
                Row {
                    DatoHeroe("Ingresos", Fmt.dinero(r.ingresos), Modifier.weight(1f))
                    DatoHeroe("Gastos", Fmt.dinero(r.gastos), Modifier.weight(1f))
                }
            }
        }
        Pestanas(listOf("Deudas", "Movimientos", "Cuotas"), pestana) { pestana = it }
        when (pestana) {
            "Deudas" -> Deudas(vm, ajustes)
            "Movimientos" -> Movimientos(vm)
            else -> Cuotas(vm)
        }
    }
}

@Composable
private fun Deudas(vm: OnceViewModel, ajustes: Ajustes) {
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val cuotas by vm.cuotas.collectAsStateWithLifecycle()
    val pagos by vm.pagosCuota.collectAsStateWithLifecycle()
    val movs by vm.caja.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var abonar by remember { mutableStateOf<Jugador?>(null) }
    val deudas = jugadores.map { it to deudaJugador(it, partidos, asistencias, cuotas, pagos, movs) }
        .filter { it.first.activo || it.second.total > 0.009 }
        .sortedByDescending { it.second.total }
    val total = deudas.sumOf { it.second.total.coerceAtLeast(0.0) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Por cobrar: ${Fmt.dinero(total)}", style = MaterialTheme.typography.titleMedium)
                    Text("${deudas.count { it.second.total > 0.009 }} jugadores con pendiente", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = {
                    Compartir.texto(ctx, buildString {
                        append("💰 *${ajustes.equipo}* — pendientes de pago\n\n")
                        deudas.filter { it.second.total > 0.009 }.forEach { (j, d) -> append("• ${j.apodo.ifBlank { j.nombre }}: ${Fmt.dinero(d.total)}\n") }
                        append("\nTotal por cobrar: ${Fmt.dinero(total)}")
                    })
                }, enabled = total > 0) { Text("Compartir") }
            }
        }
        if (deudas.isEmpty()) item { Vacio("Agrega jugadores para llevar sus cuentas.") }
        items(deudas, key = { it.first.id }) { (j, d) ->
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoJugador(j, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(j.apodo.ifBlank { j.nombre }, style = MaterialTheme.typography.titleSmall)
                        Text("Arbitraje ${Fmt.dinero(d.arbitraje)} · cuotas ${Fmt.dinero(d.cuotas)} · abonos ${Fmt.dinero(d.abonos)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        when { d.total > 0.009 -> Fmt.dinero(d.total); d.total < -0.009 -> "+" + Fmt.dinero(-d.total); else -> "✅" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (d.total > 0.009) Tonos.perdido() else Tonos.ganado()
                    )
                }
                if (d.total > 0.009) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        Compartir.texto(ctx, "Hola ${j.apodo.ifBlank { j.nombre }} 👋, tienes pendiente ${Fmt.dinero(d.total)} con ${ajustes.equipo}. ¡Gracias! ⚽")
                    }) { Text("Recordar") }
                    TextButton(onClick = { abonar = j }) { Text("Registrar pago") }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    abonar?.let { j ->
        var monto by remember(j) { mutableStateOf("") }
        val v = Fmt.numero(monto)
        FormularioDialogo(
            titulo = "Pago de ${j.apodo.ifBlank { j.nombre }}",
            onDismiss = { abonar = null },
            puedeGuardar = v != null && v > 0,
            onGuardar = {
                vm.guardar(MovimientoCaja(fecha = Fmt.hoy(), concepto = "Pago de ${j.nombre}", monto = v ?: 0.0, tipo = "Ingreso",
                    categoria = "Abono de jugador", jugadorId = j.id))
                abonar = null
            }
        ) {
            val d = deudas.firstOrNull { it.first.id == j.id }?.second
            if (d != null) Text("Pendiente: ${Fmt.dinero(d.total)}", style = MaterialTheme.typography.titleMedium)
            CampoDinero(monto, { monto = it }, "Monto")
            if (d != null) TextButton(onClick = { monto = d.total.toString() }) { Text("Liquidar todo") }
        }
    }
}

@Composable
private fun Movimientos(vm: OnceViewModel) {
    val movs by vm.caja.collectAsStateWithLifecycle()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    var editando by remember { mutableStateOf<MovimientoCaja?>(null) }

    data class Fila(val fecha: Long, val concepto: String, val detalle: String, val monto: Double, val ingreso: Boolean, val mov: MovimientoCaja?)
    val automaticos = partidos.filter { it.jugado }.flatMap { p ->
        val recaudado = asistencias.filter { it.partidoId == p.id && it.asistio }.sumOf { it.aporte }
        buildList {
            if (p.arbitraje > 0) add(Fila(p.fecha, "Arbitraje vs ${p.rival}", "Automático del partido", p.arbitraje, false, null))
            if (recaudado > 0) add(Fila(p.fecha, "Cooperación arbitraje vs ${p.rival}", "Lo que dieron los asistentes", recaudado, true, null))
        }
    }
    val filas = (movs.map { Fila(it.fecha, it.concepto, it.categoria, it.monto, it.tipo == "Ingreso", it) } + automaticos)
        .sortedByDescending { it.fecha }
    val gastosCat = movs.filter { it.tipo == "Gasto" }.groupBy { it.categoria }.map { (c, l) -> Rebanada(c, l.sumOf { it.monto }) } +
        listOfNotNull(partidos.filter { it.jugado }.sumOf { it.arbitraje }.takeIf { it > 0 }?.let { Rebanada("Arbitraje", it) })

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editando = MovimientoCaja(fecha = Fmt.hoy(), concepto = "", monto = 0.0, tipo = "Ingreso", categoria = Cat.categoriasIngreso.first()) },
                    modifier = Modifier.weight(1f)) { Text("+ Ingreso") }
                OutlinedButton(onClick = { editando = MovimientoCaja(fecha = Fmt.hoy(), concepto = "", monto = 0.0, tipo = "Gasto", categoria = Cat.categoriasGasto.first()) },
                    modifier = Modifier.weight(1f)) { Text("+ Gasto") }
            }
        }
        if (gastosCat.isNotEmpty()) item {
            Seccion("¿En qué se gasta?") { Dona(gastosCat.sortedByDescending { it.valor }, "Gastos", Fmt.compacto(gastosCat.sumOf { it.valor }), tamano = 120.dp) }
        }
        if (filas.isEmpty()) item { Vacio("Aquí verás arbitrajes, cooperaciones, cuotas y otros movimientos.") }
        items(filas.size) { i ->
            val f = filas[i]
            Tarjeta(onClick = f.mov?.let { m -> { editando = m } }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoCirculo(if (f.ingreso) Icons.Outlined.Savings else Icons.Outlined.Payments, if (f.ingreso) Tonos.ganado() else Tonos.perdido(), 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.concepto, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${Fmt.corta(f.fecha)} · ${f.detalle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text((if (f.ingreso) "+" else "−") + Fmt.dinero(f.monto), style = MaterialTheme.typography.titleSmall,
                        color = if (f.ingreso) Tonos.ganado() else Tonos.perdido())
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    editando?.let { m ->
        val jugadores by vm.jugadores.collectAsStateWithLifecycle()
        var tipo by remember(m) { mutableStateOf(m.tipo) }
        var concepto by remember(m) { mutableStateOf(m.concepto) }
        var monto by remember(m) { mutableStateOf(if (m.monto > 0) m.monto.toString() else "") }
        var categoria by remember(m) { mutableStateOf(m.categoria) }
        var fecha by remember(m) { mutableStateOf<Long?>(m.fecha) }
        var jugadorId by remember(m) { mutableStateOf(m.jugadorId) }
        val cats = if (tipo == "Ingreso") Cat.categoriasIngreso else Cat.categoriasGasto
        val v = Fmt.numero(monto)
        FormularioDialogo(
            titulo = if (m.id == 0L) "Nuevo movimiento" else "Editar movimiento",
            onDismiss = { editando = null },
            puedeGuardar = concepto.isNotBlank() && v != null && v > 0,
            onGuardar = {
                vm.guardar(m.copy(tipo = tipo, concepto = concepto.trim(), monto = v ?: 0.0, categoria = if (categoria in cats) categoria else cats.first(),
                    fecha = fecha ?: Fmt.hoy(), jugadorId = if (tipo == "Ingreso") jugadorId else null))
                editando = null
            },
            onBorrar = if (m.id != 0L) ({ vm.borrar(m); editando = null }) else null
        ) {
            ChipsSelector(listOf("Ingreso", "Gasto"), tipo, { tipo = it })
            Campo(concepto, { concepto = it }, "Concepto")
            CampoDinero(monto, { monto = it }, "Monto")
            OpcionSelector("Categoría", cats, if (categoria in cats) categoria else cats.first(), { categoria = it })
            CampoFecha("Fecha", fecha, { fecha = it })
            if (tipo == "Ingreso") {
                Selector("¿Lo dio un jugador? (cuenta como abono a su deuda)", listOf<Jugador?>(null) + jugadores.filter { it.activo },
                    jugadores.find { it.id == jugadorId }, { it?.nombre ?: "No" }, { jugadorId = it?.id })
            }
        }
    }
}

@Composable
private fun Cuotas(vm: OnceViewModel) {
    val cuotas by vm.cuotas.collectAsStateWithLifecycle()
    val pagos by vm.pagosCuota.collectAsStateWithLifecycle()
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    var editando by remember { mutableStateOf<Cuota?>(null) }
    var cobrar by remember { mutableStateOf<Cuota?>(null) }
    val activos = jugadores.filter { it.activo }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            OutlinedButton(onClick = { editando = Cuota(concepto = "", monto = 0.0, fecha = Fmt.hoy()) }, modifier = Modifier.fillMaxWidth()) {
                Text("+ Nueva cuota (inscripción, uniformes…)")
            }
        }
        if (cuotas.isEmpty()) item { Vacio("Crea cuotas que paga cada jugador, como la inscripción a la liga o los uniformes.") }
        items(cuotas, key = { it.id }) { c ->
            val deEsta = pagos.filter { it.cuotaId == c.id }
            val pagaron = activos.count { j -> deEsta.any { it.jugadorId == j.id && (it.exento || it.pagado >= c.monto - 0.009) } }
            val recaudado = deEsta.sumOf { it.pagado }
            Tarjeta(onClick = { cobrar = c }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoCirculo(Icons.AutoMirrored.Outlined.ReceiptLong)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.concepto, style = MaterialTheme.typography.titleSmall)
                        Text("${Fmt.dinero(c.monto)} por jugador" + (c.fechaLimite?.let { " · límite ${Fmt.corta(it)}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("$pagaron/${activos.size}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(8.dp))
                Progreso(if (activos.isNotEmpty()) pagaron.toFloat() / activos.size else 0f)
                Text("Recaudado ${Fmt.dinero(recaudado)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    editando?.let { c ->
        var concepto by remember(c) { mutableStateOf(c.concepto) }
        var monto by remember(c) { mutableStateOf(if (c.monto > 0) c.monto.toString() else "") }
        var fecha by remember(c) { mutableStateOf<Long?>(c.fecha) }
        var limite by remember(c) { mutableStateOf(c.fechaLimite) }
        val v = Fmt.numero(monto)
        FormularioDialogo(
            titulo = if (c.id == 0L) "Nueva cuota" else "Editar cuota",
            onDismiss = { editando = null },
            puedeGuardar = concepto.isNotBlank() && v != null && v > 0,
            onGuardar = { vm.guardar(c.copy(concepto = concepto.trim(), monto = v ?: 0.0, fecha = fecha ?: Fmt.hoy(), fechaLimite = limite)); editando = null },
            onBorrar = if (c.id != 0L) ({ vm.borrar(c); editando = null }) else null
        ) {
            Campo(concepto, { concepto = it }, "Concepto")
            CampoDinero(monto, { monto = it }, "Monto por jugador")
            CampoFecha("Fecha", fecha, { fecha = it })
            CampoFecha("Fecha límite", limite, { limite = it }, opcional = true)
        }
    }
    cobrar?.let { c ->
        AlertDialog(
            onDismissRequest = { cobrar = null },
            title = { Text(c.concepto) },
            text = {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(activos, key = { it.id }) { j ->
                        val pago = pagos.firstOrNull { it.cuotaId == c.id && it.jugadorId == j.id } ?: PagoCuota(c.id, j.id)
                        val completo = pago.pagado >= c.monto - 0.009
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            FotoJugador(j, 32.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(j.apodo.ifBlank { j.nombre }, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    when { pago.exento -> "Exento"; completo -> "Pagado"; pago.pagado > 0 -> "Abonó ${Fmt.dinero(pago.pagado)}"; else -> "Pendiente" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pago.exento || completo) Tonos.ganado() else Tonos.perdido()
                                )
                            }
                            Checkbox(checked = completo, onCheckedChange = { vm.guardar(pago.copy(pagado = if (it) c.monto else 0.0, exento = false)) })
                            TextButton(onClick = { vm.guardar(pago.copy(exento = !pago.exento)) }) { Text(if (pago.exento) "Quitar exento" else "Exento") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { cobrar = null }) { Text("Listo") } },
            dismissButton = { TextButton(onClick = { editando = c; cobrar = null }) { Text("Editar") } }
        )
    }
}
