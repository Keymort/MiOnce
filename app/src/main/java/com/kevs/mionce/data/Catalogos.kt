package com.kevs.mionce.data

/** Una posición en la cancha: x de 0 (izquierda) a 1, y de 0 (ataque) a 1 (portería propia). */
data class Puesto(val rol: String, val x: Float, val y: Float)

object Cat {
    val posiciones = listOf("Portero", "Defensa", "Medio", "Delantero")
    val abreviatura = mapOf("Portero" to "POR", "Defensa" to "DEF", "Medio" to "MED", "Delantero" to "DEL")
    val pies = listOf("Derecho", "Izquierdo", "Ambos")
    val estadosJugador = listOf("Disponible", "Lesionado", "Suspendido", "No disponible")
    val tiposPartido = listOf("Liga", "Amistoso", "Copa")
    val convocatorias = listOf("Va", "Duda", "No va")
    val categoriasIngreso = listOf("Abono de jugador", "Cuota", "Patrocinio", "Multa", "Rifa o venta", "Otro")
    val categoriasGasto = listOf("Arbitraje extra", "Inscripción", "Uniformes", "Balones", "Botiquín", "Cancha", "Convivio", "Otro")

    private fun fila(rol: String, y: Float, vararg xs: Float) = xs.map { Puesto(rol, it, y) }
    private val portero = listOf(Puesto("POR", 0.5f, 0.9f))

    /** Formaciones de fútbol 11 con la posición de cada jugador. */
    val formaciones: Map<String, List<Puesto>> = linkedMapOf(
        "4-4-2" to portero + fila("DEF", 0.72f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("MED", 0.47f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("DEL", 0.2f, 0.35f, 0.65f),
        "4-3-3" to portero + fila("DEF", 0.72f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("MED", 0.48f, 0.25f, 0.5f, 0.75f) + fila("DEL", 0.2f, 0.15f, 0.5f, 0.85f),
        "4-2-3-1" to portero + fila("DEF", 0.73f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("MCD", 0.56f, 0.35f, 0.65f) + fila("MCO", 0.36f, 0.15f, 0.5f, 0.85f) + fila("DEL", 0.15f, 0.5f),
        "3-5-2" to portero + fila("DEF", 0.73f, 0.25f, 0.5f, 0.75f) + fila("MED", 0.48f, 0.08f, 0.29f, 0.5f, 0.71f, 0.92f) + fila("DEL", 0.2f, 0.35f, 0.65f),
        "3-4-3" to portero + fila("DEF", 0.73f, 0.25f, 0.5f, 0.75f) + fila("MED", 0.48f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("DEL", 0.2f, 0.15f, 0.5f, 0.85f),
        "5-3-2" to portero + fila("DEF", 0.72f, 0.08f, 0.29f, 0.5f, 0.71f, 0.92f) + fila("MED", 0.47f, 0.25f, 0.5f, 0.75f) + fila("DEL", 0.2f, 0.35f, 0.65f),
        "4-1-4-1" to portero + fila("DEF", 0.74f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("MCD", 0.58f, 0.5f) + fila("MED", 0.4f, 0.12f, 0.37f, 0.63f, 0.88f) + fila("DEL", 0.16f, 0.5f)
    )

    fun puestos(formacion: String): List<Puesto> = formaciones[formacion] ?: formaciones.getValue("4-4-2")
}
