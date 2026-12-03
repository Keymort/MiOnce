package com.kevs.mionce.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.kevs.mionce.util.Fmt

/* Componentes reutilizables con el estilo formal de la app. */

const val DIA_MS = 86_400_000L

@Composable
fun Encabezado(
    titulo: String,
    subtitulo: String? = null,
    onBack: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = if (onBack != null) 4.dp else 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Regresar") }
        }
        Column(Modifier.weight(1f)) {
            Text(
                titulo,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        acciones()
    }
}

@Composable
fun Seccion(
    titulo: String,
    modifier: Modifier = Modifier,
    accion: String? = null,
    onAccion: () -> Unit = {},
    contenido: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (accion != null) {
                    Text(
                        accion,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onAccion)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            contenido()
        }
    }
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, contenido: @Composable ColumnScope.() -> Unit) {
    val m = modifier.fillMaxWidth()
    val colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val elevacion = CardDefaults.cardElevation(defaultElevation = 1.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = m, shape = RoundedCornerShape(20.dp), colors = colores, elevation = elevacion) {
            Column(Modifier.padding(16.dp), content = contenido)
        }
    } else {
        Card(modifier = m, shape = RoundedCornerShape(20.dp), colors = colores, elevation = elevacion) {
            Column(Modifier.padding(16.dp), content = contenido)
        }
    }
}

@Composable
fun Vacio(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
fun Etiqueta(texto: String, color: Color = MaterialTheme.colorScheme.secondary) {
    Text(
        texto,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
fun Dato(etiqueta: String, valor: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun LineaInfo(etiqueta: String, valor: String) {
    if (valor.isBlank()) return
    Column(Modifier.padding(vertical = 3.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Progreso(valor: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    LinearProgressIndicator(
        progress = { valor.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
}

/** Barra horizontal simple para reportes (etiqueta, valor y proporción). */
@Composable
fun BarraValor(etiqueta: String, valor: String, proporcion: Float, color: Color = MaterialTheme.colorScheme.primary) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row {
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(4.dp))
        Progreso(proporcion, color = color)
    }
}

/** Pestañas tipo píldora. */
@Composable
fun Pestanas(opciones: List<String>, seleccion: String, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        opciones.forEach { o ->
            val activa = o == seleccion
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (activa) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(o) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    o,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (activa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (activa) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ChipsSelector(opciones: List<String>, seleccion: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opciones.forEach { o ->
            FilterChip(selected = o == seleccion, onClick = { onSelect(o) }, label = { Text(o) })
        }
    }
}

@Composable
fun <T> Selector(
    etiqueta: String,
    opciones: List<T>,
    seleccion: T,
    texto: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = texto(seleccion),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable { abierto = true }
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { o ->
                DropdownMenuItem(text = { Text(texto(o)) }, onClick = { onSelect(o); abierto = false })
            }
        }
    }
}

@Composable
fun OpcionSelector(etiqueta: String, opciones: List<String>, seleccion: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Selector(etiqueta, opciones, seleccion, { it }, onSelect, modifier)
}

@Composable
fun Campo(
    valor: String,
    onChange: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    unaLinea: Boolean = true,
    numerico: Boolean = false,
    prefijo: String? = null
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onChange,
        label = { Text(etiqueta) },
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 2,
        prefix = if (prefijo != null) {
            { Text(prefijo) }
        } else null,
        keyboardOptions = if (numerico) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        modifier = modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoFecha(
    etiqueta: String,
    fecha: Long?,
    onChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    opcional: Boolean = false
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = fecha?.let { Fmt.larga(it) } ?: "Sin fecha",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            trailingIcon = {
                if (opcional && fecha != null) {
                    IconButton(onClick = { onChange(null) }) { Icon(Icons.Filled.Close, "Quitar fecha") }
                } else {
                    Icon(Icons.Outlined.CalendarMonth, null)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(end = 52.dp)
                .clickable { abierto = true }
        )
    }
    if (abierto) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = (fecha ?: Fmt.hoy()) * DIA_MS)
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { onChange(Math.floorDiv(it, DIA_MS)) }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = estado)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoHora(
    etiqueta: String,
    hora: Int?,
    onChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    opcional: Boolean = true
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = hora?.let { Fmt.hora(it) } ?: "Sin hora",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            trailingIcon = {
                if (opcional && hora != null) {
                    IconButton(onClick = { onChange(null) }) { Icon(Icons.Filled.Close, "Quitar hora") }
                } else {
                    Icon(Icons.Outlined.Schedule, null)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(end = 52.dp)
                .clickable { abierto = true }
        )
    }
    if (abierto) {
        val inicial = hora ?: (9 * 60)
        val estado = rememberTimePickerState(initialHour = inicial / 60, initialMinute = inicial % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { abierto = false },
            title = { Text(etiqueta) },
            text = { TimeInput(state = estado) },
            confirmButton = {
                TextButton(onClick = { onChange(estado.hour * 60 + estado.minute); abierto = false }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun Interruptor(texto: String, valor: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onChange(!valor) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onChange)
    }
}

@Composable
fun Subtitulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun FormularioDialogo(
    titulo: String,
    onDismiss: () -> Unit,
    onGuardar: () -> Unit,
    puedeGuardar: Boolean = true,
    onBorrar: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    var confirmarBorrar by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        title = { Text(titulo) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = contenido
            )
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = puedeGuardar) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                if (onBorrar != null) {
                    TextButton(onClick = { confirmarBorrar = true }) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
    if (confirmarBorrar && onBorrar != null) {
        Confirmar(
            titulo = "¿Eliminar?",
            texto = "Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar",
            onConfirmar = { confirmarBorrar = false; onBorrar() },
            onDismiss = { confirmarBorrar = false }
        )
    }
}

@Composable
fun Confirmar(
    titulo: String,
    texto: String,
    textoConfirmar: String = "Aceptar",
    textoCancelar: String = "Cancelar",
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit,
    onCancelar: () -> Unit = onDismiss
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(textoConfirmar) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(textoCancelar) } }
    )
}

/** Fila de días de la semana para seleccionar (rutinas). */
@Composable
fun SelectorDias(seleccion: Set<Int>, onChange: (Set<Int>) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("L", "M", "M", "J", "V", "S", "D").forEachIndexed { i, d ->
            val dia = i + 1
            val activo = dia in seleccion
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onChange(if (activo) seleccion - dia else seleccion + dia) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    d,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (activo) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
