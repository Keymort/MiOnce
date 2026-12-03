package com.kevs.mionce

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kevs.mionce.ui.OnceRaiz

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ajustes = (application as OnceApplication).ajustes
        setContent { OnceRaiz(ajustes) }
    }
}
