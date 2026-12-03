package com.kevs.mionce.data

import kotlin.math.round
import kotlin.math.roundToInt

/* Estadísticas, tabla de posiciones, caja del equipo y suspensiones. */

fun redondear(x: Double): Double = round(x * 100) / 100

// ===================== Codificación de alineación y votos =====================

fun leerAlineacion(s: String): Map<Int, Long> =
    s.split(";").mapNotNull { par ->
        val partes = par.split(":")
        val i = partes.getOrNull(0)?.toIntOrNull()
        val j = partes.getOrNull(1)?.toLongOrNull()
        if (i != null && j != null) i to j else null
    }.toMap()

fun escribirAlineacion(m: Map<Int, Long>): String = m.entries.sortedBy { it.key }.joinToString(";") { "${it.key}:${it.value}" }

fun leerVotos(s: String): Map<Long, Int> =
    s.split(",").mapNotNull { par ->
        val partes = par.split(":")
        val j = partes.getOrNull(0)?.toLongOrNull()
        val n = partes.getOrNull(1)?.toIntOrNull()
        if (j != null && n != null) j to n else null
    }.toMap()

fun escribirVotos(m: Map<Long, Int>): String = m.filter { it.value > 0 }.entries.joinToString(",") { "${it.key}:${it.value}" }

// ===================== Partidos =====================

/** "G" ganado, "E" empatado, "P" perdido (solo partidos jugados). */
fun Partido.resultado(): String = when {
    golesFavor > golesContra -> "G"
    golesFavor == golesContra -> "E"
    else -> "P"
}

/** Cuota de arbitraje que le toca a cada asistente. */
fun cuotaPartido(p: Partido, asistencias: List<Asistencia>): Double {
    p.cuotaPorJugador?.let { return it }
    val n = asistencias.count { it.partidoId == p.id && it.asistio }
    return if (n > 0) redondear(p.arbitraje / n) else 0.0
}

data class Registro(val pj: Int, val g: Int, val e: Int, val p: Int, val gf: Int, val gc: Int) {
    val puntos: Int get() = g * 3 + e
    val dg: Int get() = gf - gc
    val efectividad: Int get() = if (pj > 0) (puntos * 100.0 / (pj * 3)).roundToInt() else 0
}

fun registro(partidos: List<Partido>): Registro {
    val j = partidos.filter { it.jugado }
    return Registro(
        pj = j.size,
        g = j.count { it.resultado() == "G" },
        e = j.count { it.resultado() == "E" },
        p = j.count { it.resultado() == "P" },
        gf = j.sumOf { it.golesFavor },
        gc = j.sumOf { it.golesContra }
    )
}

/** Últimos resultados, del más reciente al más antiguo. */
fun racha(partidos: List<Partido>, n: Int = 5): List<String> =
    partidos.filter { it.jugado }.sortedWith(compareByDescending<Partido> { it.fecha }.thenByDescending { it.hora ?: 0 })
        .take(n).map { it.resultado() }

// ===================== Jugadores =====================

data class Estadisticas(
    val pj: Int, val titular: Int, val goles: Int, val asistencias: Int,
    val amarillas: Int, val rojas: Int, val mvps: Int, val entrenos: Int, val entrenosTotales: Int
) {
    val golesPorPartido: Double get() = if (pj > 0) goles.toDouble() / pj else 0.0
}

fun estadisticas(
    j: Jugador, partidos: List<Partido>, asistencias: List<Asistencia>, eventos: List<EventoPartido>,
    entrenamientos: List<Entrenamiento> = emptyList(), asistEntreno: List<AsistenciaEntreno> = emptyList()
): Estadisticas {
    val jugados = partidos.filter { it.jugado }.map { it.id }.toSet()
    val ev = eventos.filter { it.partidoId in jugados }
    return Estadisticas(
        pj = asistencias.count { it.jugadorId == j.id && it.asistio && it.partidoId in jugados },
        titular = partidos.count { it.jugado && j.id in leerAlineacion(it.alineacion).values },
        goles = ev.count { it.tipo == "Gol" && it.jugadorId == j.id },
        asistencias = ev.count { it.tipo == "Gol" && it.asistenteId == j.id },
        amarillas = ev.count { it.tipo == "Amarilla" && it.jugadorId == j.id },
        rojas = ev.count { it.tipo == "Roja" && it.jugadorId == j.id },
        mvps = partidos.count { it.jugado && it.mvpId == j.id },
        entrenos = asistEntreno.count { it.jugadorId == j.id },
        entrenosTotales = entrenamientos.count { it.fecha >= j.alta }
    )
}

/** Calificación estilo videojuego (50 a 99) según su rendimiento. */
fun calificacion(e: Estadisticas, partidosEquipo: Int, posicion: String): Int {
    if (e.pj == 0) return 60
    val asistenciaPct = if (partidosEquipo > 0) e.pj.toDouble() / partidosEquipo else 0.0
    val ataque = if (posicion == "Delantero" || posicion == "Medio") 1.0 else 1.6
    var r = 62.0
    r += (e.golesPorPartido * 14 * ataque).coerceAtMost(16.0)
    r += (e.asistencias.toDouble() / e.pj * 14).coerceAtMost(9.0)
    r += (e.mvps * 2.5).coerceAtMost(8.0)
    r += asistenciaPct * 6
    if (e.entrenosTotales > 0) r += e.entrenos.toDouble() / e.entrenosTotales * 3
    r -= e.amarillas * 0.6 + e.rojas * 2.5
    return r.roundToInt().coerceIn(50, 99)
}

/** Jugadores suspendidos para el próximo partido (roja o acumulación de amarillas en el último). */
fun suspendidos(jugadores: List<Jugador>, partidos: List<Partido>, eventos: List<EventoPartido>, umbralAmarillas: Int): Map<Long, String> {
    val oficiales = partidos.filter { it.jugado && it.tipo != "Amistoso" }.sortedBy { it.fecha }
    val ultimo = oficiales.lastOrNull() ?: return emptyMap()
    val res = mutableMapOf<Long, String>()
    val idsOficiales = oficiales.map { it.id }.toSet()
    jugadores.forEach { j ->
        val delUltimo = eventos.filter { it.partidoId == ultimo.id && it.jugadorId == j.id }
        if (delUltimo.any { it.tipo == "Roja" }) {
            res[j.id] = "Expulsado vs ${ultimo.rival}"
        } else if (umbralAmarillas > 0 && delUltimo.any { it.tipo == "Amarilla" }) {
            val total = eventos.count { it.tipo == "Amarilla" && it.jugadorId == j.id && it.partidoId in idsOficiales }
            if (total % umbralAmarillas == 0) res[j.id] = "Acumuló $total amarillas"
        }
    }
    return res
}

// ===================== Tabla de posiciones =====================

data class FilaTabla(val equipo: String, val registro: Registro, val esNuestro: Boolean)

fun tablaPosiciones(nuestro: String, partidos: List<Partido>, resultados: List<ResultadoLiga>, equipos: List<EquipoLiga>): List<FilaTabla> {
    data class Acum(var pj: Int = 0, var g: Int = 0, var e: Int = 0, var p: Int = 0, var gf: Int = 0, var gc: Int = 0)
    val t = linkedMapOf<String, Acum>()
    fun clave(n: String) = n.trim()
    t[clave(nuestro)] = Acum()
    equipos.forEach { t.getOrPut(clave(it.nombre)) { Acum() } }
    fun sumar(eq: String, gf: Int, gc: Int) {
        val a = t.getOrPut(clave(eq)) { Acum() }
        a.pj++; a.gf += gf; a.gc += gc
        when { gf > gc -> a.g++; gf == gc -> a.e++; else -> a.p++ }
    }
    partidos.filter { it.jugado && it.tipo == "Liga" }.forEach { p ->
        sumar(nuestro, p.golesFavor, p.golesContra)
        sumar(p.rival, p.golesContra, p.golesFavor)
    }
    resultados.forEach { r ->
        sumar(r.local, r.golesLocal, r.golesVisitante)
        sumar(r.visitante, r.golesVisitante, r.golesLocal)
    }
    return t.map { (k, a) -> FilaTabla(k, Registro(a.pj, a.g, a.e, a.p, a.gf, a.gc), k == clave(nuestro)) }
        .sortedWith(compareByDescending<FilaTabla> { it.registro.puntos }.thenByDescending { it.registro.dg }.thenByDescending { it.registro.gf }.thenBy { it.equipo })
}

// ===================== Caja del equipo =====================

data class ResumenCaja(val ingresos: Double, val gastos: Double) {
    val saldo: Double get() = ingresos - gastos
}

fun resumenCaja(movs: List<MovimientoCaja>, partidos: List<Partido>, asistencias: List<Asistencia>, pagos: List<PagoCuota>): ResumenCaja {
    val jugados = partidos.filter { it.jugado }.map { it.id }.toSet()
    val ingresos = movs.filter { it.tipo == "Ingreso" }.sumOf { it.monto } +
        asistencias.filter { it.partidoId in jugados }.sumOf { it.aporte } +
        pagos.sumOf { it.pagado }
    val gastos = movs.filter { it.tipo == "Gasto" }.sumOf { it.monto } +
        partidos.filter { it.jugado }.sumOf { it.arbitraje }
    return ResumenCaja(redondear(ingresos), redondear(gastos))
}

data class Deuda(val arbitraje: Double, val cuotas: Double, val abonos: Double) {
    /** Positivo = debe; negativo = tiene saldo a favor. */
    val total: Double get() = redondear(arbitraje + cuotas - abonos)
}

fun deudaJugador(
    j: Jugador, partidos: List<Partido>, asistencias: List<Asistencia>,
    cuotas: List<Cuota>, pagos: List<PagoCuota>, movs: List<MovimientoCaja>
): Deuda {
    var arbitraje = 0.0
    partidos.filter { it.jugado }.forEach { p ->
        val a = asistencias.firstOrNull { it.partidoId == p.id && it.jugadorId == j.id }
        if (a != null && a.asistio) arbitraje += cuotaPartido(p, asistencias) - a.aporte
    }
    var pendienteCuotas = 0.0
    if (j.activo) cuotas.forEach { c ->
        val pago = pagos.firstOrNull { it.cuotaId == c.id && it.jugadorId == j.id }
        if (pago?.exento != true) pendienteCuotas += c.monto - (pago?.pagado ?: 0.0)
    }
    val abonos = movs.filter { it.tipo == "Ingreso" && it.jugadorId == j.id }.sumOf { it.monto }
    return Deuda(redondear(arbitraje), redondear(pendienteCuotas), redondear(abonos))
}
