package com.kevs.mionce.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kevs.mionce.data.*
import com.kevs.mionce.notify.Notificador
import com.kevs.mionce.util.Fotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** ViewModel único (MVVM): datos del equipo y operaciones. */
class OnceViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()

    private fun <T> Flow<List<T>>.estado(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val jugadores = dao.jugadores().estado()
    val partidos = dao.partidos().estado()
    val asistencias = dao.asistencias().estado()
    val eventos = dao.eventos().estado()
    val equipos = dao.equipos().estado()
    val resultados = dao.resultados().estado()
    val caja = dao.caja().estado()
    val cuotas = dao.cuotas().estado()
    val pagosCuota = dao.pagosCuota().estado()
    val entrenamientos = dao.entrenamientos().estado()
    val asistenciaEntreno = dao.asistenciaEntreno().estado()

    private fun hacer(alarmas: Boolean = false, bloque: suspend OnceDao.() -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.bloque()
            if (alarmas) Notificador.reprogramar(getApplication())
        }
    }

    fun reprogramarAlarmas() {
        viewModelScope.launch(Dispatchers.IO) { Notificador.reprogramar(getApplication()) }
    }

    // ---------- Jugadores ----------
    fun guardar(j: Jugador) = hacer { guardarJugador(j) }
    fun borrar(j: Jugador) = hacer { borrarJugador(j); j.foto?.let { Fotos.borrar(it) } }

    // ---------- Partidos ----------
    fun guardar(p: Partido) = hacer(true) { guardarPartido(p) }

    /** Crea un partido y devuelve su id (para abrirlo enseguida). */
    fun crearPartido(p: Partido, alTerminar: (Long) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = dao.insertarPartido(p)
            Notificador.reprogramar(getApplication())
            launch(Dispatchers.Main) { alTerminar(id) }
        }
    }

    fun borrar(p: Partido) = hacer(true) { borrarPartidoCompleto(p) }
    fun guardar(a: Asistencia) = hacer { guardarAsistencia(a) }
    fun agregarEvento(e: EventoPartido) = hacer { agregarEvento(e) }
    fun quitarEvento(e: EventoPartido) = hacer { quitarEvento(e) }

    // ---------- Liga ----------
    fun guardar(e: EquipoLiga) = hacer { guardarEquipo(e) }
    fun borrar(e: EquipoLiga) = hacer { borrarEquipo(e) }
    fun guardar(r: ResultadoLiga) = hacer { guardarResultado(r) }
    fun borrar(r: ResultadoLiga) = hacer { borrarResultado(r) }

    // ---------- Caja ----------
    fun guardar(m: MovimientoCaja) = hacer { guardarMovimiento(m) }
    fun borrar(m: MovimientoCaja) = hacer { borrarMovimiento(m) }
    fun guardar(c: Cuota) = hacer { guardarCuota(c) }
    fun borrar(c: Cuota) = hacer { borrarCuotaCompleta(c) }
    fun guardar(p: PagoCuota) = hacer { guardarPagoCuota(p) }

    // ---------- Entrenamientos ----------
    fun guardarEntrenamiento(e: Entrenamiento, jugadores: List<Long>) = hacer { guardarEntrenamientoConAsistencia(e, jugadores) }
    fun borrar(e: Entrenamiento) = hacer { borrarEntrenamientoCompleto(e) }
}
