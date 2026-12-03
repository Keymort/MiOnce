package com.kevs.mionce.ui.ajustes

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.mionce.Ajustes
import com.kevs.mionce.Respaldo
import com.kevs.mionce.data.*
import com.kevs.mionce.notify.Notificador
import com.kevs.mionce.ui.*
import com.kevs.mionce.ui.theme.Area
import com.kevs.mionce.ui.theme.Paletas
import com.kevs.mionce.util.Compartir
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.vm.OnceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.system.exitProcess

@Composable
fun AjustesScreen(vm: OnceViewModel, ajustes: Ajustes, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val partidos by vm.partidos.collectAsStateWithLifecycle()
    val resultados by vm.resultados.collectAsStateWithLifecycle()
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val jugadores by vm.jugadores.collectAsStateWithLifecycle()
    val movs by vm.caja.collectAsStateWithLifecycle()
    val asistencias by vm.asistencias.collectAsStateWithLifecycle()
    val pagos by vm.pagosCuota.collectAsStateWithLifecycle()

    var equipo by remember { mutableStateOf(ajustes.equipo) }
    var arbitraje by remember { mutableStateOf(if (ajustes.arbitraje > 0) ajustes.arbitraje.toString() else "") }
    var restaurarUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var restaurado by remember { mutableStateOf(false) }
    var permiso by remember { mutableStateOf(Notificador.puedeNotificar(ctx)) }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permiso = it; vm.reprogramarAlarmas() }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { Respaldo.exportar(ctx, uri) }
            Toast.makeText(ctx, if (ok) "Respaldo guardado" else "No se pudo guardar", Toast.LENGTH_SHORT).show()
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restaurarUri = uri }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            val ids = partidos.filter { it.jugado }.map { it.id }.toSet()
            val goleadores = eventos.filter { it.tipo == "Gol" && it.partidoId in ids }.mapNotNull { it.jugadorId }.groupingBy { it }.eachCount()
                .mapNotNull { (id, n) -> jugadores.find { it.id == id }?.let { (it.apodo.ifBlank { it.nombre }) to n } }.sortedByDescending { it.second }
            val ok = withContext(Dispatchers.IO) {
                Compartir.pdfTemporada(ctx, uri, ajustes.equipo, partidos, tablaPosiciones(ajustes.equipo, partidos, resultados, equipos),
                    goleadores, resumenCaja(movs, partidos, asistencias, pagos))
            }
            Toast.makeText(ctx, if (ok) "Reporte guardado" else "No se pudo guardar", Toast.LENGTH_SHORT).show()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Ajustes", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Seccion("Equipo") {
                Campo(equipo, { equipo = it; if (it.isNotBlank()) ajustes.cambiarEquipo(it.trim()) }, "Nombre del equipo")
                Spacer(Modifier.height(6.dp))
                CampoFoto("Escudo del equipo", ajustes.escudo) { ajustes.cambiarEscudo(it) }
            }
            Seccion("Apariencia") {
                Subtitulo("Tema (colores)")
                Spacer(Modifier.height(6.dp))
                Paletas.forEachIndexed { i, p ->
                    val activa = ajustes.paleta == i
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
                            .border(if (activa) 2.dp else 1.dp, if (activa) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable { ajustes.cambiarPaleta(i) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(p.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Area.entries.forEach { a -> Box(Modifier.padding(start = 4.dp).size(18.dp).clip(CircleShape).background(p.color(a))) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Interruptor("Color distinto en cada sección", ajustes.colorPorSeccion) { ajustes.cambiarColorPorSeccion(it) }
                Subtitulo("Modo")
                ChipsSelector(listOf("Oscuro", "Claro", "Sistema"), ajustes.tema, { ajustes.cambiarTema(it) })
            }
            Seccion("Reglas del equipo") {
                CampoDinero(arbitraje, { arbitraje = it; ajustes.cambiarArbitraje(Fmt.numero(it) ?: 0.0) }, "Arbitraje predeterminado por partido")
                Text("Se usa al crear cada partido; puedes cambiarlo en cada jornada.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Subtitulo("Amarillas para suspensión")
                ChipsSelector(listOf("2", "3", "4", "5", "Sin regla"), if (ajustes.amarillas == 0) "Sin regla" else ajustes.amarillas.toString(),
                    { ajustes.cambiarAmarillas(it.toIntOrNull() ?: 0) })
            }
            Seccion("Avisos") {
                if (!permiso && Build.VERSION.SDK_INT >= 33) {
                    Text("Las notificaciones están desactivadas.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Permitir notificaciones") }
                }
                Interruptor("Recordatorio de partidos (la noche anterior y 2 h antes)", ajustes.avisos) {
                    ajustes.cambiarAvisos(it); vm.reprogramarAlarmas()
                }
            }
            Seccion("Reportes y respaldo") {
                OutlinedButton(onClick = { pdf.launch("mi_once_temporada_${LocalDate.now()}.pdf") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Reporte PDF de la temporada")
                }
                OutlinedButton(onClick = { exportar.launch("mi_once_respaldo_${LocalDate.now()}.zip") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Backup, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Exportar respaldo (datos y fotos)")
                }
                OutlinedButton(onClick = { importar.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Restaurar respaldo")
                }
            }
            Text("Mi Once 1.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(24.dp))
        }
    }

    restaurarUri?.let { uri ->
        Confirmar(
            titulo = "Restaurar respaldo",
            texto = "Se reemplazarán todos los datos actuales por los del archivo. ¿Continuar?",
            textoConfirmar = "Restaurar",
            onConfirmar = {
                restaurarUri = null
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { Respaldo.importar(ctx, uri) }
                    if (ok) restaurado = true else Toast.makeText(ctx, "El archivo no es un respaldo válido", Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { restaurarUri = null }
        )
    }
    if (restaurado) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Datos restaurados") },
            text = { Text("La app se cerrará. Vuelve a abrirla para ver tu información.") },
            confirmButton = { TextButton(onClick = { (ctx as? Activity)?.finishAffinity(); exitProcess(0) }) { Text("Cerrar app") } }
        )
    }
}
