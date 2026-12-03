package com.kevs.mionce

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Preferencias del equipo y de la app. */
class Ajustes(context: Context) {
    private val sp = context.getSharedPreferences("once_ajustes", Context.MODE_PRIVATE)

    var equipo by mutableStateOf(sp.getString("equipo", "FC Tlacoapa") ?: "FC Tlacoapa"); private set
    var escudo by mutableStateOf(sp.getString("escudo", null)); private set
    var paleta by mutableIntStateOf(sp.getInt("paleta", 0)); private set
    var tema by mutableStateOf(sp.getString("tema", "Oscuro") ?: "Oscuro"); private set
    var colorPorSeccion by mutableStateOf(sp.getBoolean("colorSeccion", true)); private set
    var arbitraje by mutableStateOf(sp.getFloat("arbitraje", 0f).toDouble()); private set
    var amarillas by mutableIntStateOf(sp.getInt("amarillas", 3)); private set
    var avisos by mutableStateOf(sp.getBoolean("avisos", true)); private set

    fun cambiarEquipo(v: String) { equipo = v; sp.edit().putString("equipo", v).apply() }
    fun cambiarEscudo(v: String?) { escudo = v; sp.edit().putString("escudo", v).apply() }
    fun cambiarPaleta(v: Int) { paleta = v; sp.edit().putInt("paleta", v).apply() }
    fun cambiarTema(v: String) { tema = v; sp.edit().putString("tema", v).apply() }
    fun cambiarColorPorSeccion(v: Boolean) { colorPorSeccion = v; sp.edit().putBoolean("colorSeccion", v).apply() }
    fun cambiarArbitraje(v: Double) { arbitraje = v; sp.edit().putFloat("arbitraje", v.toFloat()).apply() }
    fun cambiarAmarillas(v: Int) { amarillas = v; sp.edit().putInt("amarillas", v).apply() }
    fun cambiarAvisos(v: Boolean) { avisos = v; sp.edit().putBoolean("avisos", v).apply() }

    // ---------- Cronómetro del partido en vivo (se guarda aunque cierres la app) ----------
    var vivoPartido by mutableLongStateOf(sp.getLong("vivoPartido", 0L)); private set
    var vivoInicio by mutableLongStateOf(sp.getLong("vivoInicio", 0L)); private set       // 0 = en pausa
    var vivoAcumulado by mutableLongStateOf(sp.getLong("vivoAcumulado", 0L)); private set

    private fun guardarCrono() {
        sp.edit().putLong("vivoPartido", vivoPartido).putLong("vivoInicio", vivoInicio).putLong("vivoAcumulado", vivoAcumulado).apply()
    }

    fun transcurrido(partidoId: Long, ahora: Long = System.currentTimeMillis()): Long =
        if (vivoPartido != partidoId) 0L else vivoAcumulado + if (vivoInicio > 0) ahora - vivoInicio else 0L

    fun corriendo(partidoId: Long): Boolean = vivoPartido == partidoId && vivoInicio > 0

    fun iniciar(partidoId: Long) {
        if (vivoPartido != partidoId) { vivoPartido = partidoId; vivoAcumulado = 0L }
        if (vivoInicio == 0L) vivoInicio = System.currentTimeMillis()
        guardarCrono()
    }

    fun pausar(partidoId: Long) {
        if (vivoPartido == partidoId && vivoInicio > 0) {
            vivoAcumulado += System.currentTimeMillis() - vivoInicio
            vivoInicio = 0L
            guardarCrono()
        }
    }

    fun reiniciar(partidoId: Long, minutos: Int = 0) {
        vivoPartido = partidoId
        vivoAcumulado = minutos * 60_000L
        vivoInicio = 0L
        guardarCrono()
    }
}
