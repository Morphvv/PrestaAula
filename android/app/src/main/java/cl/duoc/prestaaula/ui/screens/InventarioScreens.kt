@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Fotos
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.ui.components.DialogoConfirmacion
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.IconoTipo
import cl.duoc.prestaaula.ui.components.MenuDesplegable
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.ui.theme.ColoresEstado
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.EquipoDetalleViewModel
import cl.duoc.prestaaula.viewmodel.EquipoFormViewModel
import cl.duoc.prestaaula.viewmodel.InventarioViewModel

@Composable
fun InventarioScreen(
    puedeEditar: Boolean,
    onAbrirEquipo: (Long) -> Unit,
    onNuevoEquipo: () -> Unit,
    onAbrirStock: () -> Unit,
    onAbrirApiExterna: () -> Unit,
    vm: InventarioViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val equipos by vm.equipos.collectAsStateWithLifecycle()
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()
    val filtro by vm.filtro.collectAsStateWithLifecycle()
    val resumen by vm.resumen.collectAsStateWithLifecycle()
    val filtroTipo by vm.filtroTipo.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (puedeEditar) {
                item {
                    OutlinedButton(onClick = onAbrirStock, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Inventory, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Equipos y stock")
                    }
                }
            }
            item {
                OutlinedButton(onClick = onAbrirApiExterna, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Cloud, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("API externa EduForal")
                }
            }
            item {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { vm.busqueda.value = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Buscar por código, tipo o marca") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val estados = listOf<EstadoEquipo?>(null) + EstadoEquipo.entries
                    MenuDesplegable(
                        etiqueta = "Estado",
                        valor = filtro?.let { "${it.etiqueta} (${resumen[it] ?: 0})" } ?: "Todos (${resumen.values.sum()})",
                        opciones = estados,
                        textoOpcion = { e -> e?.let { "${it.etiqueta} (${resumen[it] ?: 0})" } ?: "Todos (${resumen.values.sum()})" },
                        modifier = Modifier.weight(1f)
                    ) { vm.filtro.value = it }
                    val tipos = listOf<String?>(null) + categorias.keys
                    MenuDesplegable(
                        etiqueta = "Categoría",
                        valor = filtroTipo?.let { "$it (${categorias[it] ?: 0})" } ?: "Todas",
                        opciones = tipos,
                        textoOpcion = { t -> t?.let { "$it (${categorias[it] ?: 0})" } ?: "Todas" },
                        modifier = Modifier.weight(1f)
                    ) { vm.filtroTipo.value = it }
                }
            }
            if (equipos.isEmpty()) item { EstadoVacio("No se encontraron equipos") }
            items(equipos, key = { it.id }) { e -> TarjetaEquipo(e) { onAbrirEquipo(e.id) } }
        }
        if (puedeEditar) {
            FloatingActionButton(onClick = onNuevoEquipo, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Agregar equipo")
            }
        }
    }
}

@Composable
private fun TarjetaEquipo(e: Equipo, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoTipo(e.tipo)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${e.codigoInterno} · ${e.tipo}", style = MaterialTheme.typography.titleSmall)
                Text("${e.marca} ${e.modelo}".trim(), style = MaterialTheme.typography.bodySmall)
            }
            Etiqueta(e.estado.etiqueta, ColoresEstado.equipo(e.estado))
        }
    }
}

@Composable
fun EquipoDetalleScreen(
    onVolver: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: EquipoDetalleViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val equipo by vm.equipo.collectAsStateWithLifecycle()
    val historial by vm.historial.collectAsStateWithLifecycle()
    var confirmarBaja by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(equipo?.codigoInterno ?: "Equipo") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    val e = equipo
                    if (vm.puedeGestionar && e != null) {
                        IconButton(onClick = { onEditar(e.id) }) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                    }
                }
            )
        }
    ) { padding ->
        val e = equipo
        if (e == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val activo = historial.firstOrNull { it.prestamo.devolucion == null }
            val ultimo = historial.firstOrNull()
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconoTipo(e.tipo)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(e.tipo, style = MaterialTheme.typography.titleMedium)
                                    Text("${e.marca} ${e.modelo}".trim(), style = MaterialTheme.typography.bodyMedium)
                                }
                                Etiqueta(e.estado.etiqueta, ColoresEstado.equipo(e.estado))
                            }
                            if (e.notas.isNotBlank()) Text("Notas: ${e.notas}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            when {
                                activo != null -> {
                                    Text("Responsable actual", style = MaterialTheme.typography.labelLarge)
                                    Text(activo.nombreDocente, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${activo.prestamo.curso} · desde ${Fechas.fechaHora(activo.prestamo.retiro)}", style = MaterialTheme.typography.bodySmall)
                                }
                                ultimo != null -> {
                                    Text("Último responsable", style = MaterialTheme.typography.labelLarge)
                                    Text(ultimo.nombreDocente, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val c = ultimo.prestamo.condicionDevolucion
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Devuelto ${ultimo.prestamo.devolucion?.let { Fechas.fechaHora(it) } ?: ""}", style = MaterialTheme.typography.bodySmall)
                                        if (c != null) Etiqueta(c.etiqueta, ColoresEstado.condicion(c))
                                    }
                                }
                                else -> Text("Este equipo aún no registra préstamos.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (vm.puedeGestionar) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (e.estado) {
                                EstadoEquipo.DISPONIBLE -> {
                                    OutlinedButton(onClick = { vm.cambiarEstado(EstadoEquipo.MANTENCION) }) { Text("Enviar a mantención") }
                                    OutlinedButton(onClick = { confirmarBaja = true }) { Text("Dar de baja") }
                                }
                                EstadoEquipo.MANTENCION, EstadoEquipo.EXTRAVIADO -> {
                                    Button(onClick = { vm.cambiarEstado(EstadoEquipo.DISPONIBLE) }) { Text("Marcar disponible") }
                                    OutlinedButton(onClick = { confirmarBaja = true }) { Text("Dar de baja") }
                                }
                                EstadoEquipo.DE_BAJA -> OutlinedButton(onClick = { vm.cambiarEstado(EstadoEquipo.DISPONIBLE) }) { Text("Reactivar") }
                                EstadoEquipo.PRESTADO -> Text(
                                    "Para cambiar su estado, primero registra la devolución en la pestaña Préstamos.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (historial.isEmpty() && e.estado != EstadoEquipo.PRESTADO) {
                                TextButton(onClick = { confirmarEliminar = true }) { Text("Eliminar") }
                            }
                        }
                    }
                }
                item { TituloSeccion("Historial de préstamos (${historial.size})") }
                if (historial.isEmpty()) item { EstadoVacio("Sin movimientos") }
                items(historial, key = { it.prestamo.id }) { TarjetaHistorial(it) }
            }
        }
    }

    if (confirmarBaja) {
        AlertDialog(
            onDismissRequest = { confirmarBaja = false },
            title = { Text("¿Dar de baja el equipo?") },
            text = { Text("Dejará de aparecer como disponible para reservas. El historial se conserva.") },
            confirmButton = { Button(onClick = { vm.cambiarEstado(EstadoEquipo.DE_BAJA); confirmarBaja = false }) { Text("Dar de baja") } },
            dismissButton = { TextButton(onClick = { confirmarBaja = false }) { Text("Cancelar") } }
        )
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("¿Eliminar el equipo?") },
            text = { Text("Se borrará del inventario. Esta acción no se puede deshacer.") },
            confirmButton = { Button(onClick = { confirmarEliminar = false; vm.eliminar(onVolver) }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaHistorial(d: PrestamoDetalle) {
    val p = d.prestamo
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(d.nombreDocente, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                val c = p.condicionDevolucion
                if (c != null) Etiqueta(c.etiqueta, ColoresEstado.condicion(c)) else Etiqueta("En curso", ColoresEstado.azul)
            }
            Text("Curso ${p.curso}", style = MaterialTheme.typography.bodySmall)
            Text("Retiro: ${Fechas.fechaHora(p.retiro)} · ${p.condicionEntrega.etiqueta.lowercase()}", style = MaterialTheme.typography.bodySmall)
            if (p.observacionesEntrega.isNotBlank()) Text("Obs. entrega: ${p.observacionesEntrega}", style = MaterialTheme.typography.bodySmall)
            p.devolucion?.let { Text("Devolución: ${Fechas.fechaHora(it)}", style = MaterialTheme.typography.bodySmall) }
            if (p.observacionesDevolucion.isNotBlank()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Obs. devolución: ${p.observacionesDevolucion}", style = MaterialTheme.typography.bodySmall)
            }
            Fotos.de(p)?.let { foto ->
                AsyncImage(
                    model = foto,
                    contentDescription = "Foto de la devolución",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(180.dp).padding(top = 4.dp).clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

@Composable
fun EquipoFormScreen(
    onVolver: () -> Unit,
    vm: EquipoFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    var saliendo by remember { mutableStateOf(false) }
    if (vm.guardado && !saliendo) {
        DialogoConfirmacion(
            titulo = if (vm.esNuevo) "Equipo agregado" else "Cambios guardados",
            mensaje = if (vm.esNuevo) "${vm.codigo.trim()} se agregó al inventario." else "Los datos de ${vm.codigo.trim()} fueron actualizados.",
            onAceptar = { saliendo = true; onVolver() }
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.esNuevo) "Nuevo equipo" else "Editar equipo") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = vm.codigo, onValueChange = { vm.codigo = it.uppercase() },
                label = { Text("N° de identificación interno") }, placeholder = { Text("Ej: NB-09") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            val tipos by vm.tipos.collectAsStateWithLifecycle()
            val tipoActual = vm.tipo.takeIf { it.isNotBlank() && tipos.none { t -> t.equals(it, ignoreCase = true) } }
            val opcionesTipo: List<String?> = tipos + listOfNotNull(tipoActual) + null
            MenuDesplegable(
                etiqueta = "Tipo de equipo",
                valor = if (vm.otroTipo) "Otro" else vm.tipo.ifBlank { "Seleccionar…" },
                opciones = opcionesTipo,
                textoOpcion = { it ?: "Otro" },
                modifier = Modifier.fillMaxWidth()
            ) { elegido -> if (elegido == null) vm.elegirOtro() else vm.elegirTipo(elegido) }
            if (vm.otroTipo) {
                OutlinedTextField(
                    value = vm.nuevoTipo, onValueChange = { vm.nuevoTipo = it },
                    label = { Text("¿Qué tipo de equipo es?") }, placeholder = { Text("Ej: Impresora") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vm.nuevoPrefijo, onValueChange = { vm.nuevoPrefijo = it.filter(Char::isLetter).take(4).uppercase() },
                    label = { Text("Prefijo del código (ej: IM)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = vm.marca, onValueChange = { vm.marca = it },
                label = { Text("Marca") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = vm.modelo, onValueChange = { vm.modelo = it },
                label = { Text("Modelo (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text("Estado", style = MaterialTheme.typography.labelLarge)
            if (vm.estado == EstadoEquipo.PRESTADO) {
                Text(
                    "El equipo está prestado; su estado cambiará al registrar la devolución.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EstadoEquipo.entries.filter { it != EstadoEquipo.PRESTADO }.forEach { e ->
                        FilterChip(selected = vm.estado == e, onClick = { vm.estado = e }, label = { Text(e.etiqueta) })
                    }
                }
            }
            OutlinedTextField(
                value = vm.notas, onValueChange = { vm.notas = it },
                label = { Text("Notas (accesorios, ubicación, etc.)") }, minLines = 3, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Button(onClick = { vm.guardar() }, enabled = !vm.guardando, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Guardar")
            }
        }
    }
}
