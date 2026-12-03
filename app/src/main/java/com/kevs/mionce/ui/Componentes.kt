package com.kevs.mionce.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevs.mionce.data.Jugador
import com.kevs.mionce.ui.theme.Tonos
import com.kevs.mionce.ui.theme.degradado
import com.kevs.mionce.util.Fmt
import com.kevs.mionce.util.Fotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Modificador con franjas diagonales sutiles (efecto uniforme). */
fun Modifier.franjas(): Modifier = this.drawBehind {
    val paso = size.width / 7f
    var x = -size.height
    while (x < size.width + size.height) {
        drawLine(Color.White.copy(alpha = 0.05f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = paso * 0.35f)
        x += paso
    }
}

@Composable
fun TarjetaHeroe(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    contenido: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(degradado())
            .franjas()
            .padding(20.dp)
    ) {
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(4.dp))
        Text(valor, style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        CompositionLocalProvider(LocalContentColor provides Color.White) { contenido() }
    }
}

@Composable
fun DatoHeroe(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
        Text(valor, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun IconoCirculo(icono: ImageVector, color: Color = MaterialTheme.colorScheme.primary, tamano: Dp = 40.dp) {
    Box(Modifier.size(tamano).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(icono, null, tint = color, modifier = Modifier.size(tamano * 0.55f))
    }
}

@Composable
fun AccionRapida(texto: String, icono: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconoCirculo(icono, tamano = 46.dp)
        Spacer(Modifier.height(6.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
fun Leyenda(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CampoDinero(valor: String, onChange: (String) -> Unit, etiqueta: String, modifier: Modifier = Modifier) {
    Campo(valor, { v -> onChange(v.filter { it.isDigit() || it == '.' }) }, etiqueta, modifier, numerico = true, prefijo = "$ ")
}

@Composable
fun rememberFoto(ruta: String?, maxLado: Int = 600): Bitmap? {
    val estado = produceState<Bitmap?>(initialValue = null, ruta) {
        value = if (ruta == null) null else withContext(Dispatchers.IO) { Fotos.cargar(ruta, maxLado) }
    }
    return estado.value
}

/** Foto circular del jugador; si no tiene, muestra su número. */
@Composable
fun FotoJugador(j: Jugador?, tamano: Dp = 44.dp, borde: Color? = null) {
    val bmp = rememberFoto(j?.foto, 300)
    Box(
        Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .then(if (borde != null) Modifier.border(2.dp, borde, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                j?.numero?.toString() ?: j?.nombre?.take(1)?.uppercase() ?: "?",
                color = Color.White, fontWeight = FontWeight.Bold,
                fontSize = (tamano.value * 0.38f).sp, textAlign = TextAlign.Center
            )
        }
    }
}

/** Círculo de resultado G/E/P. */
@Composable
fun BolitaResultado(r: String, tamano: Dp = 26.dp) {
    Box(Modifier.size(tamano).clip(CircleShape).background(Tonos.resultado(r)), contentAlignment = Alignment.Center) {
        Text(r, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

/** Tarjeta (amarilla/roja) pequeña. */
@Composable
fun TarjetaColor(color: Color) {
    Box(Modifier.size(width = 12.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

@Composable
fun CampoFoto(etiqueta: String, ruta: String?, onChange: (String?) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cargando by remember { mutableStateOf(false) }
    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            cargando = true
            scope.launch(Dispatchers.IO) {
                val nueva = Fotos.guardar(ctx, uri)
                withContext(Dispatchers.Main) { cargando = false; if (nueva != null) onChange(nueva) }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val bmp = rememberFoto(ruta, 300)
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(CircleShape))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(etiqueta, style = MaterialTheme.typography.labelLarge)
            Text(if (cargando) "Guardando…" else if (ruta == null) "Opcional" else "Foto lista", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (ruta != null) TextButton(onClick = { onChange(null) }) { Text("Quitar") }
        IconButton(onClick = { elegir.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Icon(Icons.Outlined.AddAPhoto, "Elegir foto", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Marcador grande: nuestro equipo vs rival. */
@Composable
fun Marcador(nuestro: String, rival: String, gf: Int?, gc: Int?, local: Boolean, modifier: Modifier = Modifier) {
    val izq = if (local) nuestro else rival
    val der = if (local) rival else nuestro
    val gi = if (local) gf else gc
    val gd = if (local) gc else gf
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(izq, style = MaterialTheme.typography.titleSmall, color = Color.White, textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            if (gi == null || gd == null) "vs" else "$gi - $gd",
            style = MaterialTheme.typography.headlineLarge, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp)
        )
        Text(der, style = MaterialTheme.typography.titleSmall, color = Color.White, textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

fun fechaHora(fecha: Long, hora: Int?): String = Fmt.relativa(fecha) + (hora?.let { " · " + Fmt.hora(it) } ?: "")
