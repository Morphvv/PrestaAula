@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package cl.duoc.prestaaula.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.model.Condicion
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun Etiqueta(texto: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = color.copy(alpha = 0.14f),
        contentColor = color,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(top = 12.dp, bottom = 2.dp)
    )
}

@Composable
fun EstadoVacio(texto: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

fun iconoTipo(tipo: String): ImageVector = when (tipo.lowercase()) {
    "notebook" -> Icons.Filled.Laptop
    "tablet" -> Icons.Filled.TabletAndroid
    "proyector", "cámara documental" -> Icons.Filled.Videocam
    "cable hdmi" -> Icons.Filled.Cable
    "parlante" -> Icons.Filled.Speaker
    else -> Icons.Filled.Devices
}

@Composable
fun IconoTipo(tipo: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(iconoTipo(tipo), contentDescription = tipo, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
fun <T> CampoSelector(
    etiqueta: String,
    valor: String?,
    opciones: List<T>,
    textoOpcion: (T) -> String,
    modifier: Modifier = Modifier,
    onSeleccion: (T) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    OutlinedCard(onClick = { abierto = true }, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor ?: "Seleccionar…", style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (abierto) {
        AlertDialog(
            onDismissRequest = { abierto = false },
            title = { Text(etiqueta) },
            text = {
                if (opciones.isEmpty()) {
                    Text("No hay opciones disponibles")
                } else {
                    Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                        opciones.forEach { o ->
                            Text(
                                textoOpcion(o),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeleccion(o); abierto = false }
                                    .padding(vertical = 14.dp)
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { abierto = false }) { Text("Cerrar") } }
        )
    }
}

@Composable
fun SelectorCondicion(opciones: List<Condicion>, seleccion: Condicion, onCambio: (Condicion) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { c ->
            FilterChip(selected = c == seleccion, onClick = { onCambio(c) }, label = { Text(c.etiqueta) })
        }
    }
}

@Composable
fun SelectorBloques(rango: IntRange, onTocar: (Int) -> Unit, habilitado: (Int) -> Boolean = { true }) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Horario.bloques.forEach { b ->
            FilterChip(
                selected = b.numero in rango,
                onClick = { onTocar(b.numero) },
                enabled = habilitado(b.numero),
                label = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                        Text("B${b.numero}", fontWeight = FontWeight.Bold)
                        Text("${b.inicio}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            )
        }
    }
}

@Composable
fun SelectorFecha(fecha: LocalDate, onCambio: (LocalDate) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    AssistChip(
        onClick = { abierto = true },
        label = { Text(Fechas.larga(fecha)) },
        leadingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) }
    )
    if (abierto) {
        val hoyUtc = Fechas.hoy().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = fecha.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val dia = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).dayOfWeek.value
                    return utcTimeMillis >= hoyUtc && dia <= 5
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let {
                        onCambio(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = estado)
        }
    }
}

@Composable
fun DialogoCondicion(
    titulo: String,
    descripcion: String,
    textoBoton: String,
    opciones: List<Condicion>,
    onCerrar: () -> Unit,
    conFoto: Boolean = false,
    onConfirmar: (Condicion, String, File?) -> Unit
) {
    var condicion by remember { mutableStateOf(Condicion.BUENO) }
    var obs by remember { mutableStateOf("") }
    var foto by remember { mutableStateOf<File?>(null) }
    val requiereObs = condicion != Condicion.BUENO
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(descripcion, style = MaterialTheme.typography.bodyMedium)
                Text("Estado del equipo", style = MaterialTheme.typography.labelLarge)
                SelectorCondicion(opciones, condicion) { condicion = it }
                OutlinedTextField(
                    value = obs,
                    onValueChange = { obs = it },
                    label = { Text(if (requiereObs) "Observaciones (obligatorio)" else "Observaciones (opcional)") },
                    isError = requiereObs && obs.isBlank(),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (conFoto) SelectorFoto(foto) { foto = it }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmar(condicion, obs, foto) }, enabled = !requiereObs || obs.isNotBlank()) {
                Text(textoBoton)
            }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
fun DialogoConfirmacion(titulo: String, mensaje: String, onAceptar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAceptar,
        icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(titulo, textAlign = TextAlign.Center) },
        text = { Text(mensaje, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = onAceptar) { Text("Aceptar") } }
    )
}

@Composable
fun <T> MenuDesplegable(
    etiqueta: String,
    valor: String,
    opciones: List<T>,
    textoOpcion: (T) -> String,
    modifier: Modifier = Modifier,
    onSeleccion: (T) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { o ->
                DropdownMenuItem(
                    text = { Text(textoOpcion(o)) },
                    onClick = { onSeleccion(o); abierto = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
