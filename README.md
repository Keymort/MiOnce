# Mi Once

App para administrar a tu equipo de fútbol 11 (por defecto **FC Tlacoapa**, el nombre se cambia en Ajustes).

## Cómo abrirla
1. Descomprime el .zip.
2. Android Studio › **File › Open** › carpeta `MiOnce`.
3. Espera el *Gradle Sync* y presiona **Run ▶**. Requiere Android 8.0 o superior.

## Secciones

| Pestaña | Qué hace |
|---|---|
| **Inicio** | Escudo, posición en la liga, racha, PJ-G-E-P-GF-GC, próximo partido con cuenta regresiva, bajas (suspendidos y lesionados), último resultado, goleador y caja. |
| **Plantilla** | Jugadores con foto, número, posiciones, pie hábil, teléfono y estado. Calificación tipo FIFA calculada con su rendimiento. Ficha con tarjeta, estadísticas, historial y lo que debe. Entrenamientos con asistencia. |
| **Partidos** | Calendario de Liga, Copa y Amistosos. Cada partido tiene: **Resumen** (marcador, goles, tarjetas, votación del mejor jugador, convocatoria para WhatsApp), **Alineación** (7 formaciones, toca para elegir o arrastra para intercambiar, banca, imagen para WhatsApp), **En vivo** (cronómetro, goles, asistencias, tarjetas y cambios por minuto) y **Arbitraje** (quién fue, cuota editable y cuánto dio cada uno). |
| **Liga** | Tabla de posiciones (tus partidos de liga cuentan solos; los demás resultados se capturan por jornada), equipos de la liga y estadísticas: efectividad, goles por partido, goleadores, asistencias, tarjetas, racha e historial contra cada rival. |
| **Caja** | Saldo del equipo (arbitrajes y cooperaciones se registran solos), deudas por jugador con recordatorio por WhatsApp, movimientos (uniformes, balones, inscripción…) y cuotas por jugador con exentos. |

## Arbitraje
- Se define un arbitraje predeterminado en Ajustes; en cada jornada puedes cambiar el total.
- La cuota se divide automáticamente entre los que fueron, o puedes poner una **cuota fija**.
- En la pestaña *Arbitraje* del partido marcas quién fue y tocas el monto para registrar **cuánto dio**. Lo que falte queda como deuda del jugador.

## Suspensiones
Un jugador queda suspendido para el siguiente partido si lo expulsaron o si llegó al número de amarillas configurado (3 por defecto, se cambia en Ajustes).

## Temas
Predeterminado: **negro con azul** (Argentina visitante), en modo oscuro. Hay 6 temas más modo claro/oscuro y color por sección.

## Arquitectura
Kotlin · Jetpack Compose (Material 3) · MVVM (`OnceViewModel`) · Room · Navigation Compose.
