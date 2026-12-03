package com.kevs.mionce.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Recibe la alarma y muestra la notificación. */
class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notificador.desdeIntent(context, intent)
    }
}

/** Al reiniciar el teléfono, las alarmas se borran: aquí se vuelven a programar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Notificador.reprogramar(context)
            } finally {
                pendiente.finish()
            }
        }
    }
}
