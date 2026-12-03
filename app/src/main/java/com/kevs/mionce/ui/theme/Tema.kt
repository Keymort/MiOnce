package com.kevs.mionce.ui.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat

/* Temas inspirados en uniformes. El predeterminado: negro con azul (Argentina visitante). */

enum class Area { Inicio, Plantilla, Partidos, Liga, Caja }

data class Paleta(
    val nombre: String,
    val inicio: Color,
    val plantilla: Color,
    val partidos: Color,
    val liga: Color,
    val caja: Color
) {
    fun color(a: Area): Color = when (a) {
        Area.Inicio -> inicio
        Area.Plantilla -> plantilla
        Area.Partidos -> partidos
        Area.Liga -> liga
        Area.Caja -> caja
    }

    val todos: List<Color> get() = listOf(inicio, plantilla, partidos, liga, caja)
}

val Paletas = listOf(
    Paleta("Argentina visitante (negro y azul)", Color(0xFF2563EB), Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFF0EA5E9)),
    Paleta("Albiceleste", Color(0xFF3B82C4), Color(0xFF6CACE4), Color(0xFF1E40AF), Color(0xFF0EA5E9), Color(0xFF2563EB)),
    Paleta("Verde cancha", Color(0xFF15803D), Color(0xFF16A34A), Color(0xFF166534), Color(0xFF0F766E), Color(0xFF65A30D)),
    Paleta("Rojo pasión", Color(0xFFDC2626), Color(0xFFB91C1C), Color(0xFFE11D48), Color(0xFFEA580C), Color(0xFF9F1239)),
    Paleta("Oro y negro", Color(0xFFCA8A04), Color(0xFFB45309), Color(0xFFA16207), Color(0xFFD97706), Color(0xFF92400E)),
    Paleta("Morado y negro", Color(0xFF7C3AED), Color(0xFF6D28D9), Color(0xFF9333EA), Color(0xFF4F46E5), Color(0xFFA855F7))
)

fun mezclar(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)

private val Negro = Color(0xFF05070D)
private val Gris = Color(0xFF6B7280)

fun esquema(semilla: Color, oscuro: Boolean): ColorScheme = if (!oscuro) {
    lightColorScheme(
        primary = semilla, onPrimary = Color.White,
        primaryContainer = mezclar(semilla, Color.White, 0.84f), onPrimaryContainer = mezclar(semilla, Negro, 0.6f),
        secondary = mezclar(semilla, Gris, 0.45f), onSecondary = Color.White,
        secondaryContainer = mezclar(semilla, Color.White, 0.9f), onSecondaryContainer = mezclar(semilla, Negro, 0.65f),
        tertiary = Color(0xFFB45309), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF451A03),
        background = mezclar(semilla, Color.White, 0.95f), onBackground = Color(0xFF0F172A),
        surface = Color.White, onSurface = Color(0xFF0F172A),
        surfaceVariant = mezclar(semilla, Color.White, 0.9f), onSurfaceVariant = Color(0xFF5B6470),
        surfaceTint = semilla,
        outline = mezclar(semilla, Gris, 0.7f), outlineVariant = mezclar(semilla, Color.White, 0.82f),
        error = Color(0xFFDC2626), onError = Color.White,
        errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = mezclar(semilla, Color.White, 0.97f),
        surfaceContainer = mezclar(semilla, Color.White, 0.94f),
        surfaceContainerHigh = mezclar(semilla, Color.White, 0.92f),
        surfaceContainerHighest = mezclar(semilla, Color.White, 0.89f)
    )
} else {
    // Fondo casi negro con un toque del color: como el uniforme negro con azul.
    val p = mezclar(semilla, Color.White, 0.25f)
    darkColorScheme(
        primary = p, onPrimary = Color.White,
        primaryContainer = mezclar(semilla, Negro, 0.55f), onPrimaryContainer = mezclar(semilla, Color.White, 0.8f),
        secondary = mezclar(p, Gris, 0.35f), onSecondary = Negro,
        secondaryContainer = mezclar(semilla, Negro, 0.72f), onSecondaryContainer = mezclar(semilla, Color.White, 0.8f),
        tertiary = Color(0xFFFCD34D), onTertiary = Color(0xFF451A03),
        tertiaryContainer = Color(0xFF78350F), onTertiaryContainer = Color(0xFFFEF3C7),
        background = mezclar(semilla, Negro, 0.95f), onBackground = Color(0xFFE5E7EB),
        surface = mezclar(semilla, Negro, 0.9f), onSurface = Color(0xFFE5E7EB),
        surfaceVariant = mezclar(semilla, Negro, 0.82f), onSurfaceVariant = Color(0xFFA7B0BC),
        surfaceTint = p,
        outline = mezclar(semilla, Gris, 0.6f), outlineVariant = mezclar(semilla, Negro, 0.76f),
        error = Color(0xFFF87171), onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF7F1D1D), onErrorContainer = Color(0xFFFEE2E2),
        surfaceContainerLowest = mezclar(semilla, Negro, 0.97f),
        surfaceContainerLow = mezclar(semilla, Negro, 0.92f),
        surfaceContainer = mezclar(semilla, Negro, 0.89f),
        surfaceContainerHigh = mezclar(semilla, Negro, 0.86f),
        surfaceContainerHighest = mezclar(semilla, Negro, 0.83f)
    )
}

private val base = Typography()
private val Tipografia = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
)

data class Estilo(val oscuro: Boolean, val paleta: Paleta)

val LocalEstilo = compositionLocalOf { Estilo(true, Paletas[0]) }

@Composable
fun OnceTheme(semilla: Color, estilo: Estilo, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val ctrl = WindowCompat.getInsetsController(window, view)
            ctrl.isAppearanceLightStatusBars = !estilo.oscuro
            ctrl.isAppearanceLightNavigationBars = !estilo.oscuro
        }
    }
    CompositionLocalProvider(LocalEstilo provides estilo) {
        MaterialTheme(colorScheme = esquema(semilla, estilo.oscuro), typography = Tipografia, content = content)
    }
}

/** Degradado tipo uniforme: del negro al color del área. */
@Composable
fun degradado(): Brush {
    val oscuro = LocalEstilo.current.oscuro
    val p = MaterialTheme.colorScheme.primary
    return if (oscuro) Brush.linearGradient(listOf(Color(0xFF0A0E18), mezclar(p, Color.Black, 0.25f)))
    else Brush.linearGradient(listOf(p, mezclar(p, Color.Black, 0.45f)))
}

object Tonos {
    @Composable fun oscuro(): Boolean = LocalEstilo.current.oscuro
    @Composable fun ganado(): Color = if (oscuro()) Color(0xFF4ADE80) else Color(0xFF15803D)
    @Composable fun empate(): Color = if (oscuro()) Color(0xFFFBBF24) else Color(0xFFB45309)
    @Composable fun perdido(): Color = if (oscuro()) Color(0xFFF87171) else Color(0xFFDC2626)
    @Composable fun ingreso(): Color = ganado()
    @Composable fun gasto(): Color = perdido()
    @Composable fun aviso(): Color = empate()
    val amarilla = Color(0xFFFACC15)
    val roja = Color(0xFFEF4444)
    val pasto = Color(0xFF1F7A3A)
    val pastoClaro = Color(0xFF238C43)

    @Composable
    fun resultado(r: String): Color = when (r) {
        "G" -> ganado()
        "E" -> empate()
        else -> perdido()
    }

    @Composable
    fun serie(): List<Color> = LocalEstilo.current.paleta.todos +
        listOf(Color(0xFFF59E0B), Color(0xFF64748B), Color(0xFFEC4899), Color(0xFF84CC16))
}
