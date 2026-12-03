package com.kevs.mionce.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kevs.mionce.Ajustes
import com.kevs.mionce.notify.Notificador
import com.kevs.mionce.ui.ajustes.AjustesScreen
import com.kevs.mionce.ui.caja.CajaScreen
import com.kevs.mionce.ui.inicio.InicioScreen
import com.kevs.mionce.ui.liga.LigaScreen
import com.kevs.mionce.ui.partidos.PartidoScreen
import com.kevs.mionce.ui.partidos.PartidosScreen
import com.kevs.mionce.ui.plantilla.JugadorScreen
import com.kevs.mionce.ui.plantilla.PlantillaScreen
import com.kevs.mionce.ui.theme.Area
import com.kevs.mionce.ui.theme.Estilo
import com.kevs.mionce.ui.theme.OnceTheme
import com.kevs.mionce.ui.theme.Paletas
import com.kevs.mionce.vm.OnceViewModel

private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector, val area: Area)

private val pestanas = listOf(
    Pestana("inicio", "Inicio", Icons.Outlined.Home, Area.Inicio),
    Pestana("plantilla", "Plantilla", Icons.Outlined.Groups, Area.Plantilla),
    Pestana("partidos", "Partidos", Icons.Outlined.SportsSoccer, Area.Partidos),
    Pestana("liga", "Liga", Icons.Outlined.EmojiEvents, Area.Liga),
    Pestana("caja", "Caja", Icons.Outlined.Payments, Area.Caja)
)

private fun areaDe(ruta: String?): Area = when {
    ruta == null -> Area.Inicio
    ruta.startsWith("plantilla") || ruta.startsWith("jugador") -> Area.Plantilla
    ruta.startsWith("partido") -> Area.Partidos
    ruta.startsWith("liga") -> Area.Liga
    ruta.startsWith("caja") -> Area.Caja
    else -> Area.Inicio
}

@Composable
fun OnceRaiz(ajustes: Ajustes) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val ruta = entrada?.destination?.route
    val paleta = Paletas.getOrElse(ajustes.paleta) { Paletas[0] }
    val objetivo = if (ajustes.colorPorSeccion) paleta.color(areaDe(ruta)) else paleta.inicio
    val semilla by animateColorAsState(objetivo, animationSpec = tween(450), label = "semilla")
    val oscuro = when (ajustes.tema) {
        "Claro" -> false
        "Sistema" -> isSystemInDarkTheme()
        else -> true
    }
    OnceTheme(semilla, Estilo(oscuro, paleta)) {
        OnceApp(nav, ruta, ajustes)
    }
}

@Composable
private fun OnceApp(nav: NavHostController, ruta: String?, ajustes: Ajustes) {
    val vm: OnceViewModel = viewModel()
    val ctx = LocalContext.current
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.reprogramarAlarmas() }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Notificador.puedeNotificar(ctx)) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        vm.reprogramarAlarmas()
    }

    val irA: (String) -> Unit = { destino ->
        if (pestanas.any { it.ruta == destino }) {
            nav.navigate(destino) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else nav.navigate(destino) { launchSingleTop = true }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                pestanas.forEach { p ->
                    NavigationBarItem(
                        selected = areaDe(ruta) == p.area && ruta != "ajustes",
                        onClick = { irA(p.ruta) },
                        icon = { Icon(p.icono, p.titulo) },
                        label = { Text(p.titulo, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(padding)) {
            composable("inicio") { InicioScreen(vm, ajustes, irA) }
            composable("plantilla") { PlantillaScreen(vm, ajustes) { id -> nav.navigate("jugador/$id") } }
            composable("partidos") { PartidosScreen(vm, ajustes) { id -> nav.navigate("partido/$id") } }
            composable("liga") { LigaScreen(vm, ajustes) }
            composable("caja") { CajaScreen(vm, ajustes) }
            composable("ajustes") { AjustesScreen(vm, ajustes) { nav.popBackStack() } }
            composable("jugador/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                JugadorScreen(e.arguments?.getLong("id") ?: 0L, vm, ajustes) { nav.popBackStack() }
            }
            composable("partido/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                PartidoScreen(e.arguments?.getLong("id") ?: 0L, vm, ajustes) { nav.popBackStack() }
            }
        }
    }
}
