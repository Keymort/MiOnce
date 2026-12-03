package com.kevs.mionce.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kevs.mionce.Ajustes
import com.kevs.mionce.MainActivity
import com.kevs.mionce.R
import com.kevs.mionce.data.AppDatabase
import com.kevs.mionce.util.Fmt
import java.time.LocalDate
import java.time.ZoneId

/** Recordatorios de partido: la noche anterior y 2 horas antes. */
object Notificador {
    private const val CANAL = "once_partidos"

    fun crearCanal(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL, "Partidos", NotificationManager.IMPORTANCE_HIGH).apply { description = "Recordatorios de partidos" }
        )
    }

    fun puedeNotificar(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Se revisa con puedeNotificar()
    fun mostrar(ctx: Context, id: Int, titulo: String, texto: String) {
        if (!puedeNotificar(ctx)) return
        val abrir = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(id, n) } catch (_: SecurityException) {}
    }

    private fun pendiente(ctx: Context, codigo: Int, titulo: String = "", texto: String = ""): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, codigo,
            Intent(ctx, AlarmaReceiver::class.java).putExtra("titulo", titulo).putExtra("texto", texto).putExtra("id", codigo),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    suspend fun reprogramar(ctx: Context) {
        val app = ctx.applicationContext
        val am = app.getSystemService(AlarmManager::class.java)
        val prefs = app.getSharedPreferences("once_alarmas", Context.MODE_PRIVATE)
        prefs.getStringSet("codigos", emptySet())?.forEach { c -> c.toIntOrNull()?.let { am.cancel(pendiente(app, it)) } }
        val nuevos = mutableSetOf<String>()
        if (!Ajustes(app).avisos) { prefs.edit().putStringSet("codigos", nuevos).apply(); return }

        val ahora = System.currentTimeMillis()
        val hoy = Fmt.hoy()
        val zona = ZoneId.systemDefault()
        AppDatabase.get(app).dao().partidosLista().filter { !it.jugado && it.fecha in hoy..(hoy + 30) }.forEach { p ->
            val dia = LocalDate.ofEpochDay(p.fecha)
            val texto = buildString {
                append(if (p.local) "Local" else "Visitante")
                p.hora?.let { append(" · ").append(Fmt.hora(it)) }
                if (p.cancha.isNotBlank()) append(" · ").append(p.cancha)
            }
            val visperas = dia.minusDays(1).atStartOfDay(zona).plusHours(20).toInstant().toEpochMilli()
            if (visperas > ahora) {
                val c = "V${p.id}".hashCode()
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, visperas, pendiente(app, c, "Mañana juegan vs ${p.rival}", texto))
                nuevos += c.toString()
            }
            val h = p.hora
            if (h != null) {
                val antes = dia.atStartOfDay(zona).plusMinutes((h - 120).toLong()).toInstant().toEpochMilli()
                if (antes > ahora) {
                    val c = "H${p.id}".hashCode()
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, antes, pendiente(app, c, "Partido en 2 horas vs ${p.rival}", texto))
                    nuevos += c.toString()
                }
            }
        }
        prefs.edit().putStringSet("codigos", nuevos).apply()
    }

    internal fun desdeIntent(ctx: Context, intent: Intent) {
        val titulo = intent.getStringExtra("titulo") ?: return
        mostrar(ctx, intent.getIntExtra("id", 2), titulo, intent.getStringExtra("texto") ?: "")
    }
}
