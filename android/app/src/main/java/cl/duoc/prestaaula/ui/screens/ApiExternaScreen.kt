@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.ProductoDto
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MenuDesplegable
import cl.duoc.prestaaula.viewmodel.ApiExternaViewModel
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.EstadoConsulta
import java.util.Locale

@Composable
fun ApiExternaScreen(
    onVolver: () -> Unit,
    vm: ApiExternaViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API externa EduForal") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = pestana) {
                Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Equipos") })
                Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Productos") })
            }
            if (pestana == 0) EquiposExternos(vm) else ProductosExternos(vm)
        }
    }
}

@Composable
private fun EquiposExternos(vm: ApiExternaViewModel) {
    val estado by vm.equipos.collectAsStateWithLifecycle()
    val busqueda by vm.busquedaEquipos.collectAsStateWithLifecycle()
    val disponible by vm.disponible.collectAsStateWithLifecycle()
    val idConsulta by vm.idConsulta.collectAsStateWithLifecycle()
    val detalle by vm.detalle.collectAsStateWithLifecycle()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CampoBusqueda(busqueda, "Buscar equipo por nombre", { vm.busquedaEquipos.value = it }, vm::cargarEquipos)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = disponible == null, onClick = { vm.elegirDisponible(null) }, label = { Text("Todos") })
                FilterChip(selected = disponible == true, onClick = { vm.elegirDisponible(true) }, label = { Text("Disponibles") })
                FilterChip(selected = disponible == false, onClick = { vm.elegirDisponible(false) }, label = { Text("No disponibles") })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = idConsulta,
                    onValueChange = { vm.idConsulta.value = it.filter(Char::isDigit).take(9) },
                    label = { Text("Consultar por ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.consultarId() }),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = vm::consultarId) { Text("Consultar") }
            }
        }
        contenidoSegunEstado(estado, "No se encontraron equipos", vm::cargarEquipos) { lista ->
            items(lista, key = { it.id }) { e -> TarjetaEquipoExterno(e) }
        }
    }

    detalle?.let { d ->
        AlertDialog(
            onDismissRequest = vm::cerrarDetalle,
            title = { Text("Equipo ID ${idConsulta.trim()}") },
            text = {
                when (d) {
                    EstadoConsulta.Cargando -> CircularProgressIndicator()
                    is EstadoConsulta.Datos -> TarjetaEquipoExterno(d.valor)
                    is EstadoConsulta.Error -> Text(d.mensaje)
                    EstadoConsulta.Vacio -> Text("Sin datos")
                }
            },
            confirmButton = { TextButton(onClick = vm::cerrarDetalle) { Text("Cerrar") } }
        )
    }
}

@Composable
private fun ProductosExternos(vm: ApiExternaViewModel) {
    val estado by vm.productos.collectAsStateWithLifecycle()
    val busqueda by vm.busquedaProductos.collectAsStateWithLifecycle()
    val categoria by vm.categoria.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    val tipos by vm.tipos.collectAsStateWithLifecycle()
    var aImportar by remember { mutableStateOf<ProductoDto?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CampoBusqueda(busqueda, "Buscar producto por nombre", { vm.busquedaProductos.value = it }, vm::cargarProductos)
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = categoria == null, onClick = { vm.elegirCategoria(null) }, label = { Text("Todas") })
                categorias.forEach { c ->
                    FilterChip(selected = c == categoria, onClick = { vm.elegirCategoria(c) }, label = { Text(c) })
                }
            }
        }
        contenidoSegunEstado(estado, "No se encontraron productos", vm::cargarProductos) { lista ->
            items(lista, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.nombre, style = MaterialTheme.typography.titleSmall)
                        Text("${p.categoria} · ${precio(p.precio)}", style = MaterialTheme.typography.bodySmall)
                        Text(p.descripcion, style = MaterialTheme.typography.bodySmall)
                        if (vm.puedeImportar) {
                            Button(onClick = { aImportar = p }, modifier = Modifier.fillMaxWidth()) { Text("Agregar al inventario") }
                        }
                    }
                }
            }
        }
    }

    aImportar?.let { p ->
        DialogoImportar(p, tipos, onCerrar = { aImportar = null }) { tipo, cantidad, marca ->
            vm.importar(p, tipo, cantidad, marca) { aImportar = null }
        }
    }
}

private fun <T> LazyListScope.contenidoSegunEstado(
    estado: EstadoConsulta<List<T>>,
    textoVacio: String,
    onReintentar: () -> Unit,
    datos: LazyListScope.(List<T>) -> Unit
) {
    when (estado) {
        EstadoConsulta.Cargando -> item {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        EstadoConsulta.Vacio -> item { EstadoVacio(textoVacio) }
        is EstadoConsulta.Error -> item {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(estado.mensaje)
                OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
            }
        }
        is EstadoConsulta.Datos -> datos(estado.valor)
    }
}

@Composable
private fun CampoBusqueda(valor: String, texto: String, onCambio: (String) -> Unit, onBuscar: () -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = { onCambio(it.take(80)) },
        placeholder = { Text(texto) },
        singleLine = true,
        trailingIcon = { IconButton(onClick = onBuscar) { Icon(Icons.Filled.Search, contentDescription = "Buscar") } },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onBuscar() }),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TarjetaEquipoExterno(e: EquipoDto) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("#${e.id} · ${e.nombre}", style = MaterialTheme.typography.titleSmall)
            Text(
                if (e.disponible) "Disponible" else "No disponible",
                color = if (e.disponible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelLarge
            )
            Text("Ubicación: ${e.ubicacion ?: "Sin ubicación"}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DialogoImportar(
    producto: ProductoDto,
    tipos: List<String>,
    onCerrar: () -> Unit,
    onConfirmar: (String, Int, String) -> Unit
) {
    var tipo by remember { mutableStateOf(tipos.firstOrNull().orEmpty()) }
    var cantidad by remember { mutableStateOf("1") }
    var marca by remember { mutableStateOf("Genérico") }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Agregar al inventario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(producto.nombre, style = MaterialTheme.typography.bodyMedium)
                if (tipos.isEmpty()) {
                    Text("Primero crea un tipo de equipo en «Equipos y stock».", style = MaterialTheme.typography.bodySmall)
                } else {
                    MenuDesplegable(etiqueta = "Tipo de equipo", valor = tipo, opciones = tipos, textoOpcion = { it }) { tipo = it }
                }
                OutlinedTextField(marca, { marca = it }, label = { Text("Marca") }, singleLine = true)
                OutlinedTextField(
                    cantidad, { cantidad = it.filter(Char::isDigit).take(2) }, label = { Text("Cantidad") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmar(tipo, cantidad.toIntOrNull() ?: 0, marca) }, enabled = tipos.isNotEmpty()) { Text("Agregar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

private fun precio(valor: Int) = "$" + String.format(Locale.forLanguageTag("es-CL"), "%,d", valor)
