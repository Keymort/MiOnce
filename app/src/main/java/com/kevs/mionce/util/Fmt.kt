package com.kevs.mionce.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Utilidades de formato (fechas, horas y dinero) en español de México. */
object Fmt {
    val locale: Locale = Locale.forLanguageTag("es-MX")

    private val fCorta = DateTimeFormatter.ofPattern("d MMM", locale)
    private val fCortaAnio = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    private val fLarga = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale)
    private val fLargaAnio = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", locale)
    private val fMes = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    private val fMesSolo = DateTimeFormatter.ofPattern("MMMM", locale)
    private val moneda = NumberFormat.getCurrencyInstance(locale)

    fun hoy(): Long = LocalDate.now().toEpochDay()

    fun dia(d: Long): LocalDate = LocalDate.ofEpochDay(d)

    fun corta(d: Long): String {
        val f = dia(d)
        return if (f.year == LocalDate.now().year) f.format(fCorta) else f.format(fCortaAnio)
    }

    fun larga(d: Long): String {
        val f = dia(d)
        val txt = if (f.year == LocalDate.now().year) f.format(fLarga) else f.format(fLargaAnio)
        return cap(txt)
    }

    fun mes(m: YearMonth): String = cap(m.atDay(1).format(fMes))

    fun mesSolo(m: YearMonth): String = cap(m.atDay(1).format(fMesSolo))

    fun hora(minutos: Int): String = String.format(Locale.US, "%02d:%02d", minutos / 60, minutos % 60)

    fun dinero(x: Double): String = moneda.format(x)

    /** Dinero compacto para gráficas: $1.2k, $3.4M */
    fun compacto(x: Double): String {
        val a = kotlin.math.abs(x)
        val s = if (x < 0) "-" else ""
        return when {
            a >= 1_000_000 -> s + "$" + String.format(Locale.US, "%.1fM", a / 1_000_000)
            a >= 1_000 -> s + "$" + String.format(Locale.US, "%.1fk", a / 1_000)
            else -> s + "$" + String.format(Locale.US, "%.0f", a)
        }
    }

    fun porcentaje(x: Double): String = String.format(Locale.US, "%.1f%%", x)

    fun relativa(d: Long): String {
        val diff = d - hoy()
        return when {
            diff == 0L -> "Hoy"
            diff == 1L -> "Mañana"
            diff == -1L -> "Ayer"
            diff in 2L..6L -> "En $diff días"
            diff in -6L..-2L -> "Hace ${-diff} días"
            else -> corta(d)
        }
    }

    fun duracion(minutos: Int): String =
        if (minutos < 60) "$minutos min" else if (minutos % 60 == 0) "${minutos / 60} h" else "${minutos / 60} h ${minutos % 60} min"

    fun numero(texto: String): Double? =
        texto.replace(",", "").replace("$", "").trim().toDoubleOrNull()

    fun cap(s: String): String = s.replaceFirstChar { it.titlecase(locale) }
}
