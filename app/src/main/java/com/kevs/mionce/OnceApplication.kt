package com.kevs.mionce

import android.app.Application
import com.kevs.mionce.notify.Notificador

class OnceApplication : Application() {
    lateinit var ajustes: Ajustes
        private set

    override fun onCreate() {
        super.onCreate()
        ajustes = Ajustes(this)
        Notificador.crearCanal(this)
    }
}
