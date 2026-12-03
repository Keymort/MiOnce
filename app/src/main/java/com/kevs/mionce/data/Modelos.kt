package com.kevs.mionce.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/* Tablas de la base de datos. Fechas como epochDay y horas como minutos desde las 00:00. */

@Entity(tableName = "jugadores")
data class Jugador(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val apodo: String = "",
    val numero: Int? = null,
    val posicion: String = "Medio",
    val posicion2: String = "",
    val pie: String = "Derecho",
    val telefono: String = "",
    val foto: String? = null,
    val estado: String = "Disponible",      // Disponible, Lesionado, Suspendido, No disponible
    val activo: Boolean = true,             // false = dado de baja (se conserva su historial)
    val alta: Long
)

@Entity(tableName = "partidos")
data class Partido(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val hora: Int? = null,
    val rival: String,
    val cancha: String = "",
    val local: Boolean = true,
    val tipo: String = "Liga",              // Liga, Amistoso, Copa
    val jornada: Int? = null,
    val jugado: Boolean = false,
    val golesFavor: Int = 0,
    val golesContra: Int = 0,
    val formacion: String = "4-4-2",
    val alineacion: String = "",            // "posición:jugadorId;..."
    val arbitraje: Double = 0.0,            // Total pagado al árbitro
    val cuotaPorJugador: Double? = null,    // null = arbitraje ÷ asistentes
    val mvpId: Long? = null,
    val votos: String = "",                 // "jugadorId:votos,..."
    val notas: String = ""
)

@Entity(tableName = "asistencias", primaryKeys = ["partidoId", "jugadorId"])
data class Asistencia(
    val partidoId: Long,
    val jugadorId: Long,
    val convocatoria: String = "Sin respuesta",   // Va, Duda, No va, Sin respuesta
    val asistio: Boolean = false,
    val aporte: Double = 0.0                       // Lo que dio de arbitraje
)

@Entity(tableName = "eventos_partido")
data class EventoPartido(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partidoId: Long,
    val minuto: Int? = null,
    val tipo: String,                       // Gol, Gol rival, Amarilla, Roja, Cambio
    val jugadorId: Long? = null,            // Goleador / amonestado / sale
    val asistenteId: Long? = null,          // Asistencia del gol
    val entraId: Long? = null               // En cambios
)

@Entity(tableName = "equipos_liga")
data class EquipoLiga(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String
)

@Entity(tableName = "resultados_liga")
data class ResultadoLiga(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jornada: Int? = null,
    val fecha: Long,
    val local: String,
    val visitante: String,
    val golesLocal: Int,
    val golesVisitante: Int
)

@Entity(tableName = "caja")
data class MovimientoCaja(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val concepto: String,
    val monto: Double,
    val tipo: String = "Gasto",             // Ingreso, Gasto
    val categoria: String = "Otro",
    val jugadorId: Long? = null             // Si es un abono de un jugador, cuenta para su deuda
)

@Entity(tableName = "cuotas")
data class Cuota(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val concepto: String,
    val monto: Double,                      // Por jugador
    val fecha: Long,
    val fechaLimite: Long? = null
)

@Entity(tableName = "pagos_cuota", primaryKeys = ["cuotaId", "jugadorId"])
data class PagoCuota(
    val cuotaId: Long,
    val jugadorId: Long,
    val pagado: Double = 0.0,
    val exento: Boolean = false
)

@Entity(tableName = "entrenamientos")
data class Entrenamiento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val hora: Int? = null,
    val lugar: String = "",
    val notas: String = ""
)

@Entity(tableName = "asistencia_entreno", primaryKeys = ["entrenamientoId", "jugadorId"])
data class AsistenciaEntreno(val entrenamientoId: Long, val jugadorId: Long)
