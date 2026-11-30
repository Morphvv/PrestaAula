package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.model.Usuario
import cl.duoc.prestaaula.ui.components.DialogoConfirmacion
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MenuDesplegable
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.PersonasViewModel

@Composable
fun PersonasScreen(vm: PersonasViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val personas by vm.personas.collectAsStateWithLifecycle()
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()
    val filtroRol by vm.filtroRol.collectAsStateWithLifecycle()
    val conteo by vm.conteo.collectAsStateWithLifecycle()
    var agregando by remember { mutableStateOf(false) }
    var aQuitar by remember { mutableStateOf<Usuario?>(null) }
    var aEditar by remember { mutableStateOf<Usuario?>(null) }
    var confirmacion by remember { mutableStateOf<Pair<String, String>?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { vm.busqueda.value = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Buscar por nombre o correo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                val roles = listOf<Rol?>(null) + Rol.entries
                MenuDesplegable(
                    etiqueta = "Categoría",
                    valor = filtroRol?.let { "${it.etiqueta} (${conteo[it] ?: 0})" } ?: "Todas (${conteo.values.sum()})",
                    opciones = roles,
                    textoOpcion = { r -> r?.let { "${it.etiqueta} (${conteo[it] ?: 0})" } ?: "Todas (${conteo.values.sum()})" },
                    modifier = Modifier.fillMaxWidth()
                ) { vm.filtroRol.value = it }
            }
            if (personas.isEmpty()) item { EstadoVacio("No se encontraron personas") }
            items(personas, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.nombre, style = MaterialTheme.typography.titleSmall)
                            Text(p.correo, style = MaterialTheme.typography.bodySmall)
                            Text(p.rol.etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { aEditar = p }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar persona")
                        }
                        if (!vm.esUsuarioActual(p.id)) {
                            IconButton(onClick = { aQuitar = p }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Quitar persona")
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(onClick = { agregando = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.PersonAdd, contentDescription = "Agregar persona")
        }
    }

    if (agregando) {
        FormularioPersona(
            titulo = "Agregar persona",
            textoBoton = "Agregar",
            onCerrar = { agregando = false }
        ) { nombre, correo, pin, rol ->
            vm.crear(nombre, correo, pin, rol) {
                agregando = false
                confirmacion = "Persona agregada" to "${nombre.trim()} fue registrado como ${rol.etiqueta}."
            }
        }
    }

    aEditar?.let { p ->
        FormularioPersona(
            titulo = "Editar persona",
            textoBoton = "Guardar",
            inicial = p,
            puedeCambiarRol = !vm.esUsuarioActual(p.id),
            onCerrar = { aEditar = null }
        ) { nombre, correo, pin, rol ->
            vm.actualizar(p.id, nombre, correo, pin, rol) {
                aEditar = null
                confirmacion = "Cambios guardados" to "Los datos de ${nombre.trim()} fueron actualizados."
            }
        }
    }

    confirmacion?.let { (titulo, mensaje) ->
        DialogoConfirmacion(titulo, mensaje) { confirmacion = null }
    }

    aQuitar?.let { p ->
        AlertDialog(
            onDismissRequest = { aQuitar = null },
            title = { Text("¿Quitar a ${p.nombre}?") },
            text = { Text("Ya no podrá ingresar a la aplicación. Su historial de préstamos se conserva.") },
            confirmButton = { Button(onClick = { vm.eliminar(p.id); aQuitar = null }) { Text("Quitar") } },
            dismissButton = { TextButton(onClick = { aQuitar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FormularioPersona(
    titulo: String,
    textoBoton: String,
    onCerrar: () -> Unit,
    inicial: Usuario? = null,
    puedeCambiarRol: Boolean = true,
    onConfirmar: (String, String, String, Rol) -> Unit
) {
    var nombre by remember { mutableStateOf(inicial?.nombre.orEmpty()) }
    var correo by remember { mutableStateOf(inicial?.correo.orEmpty()) }
    var pin by remember { mutableStateOf("") }
    var rol by remember { mutableStateOf(inicial?.rol ?: Rol.DOCENTE) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(
                    correo, { correo = it }, label = { Text("Correo") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                if (puedeCambiarRol) {
                    MenuDesplegable(
                        etiqueta = "Rol",
                        valor = rol.etiqueta,
                        opciones = Rol.entries,
                        textoOpcion = { it.etiqueta }
                    ) { rol = it }
                }
                OutlinedTextField(
                    pin, { pin = it.filter(Char::isDigit).take(10) },
                    label = { Text(if (inicial == null) "PIN" else "Nuevo PIN (opcional)") },
                    supportingText = if (inicial != null) {
                        { Text("Déjalo vacío para mantener el actual") }
                    } else null,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            }
        },
        confirmButton = { Button(onClick = { onConfirmar(nombre, correo, pin, rol) }) { Text(textoBoton) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
