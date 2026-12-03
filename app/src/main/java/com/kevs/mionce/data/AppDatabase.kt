package com.kevs.mionce.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Jugador::class, Partido::class, Asistencia::class, EventoPartido::class,
        EquipoLiga::class, ResultadoLiga::class, MovimientoCaja::class, Cuota::class, PagoCuota::class,
        Entrenamiento::class, AsistenciaEntreno::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): OnceDao

    companion object {
        const val NOMBRE = "mi_once.db"

        @Volatile
        private var INSTANCIA: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCIA ?: synchronized(this) {
                INSTANCIA ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NOMBRE)
                    .setJournalMode(JournalMode.TRUNCATE)
                    .build()
                    .also { INSTANCIA = it }
            }

        fun cerrar() {
            synchronized(this) {
                INSTANCIA?.close()
                INSTANCIA = null
            }
        }
    }
}
