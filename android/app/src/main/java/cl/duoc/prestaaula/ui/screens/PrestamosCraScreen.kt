@file:OptIn(ExperimentalLayoutApi::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import cl.duoc.prestaaula.data.estaAtrasado
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.data.model.Usuario
import cl.duoc.prestaaula.ui.components.CampoSelector
import cl.duoc.prestaaula.ui.components.DialogoCondicion
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.IconoTipo
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.components.SelectorCondicion
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.ui.theme.ColoresEstado
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.PrestamosCraViewModel

// Pantalla principal del encargado CRA: entregas del dia, prestamos activos y prestamo directo
@Composable
fun PrestamosCraScreen(vm: PrestamosCraViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val entregas by vm.entregasHoy.collectAsStateWithLifecycle()
    val activos by vm.activos.collectAsStateWithLifecycle()
    val disponibles by vm.disponibles.collectAsStateWithLifecycle()
    val docentes by vm.docentes.collectAsStateWithLifecycle()

    var aEntregar by remember { mutableStateOf<ReservaDetalle?>(null) }
    var aRecibir by remember { mutableStateOf<PrestamoDetalle?>(null) }
    var directo by remember { mutableStateOf(false) }

    // Primero van los que el docente aviso que devolvio y despues los atrasados
    val activosOrdenados = activos.sortedWith(
        compareByDescending<PrestamoDetalle> { it.prestamo.devolucionAvisada != null }
            .thenByDescending { it.estaAtrasado() }
            .thenBy { it.prestamo.retiro }
    )
    val atrasados = activos.count { it.estaAtrasado() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Etiqueta("Por entregar hoy: ${entregas.size}", ColoresEstado.azul)
                    Etiqueta("Prestados: ${activos.size}", ColoresEstado.naranjo)
                    if (atrasados > 0) Etiqueta("Atrasados: $atrasados", ColoresEstado.rojo)
                }
            }
            item { TituloSeccion("Entregas de hoy (reservas)") }
            if (entregas.isEmpty()) item { EstadoVacio("No hay reservas pendientes de retiro hoy.") }
            items(entregas, key = { "r${it.reserva.id}" }) { r -> TarjetaEntrega(r) { aEntregar = r } }

            item { TituloSeccion("Préstamos activos") }
            if (activosOrdenados.isEmpty()) item { EstadoVacio("Todos los equipos están en el CRA.") }
            items(activosOrdenados, key = { "p${it.prestamo.id}" }) { p -> TarjetaActivo(p) { aRecibir = p } }
        }
        ExtendedFloatingActionButton(
            onClick = { directo = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Préstamo directo") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }

    // Al entregar solo se permite buen estado o con observaciones, un equipo dañado no deberia salir
    aEntregar?.let { r ->
        DialogoCondicion(
            titulo = "Entregar ${r.codigoEquipo}",
            descripcion = "A ${r.nombreDocente} · ${r.reserva.curso}\n${Horario.rango(r.reserva.bloqueInicio, r.reserva.bloqueFin)}",
            textoBoton = "Entregar",
            opciones = listOf(Condicion.BUENO, Condicion.CON_OBSERVACIONES),
            onCerrar = { aEntregar = null },
            onConfirmar = { c, o, _ -> vm.entregar(r, c, o) { aEntregar = null } }
        )
    }
    // Al recibir se muestran todas las condiciones posibles
    aRecibir?.let { p ->
        DialogoCondicion(
            titulo = "Recibir ${p.codigoEquipo}",
            descripcion = "Prestado a ${p.nombreDocente} (${p.prestamo.curso}) desde ${Fechas.fechaHora(p.prestamo.retiro)}.\nRevisa el equipo antes de confirmar: quedará registrado a nombre del docente.",
            textoBoton = "Registrar devolución",
            opciones = Condicion.entries,
            onCerrar = { aRecibir = null },
            conFoto = true,
            onConfirmar = { c, o, foto -> vm.recibir(p, c, o, foto) { aRecibir = null } }
        )
    }
    if (directo) {
        DialogoPrestamoDirecto(
            equipos = disponibles,
            docentes = docentes,
            onCerrar = { directo = false },
            onConfirmar = { e, d, curso, hasta, c, o -> vm.prestamoDirecto(e.id, d.id, curso, hasta, c, o) { directo = false } }
        )
    }
}

@Composable
private fun TarjetaEntrega(r: ReservaDetalle, onEntregar: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoTipo(r.tipoEquipo)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${r.codigoEquipo} · ${r.tipoEquipo}", style = MaterialTheme.typography.titleSmall)
                Text("${r.nombreDocente} · ${r.reserva.curso}", style = MaterialTheme.typography.bodySmall)
                Text(Horario.rango(r.reserva.bloqueInicio, r.reserva.bloqueFin), style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onEntregar) { Text("Entregar") }
        }
    }
}

@Composable
private fun TarjetaActivo(p: PrestamoDetalle, onRecibir: () -> Unit) {
    val atrasado = p.estaAtrasado()
    // Si el docente ya aviso la devolucion, la tarjeta se pinta de otro color para destacarla
    val colores = if (p.prestamo.devolucionAvisada != null)
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    else CardDefaults.cardColors()
    Card(Modifier.fillMaxWidth(), colors = colores) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoTipo(p.tipoEquipo)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${p.codigoEquipo} · ${p.tipoEquipo}", style = MaterialTheme.typography.titleSmall)
                    Text("${p.nombreDocente} · ${p.prestamo.curso}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Retiro ${Fechas.fechaHora(p.prestamo.retiro)}" +
                            (p.bloqueFinReserva?.let { " · hasta ${Horario.bloque(it).fin}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(onClick = onRecibir) { Text("Recibir") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.prestamo.devolucionAvisada != null) Etiqueta("Docente avisó devolución", ColoresEstado.azul)
                if (atrasado) Etiqueta("Atrasado", ColoresEstado.rojo)
                if (p.prestamo.retiroConfirmado) Etiqueta("Retiro confirmado por docente", ColoresEstado.verde)
            }
        }
    }
}

// Formulario para prestar un equipo sin reserva previa, parte desde el bloque actual
@Composable
private fun DialogoPrestamoDirecto(
    equipos: List<Equipo>,
    docentes: List<Usuario>,
    onCerrar: () -> Unit,
    onConfirmar: (Equipo, Usuario, String, Int, Condicion, String) -> Unit
) {
    val inicio = remember { Horario.bloqueActual() ?: Horario.ultimo }
    var equipo by remember { mutableStateOf<Equipo?>(null) }
    var docente by remember { mutableStateOf<Usuario?>(null) }
    var curso by remember { mutableStateOf("") }
    var hasta by remember { mutableIntStateOf(inicio) }
    var condicion by remember { mutableStateOf(Condicion.BUENO) }
    var obs by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Préstamo directo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoSelector("Equipo disponible", equipo?.let { "${it.codigoInterno} · ${it.tipo}" }, equipos, { "${it.codigoInterno} · ${it.tipo} ${it.marca}" }) { equipo = it }
                CampoSelector("Docente responsable", docente?.nombre, docentes, { it.nombre }) { docente = it }
                OutlinedTextField(
                    value = curso, onValueChange = { curso = it },
                    label = { Text("Curso") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Text("Hasta el bloque", style = MaterialTheme.typography.labelLarge)
                // Los bloques que ya pasaron quedan deshabilitados
                SelectorBloques(inicio..hasta, onTocar = { if (it >= inicio) hasta = it }, habilitado = { it >= inicio })
                Text(Horario.rango(inicio, hasta), style = MaterialTheme.typography.bodySmall)
                Text("Estado al entregar", style = MaterialTheme.typography.labelLarge)
                SelectorCondicion(listOf(Condicion.BUENO, Condicion.CON_OBSERVACIONES), condicion) { condicion = it }
                OutlinedTextField(
                    value = obs, onValueChange = { obs = it },
                    label = { Text(if (condicion == Condicion.BUENO) "Observaciones (opcional)" else "Observaciones (obligatorio)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val e = equipo
            val d = docente
            Button(
                onClick = { if (e != null && d != null) onConfirmar(e, d, curso, hasta, condicion, obs) },
                enabled = e != null && d != null && curso.isNotBlank() && (condicion == Condicion.BUENO || obs.isNotBlank())
            ) { Text("Entregar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
