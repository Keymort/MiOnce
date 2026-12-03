package com.kevs.mionce.ui.plantilla

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
fun JugadorScreen(id: Long, vm: OnceViewModel, ajustes: Ajustes, onBack: () -> Unit) {
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val entrenos by vm.entrenamientos.collectAsStateWithLifecycle()
    val asistEnt by vm.asistenciaEntreno.collectAsStateWithLifecycle()
    val cuotas by vm.cuotas.collectAsStateWithLifecycle()
    val pagos by vm.pagosCuota.collectAsStateWithLifecycle()
    val caja by vm.caja.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var editar by remember { mutableStateOf(false) }
    val j = jugadores.find { it.id == id }
    if (j == null) {
        Column(Modifier.fillMaxSize()) {
            Encabezado("Jugador", onBack = onBack)
            Box(Modifier.padding(20.dp)) { Vacio("Este jugador ya no existe.") }
        }
        return
    }
    val e = estadisticas(j, partidos, asistencias, eventos, entrenos, asistEnt)
    val pjEquipo = partidos.count { it.jugado }
    val cal = calificacion(e, pjEquipo, j.posicion)
    val deuda = deudaJugador(j, partidos, asistencias, cuotas, pagos, caja)
    val jugados = partidos.filter { it.jugado && asistencias.any { a -> a.partidoId == it.id && a.jugadorId == j.id && a.asistio } }
        .sortedByDescending { it.fecha }

    Column(Modifier.fillMaxSize()) {
        Encabezado(j.nombre, listOfNotNull(j.posicion, j.numero?.let { "#$it" }, if (!j.activo) "Baja" else null).joinToString(" · "), onBack = onBack) {
            IconButton(onClick = { editar = true }) { Icon(Icons.Filled.Edit, "Editar") }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TarjetaFifa(j, e, cal) }
            }
            item {
                Seccion("Rendimiento") {
                    BarraValor("Asistencia a partidos", "${e.pj} de $pjEquipo", if (pjEquipo > 0) e.pj.toFloat() / pjEquipo else 0f)
                    BarraValor("Titular", "${e.titular} partidos", if (e.pj > 0) e.titular.toFloat() / e.pj else 0f)
                    if (e.entrenosTotales > 0) BarraValor("Entrenamientos", "${e.entrenos} de ${e.entrenosTotales}", e.entrenos.toFloat() / e.entrenosTotales)
                    LineaInfo("Goles por partido", String.format(java.util.Locale.US, "%.2f", e.golesPorPartido))
                    LineaInfo("Pie hábil", j.pie)
                    LineaInfo("Posición secundaria", j.posicion2)
                    LineaInfo("Estado", j.estado)
                }
            }
            item {
                Seccion("Cuentas con el equipo") {
                    Row {
                        Dato("Arbitraje", Fmt.dinero(deuda.arbitraje), Modifier.weight(1f))
                        Dato("Cuotas", Fmt.dinero(deuda.cuotas), Modifier.weight(1f))
                        Dato("Abonos", Fmt.dinero(deuda.abonos), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            deuda.total > 0.009 -> "Debe ${Fmt.dinero(deuda.total)}"
                            deuda.total < -0.009 -> "Tiene ${Fmt.dinero(-deuda.total)} a favor"
                            else -> "Al corriente ✅"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (deuda.total > 0.009) Tonos.perdido() else Tonos.ganado()
                    )
                    if (deuda.total > 0.009) TextButton(onClick = {
                        Compartir.texto(ctx, "Hola ${j.apodo.ifBlank { j.nombre }} 👋, te recuerdo que tienes pendiente ${Fmt.dinero(deuda.total)} con ${ajustes.equipo} (arbitraje/cuotas). ¡Gracias! ⚽")
                    }) { Text("Recordar por WhatsApp") }
                }
            }
            item {
                Seccion("Últimos partidos") {
                    if (jugados.isEmpty()) Vacio("Aún no tiene partidos registrados.")
                    jugados.take(10).forEach { p ->
                        val goles = eventos.count { it.partidoId == p.id && it.tipo == "Gol" && it.jugadorId == j.id }
                        val asis = eventos.count { it.partidoId == p.id && it.tipo == "Gol" && it.asistenteId == j.id }
                        val am = eventos.count { it.partidoId == p.id && it.tipo == "Amarilla" && it.jugadorId == j.id }
                        val ro = eventos.count { it.partidoId == p.id && it.tipo == "Roja" && it.jugadorId == j.id }
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            BolitaResultado(p.resultado())
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("vs ${p.rival}  ${p.golesFavor}-${p.golesContra}", style = MaterialTheme.typography.bodyMedium)
                                Text(Fmt.corta(p.fecha) + if (p.mvpId == j.id) " · ⭐ Mejor jugador" else "", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (goles > 0) Text("⚽ $goles ", style = MaterialTheme.typography.labelLarge)
                            if (asis > 0) Text("🅰 $asis ", style = MaterialTheme.typography.labelLarge)
                            repeat(am) { TarjetaColor(Tonos.amarilla); Spacer(Modifier.width(2.dp)) }
                            repeat(ro) { TarjetaColor(Tonos.roja) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
    if (editar) JugadorDialogo(j, { vm.guardar(it) }, { vm.borrar(it); onBack() }, { editar = false })
}
