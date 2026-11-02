package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.IconoTipo
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.components.SelectorFecha
import cl.duoc.prestaaula.ui.theme.ColoresEstado
import cl.duoc.prestaaula.ui.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.ui.viewmodel.DisponibilidadViewModel
import cl.duoc.prestaaula.ui.viewmodel.FilaDisponibilidad
import java.time.LocalDate

// Pantalla donde se consulta que equipos estan libres en una fecha y bloque, y el docente reserva
@Composable
fun DisponibilidadScreen(vm: DisponibilidadViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val fecha by vm.fecha.collectAsStateWithLifecycle()
    val bloques by vm.bloques.collectAsStateWithLifecycle()
    val tipo by vm.tipo.collectAsStateWithLifecycle()
    val tipos by vm.tipos.collectAsStateWithLifecycle()
    val filas by vm.filas.collectAsStateWithLifecycle()
    var aReservar by remember { mutableStateOf<Equipo?>(null) }
    // Solo el docente ve el boton Reservar, los otros roles solo consultan
    val esDocente = usuario?.rol == Rol.DOCENTE

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Cuándo lo necesitas?", style = MaterialTheme.typography.titleMedium)
                    SelectorFecha(fecha, vm::cambiarFecha)
                    SelectorBloques(bloques, vm::tocarBloque)
                    Text(Horario.rango(bloques.first, bloques.last), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Toca un bloque y luego otro para elegir un rango.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = tipo == null, onClick = { vm.cambiarTipo(null) }, label = { Text("Todos") })
                tipos.forEach { t ->
                    FilterChip(selected = tipo == t, onClick = { vm.cambiarTipo(t) }, label = { Text(t) })
                }
            }
        }
        item {
            Text(
                "${filas.count { it.disponible }} de ${filas.size} equipos libres en ese horario",
                style = MaterialTheme.typography.labelLarge
            )
        }
        if (filas.isEmpty()) item { EstadoVacio("No hay equipos para este filtro") }
        items(filas, key = { it.equipo.id }) { fila ->
            TarjetaDisponibilidad(fila, mostrarReservar = esDocente) { aReservar = fila.equipo }
        }
    }

    aReservar?.let { equipo ->
        DialogoReserva(
            equipo = equipo,
            fecha = fecha,
            bloques = bloques,
            sugerir = { vm.cursoSugerido() },
            onCerrar = { aReservar = null },
            onConfirmar = { curso -> vm.reservar(equipo, curso) { aReservar = null } }
        )
    }
}

@Composable
private fun TarjetaDisponibilidad(fila: FilaDisponibilidad, mostrarReservar: Boolean, onReservar: () -> Unit) {
    val e = fila.equipo
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoTipo(e.tipo)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${e.codigoInterno} · ${e.tipo}", style = MaterialTheme.typography.titleSmall)
                Text("${e.marca} ${e.modelo}".trim(), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                val color = when {
                    fila.disponible -> ColoresEstado.verde
                    fila.esMia -> ColoresEstado.azul
                    else -> ColoresEstado.rojo
                }
                Etiqueta(fila.detalle, color)
            }
            if (mostrarReservar && fila.disponible) {
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = onReservar) { Text("Reservar") }
            }
        }
    }
}

@Composable
private fun DialogoReserva(
    equipo: Equipo,
    fecha: LocalDate,
    bloques: IntRange,
    sugerir: suspend () -> String,
    onCerrar: () -> Unit,
    onConfirmar: (String) -> Unit
) {
    var curso by remember { mutableStateOf("") }
    var sugerido by remember { mutableStateOf(false) }
    // Al abrir el dialogo se rellena el curso con el que tiene el docente en su horario
    LaunchedEffect(equipo.id) {
        val s = sugerir()
        if (curso.isBlank() && s.isNotBlank()) { curso = s; sugerido = true }
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Reservar ${equipo.codigoInterno}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${equipo.tipo} ${equipo.marca} ${equipo.modelo}".trim(), style = MaterialTheme.typography.bodyMedium)
                Text(Fechas.larga(fecha), style = MaterialTheme.typography.bodyMedium)
                Text(Horario.rango(bloques.first, bloques.last), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = curso,
                    onValueChange = { curso = it; sugerido = false },
                    label = { Text("Curso") },
                    placeholder = { Text("Ej: 7° Básico A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (sugerido) Text(
                    "Sugerido según tu horario",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { Button(onClick = { onConfirmar(curso) }, enabled = curso.isNotBlank()) { Text("Reservar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
