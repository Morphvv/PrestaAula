@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.model.TipoConStock
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.IconoTipo
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.StockViewModel

private enum class Accion { AGREGAR, QUITAR }

@Composable
fun StockScreen(
    onVolver: () -> Unit,
    vm: StockViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val tipos by vm.tipos.collectAsStateWithLifecycle()
    var nuevoTipo by remember { mutableStateOf(false) }
    var movimiento by remember { mutableStateOf<Pair<TipoConStock, Accion>?>(null) }
    var aEliminar by remember { mutableStateOf<TipoConStock?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Productos y stock") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { nuevoTipo = true }) { Icon(Icons.Filled.Add, contentDescription = "Agregar producto") }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tipos.isEmpty()) item { EstadoVacio("No hay productos registrados") }
            items(tipos, key = { it.tipo.id }) { t ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconoTipo(t.tipo.nombre)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${t.tipo.nombre} · ${t.tipo.prefijo}", style = MaterialTheme.typography.titleSmall)
                                Text("${t.total} en inventario · ${t.disponibles} disponibles", style = MaterialTheme.typography.bodySmall)
                            }
                            if (t.total == 0) {
                                IconButton(onClick = { aEliminar = t }) { Icon(Icons.Filled.Delete, contentDescription = "Eliminar producto") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { movimiento = t to Accion.AGREGAR }) { Text("+ Stock") }
                            OutlinedButton(onClick = { movimiento = t to Accion.QUITAR }, enabled = t.disponibles > 0) { Text("− Stock") }
                        }
                    }
                }
            }
        }
    }

    if (nuevoTipo) {
        var nombre by remember { mutableStateOf("") }
        var prefijo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { nuevoTipo = false },
            title = { Text("Nuevo producto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                    OutlinedTextField(
                        prefijo, { prefijo = it.filter(Char::isLetter).take(4).uppercase() },
                        label = { Text("Prefijo del código (ej: NB)") }, singleLine = true
                    )
                }
            },
            confirmButton = { Button(onClick = { vm.crearTipo(nombre, prefijo) { nuevoTipo = false } }) { Text("Agregar") } },
            dismissButton = { TextButton(onClick = { nuevoTipo = false }) { Text("Cancelar") } }
        )
    }

    movimiento?.let { (t, accion) ->
        var cantidad by remember { mutableStateOf("1") }
        var marca by remember { mutableStateOf("") }
        var modelo by remember { mutableStateOf("") }
        val cerrar = { movimiento = null }
        AlertDialog(
            onDismissRequest = cerrar,
            title = { Text(if (accion == Accion.AGREGAR) "Agregar ${t.tipo.nombre}" else "Quitar ${t.tipo.nombre}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        cantidad, { cantidad = it.filter(Char::isDigit).take(2) }, label = { Text("Cantidad") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (accion == Accion.AGREGAR) {
                        OutlinedTextField(marca, { marca = it }, label = { Text("Marca") }, singleLine = true)
                        OutlinedTextField(modelo, { modelo = it }, label = { Text("Modelo (opcional)") }, singleLine = true)
                    } else {
                        Text(
                            "Se quitan unidades disponibles. Las que tienen historial quedan dadas de baja.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val n = cantidad.toIntOrNull() ?: 0
                    if (accion == Accion.AGREGAR) vm.agregarStock(t.tipo.nombre, n, marca, modelo, cerrar)
                    else vm.quitarStock(t.tipo.nombre, n, cerrar)
                }) { Text(if (accion == Accion.AGREGAR) "Agregar" else "Quitar") }
            },
            dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
        )
    }

    aEliminar?.let { t ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text("¿Eliminar ${t.tipo.nombre}?") },
            text = { Text("El producto dejará de aparecer en el inventario.") },
            confirmButton = { Button(onClick = { vm.eliminarTipo(t.tipo.id); aEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}
