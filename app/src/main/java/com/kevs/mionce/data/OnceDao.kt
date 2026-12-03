package com.kevs.mionce.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class OnceDao {
    // ---------- Jugadores ----------
    @Query("SELECT * FROM jugadores ORDER BY activo DESC, numero, nombre") abstract fun jugadores(): Flow<List<Jugador>>
    @Upsert abstract suspend fun guardarJugador(j: Jugador)
    @Delete abstract suspend fun borrarJugador(j: Jugador)

    // ---------- Partidos ----------
    @Query("SELECT * FROM partidos ORDER BY fecha DESC, hora DESC") abstract fun partidos(): Flow<List<Partido>>
    @Query("SELECT * FROM partidos") abstract suspend fun partidosLista(): List<Partido>
    @Query("SELECT * FROM partidos WHERE id = :id") abstract suspend fun partido(id: Long): Partido?
    @Insert abstract suspend fun insertarPartido(p: Partido): Long
    @Upsert abstract suspend fun guardarPartido(p: Partido)
    @Delete abstract suspend fun borrarPartido(p: Partido)

    @Query("SELECT * FROM asistencias") abstract fun asistencias(): Flow<List<Asistencia>>
    @Upsert abstract suspend fun guardarAsistencia(a: Asistencia)
    @Query("DELETE FROM asistencias WHERE partidoId = :id") abstract suspend fun borrarAsistenciasDe(id: Long)

    @Query("SELECT * FROM eventos_partido ORDER BY minuto, id") abstract fun eventos(): Flow<List<EventoPartido>>
    @Insert abstract suspend fun insertarEvento(e: EventoPartido): Long
    @Delete abstract suspend fun borrarEvento(e: EventoPartido)
    @Query("DELETE FROM eventos_partido WHERE partidoId = :id") abstract suspend fun borrarEventosDe(id: Long)

    // ---------- Liga ----------
    @Query("SELECT * FROM equipos_liga ORDER BY nombre") abstract fun equipos(): Flow<List<EquipoLiga>>
    @Upsert abstract suspend fun guardarEquipo(e: EquipoLiga)
    @Delete abstract suspend fun borrarEquipo(e: EquipoLiga)

    @Query("SELECT * FROM resultados_liga ORDER BY jornada DESC, fecha DESC") abstract fun resultados(): Flow<List<ResultadoLiga>>
    @Upsert abstract suspend fun guardarResultado(r: ResultadoLiga)
    @Delete abstract suspend fun borrarResultado(r: ResultadoLiga)

    // ---------- Caja ----------
    @Query("SELECT * FROM caja ORDER BY fecha DESC, id DESC") abstract fun caja(): Flow<List<MovimientoCaja>>
    @Upsert abstract suspend fun guardarMovimiento(m: MovimientoCaja)
    @Delete abstract suspend fun borrarMovimiento(m: MovimientoCaja)

    @Query("SELECT * FROM cuotas ORDER BY fecha DESC") abstract fun cuotas(): Flow<List<Cuota>>
    @Upsert abstract suspend fun guardarCuota(c: Cuota)
    @Delete abstract suspend fun borrarCuota(c: Cuota)
    @Query("SELECT * FROM pagos_cuota") abstract fun pagosCuota(): Flow<List<PagoCuota>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun guardarPagoCuota(p: PagoCuota)
    @Query("DELETE FROM pagos_cuota WHERE cuotaId = :id") abstract suspend fun borrarPagosDe(id: Long)

    // ---------- Entrenamientos ----------
    @Query("SELECT * FROM entrenamientos ORDER BY fecha DESC") abstract fun entrenamientos(): Flow<List<Entrenamiento>>
    @Insert abstract suspend fun insertarEntrenamiento(e: Entrenamiento): Long
    @Upsert abstract suspend fun guardarEntrenamiento(e: Entrenamiento)
    @Delete abstract suspend fun borrarEntrenamiento(e: Entrenamiento)
    @Query("SELECT * FROM asistencia_entreno") abstract fun asistenciaEntreno(): Flow<List<AsistenciaEntreno>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun guardarAsistenciasEntreno(a: List<AsistenciaEntreno>)
    @Query("DELETE FROM asistencia_entreno WHERE entrenamientoId = :id") abstract suspend fun borrarAsistenciaEntrenoDe(id: Long)

    // ---------- Operaciones compuestas ----------
    @Transaction
    open suspend fun borrarPartidoCompleto(p: Partido) {
        borrarAsistenciasDe(p.id)
        borrarEventosDe(p.id)
        borrarPartido(p)
    }

    /** Registra un evento y actualiza el marcador si es un gol. */
    @Transaction
    open suspend fun agregarEvento(e: EventoPartido) {
        val p = partido(e.partidoId) ?: return
        insertarEvento(e)
        when (e.tipo) {
            "Gol" -> guardarPartido(p.copy(golesFavor = p.golesFavor + 1))
            "Gol rival" -> guardarPartido(p.copy(golesContra = p.golesContra + 1))
        }
    }

    @Transaction
    open suspend fun quitarEvento(e: EventoPartido) {
        val p = partido(e.partidoId) ?: return
        borrarEvento(e)
        when (e.tipo) {
            "Gol" -> guardarPartido(p.copy(golesFavor = (p.golesFavor - 1).coerceAtLeast(0)))
            "Gol rival" -> guardarPartido(p.copy(golesContra = (p.golesContra - 1).coerceAtLeast(0)))
        }
    }

    @Transaction
    open suspend fun guardarEntrenamientoConAsistencia(e: Entrenamiento, jugadores: List<Long>) {
        val id = if (e.id == 0L) insertarEntrenamiento(e) else { guardarEntrenamiento(e); e.id }
        borrarAsistenciaEntrenoDe(id)
        guardarAsistenciasEntreno(jugadores.map { AsistenciaEntreno(id, it) })
    }

    @Transaction
    open suspend fun borrarEntrenamientoCompleto(e: Entrenamiento) {
        borrarAsistenciaEntrenoDe(e.id)
        borrarEntrenamiento(e)
    }

    @Transaction
    open suspend fun borrarCuotaCompleta(c: Cuota) {
        borrarPagosDe(c.id)
        borrarCuota(c)
    }
}
