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
import cl.duoc.prestaaula.data.model.Usuario
import cl.duoc.prestaaula.ui.components.DialogoConfirmacion
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.DocentesViewModel

@Composable
fun DocentesScreen(vm: DocentesViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val docentes by vm.docentes.collectAsStateWithLifecycle()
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
            if (docentes.isEmpty()) item { EstadoVacio("No hay docentes registrados") }
            items(docentes, key = { it.id }) { d ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.nombre, style = MaterialTheme.typography.titleSmall)
                            Text(d.correo, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { aEditar = d }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar docente")
                        }
                        IconButton(onClick = { aQuitar = d }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Quitar docente")
                        }
                    }
                }
            }
        }
        FloatingActionButton(onClick = { agregando = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.PersonAdd, contentDescription = "Agregar docente")
        }
    }

    if (agregando) {
        FormularioDocente(
            titulo = "Agregar docente",
            textoBoton = "Agregar",
            onCerrar = { agregando = false }
        ) { nombre, correo, pin ->
            vm.crear(nombre, correo, pin) {
                agregando = false
                confirmacion = "Docente agregado" to "${nombre.trim()} fue registrado correctamente."
            }
        }
    }

    aEditar?.let { d ->
        FormularioDocente(
            titulo = "Editar docente",
            textoBoton = "Guardar",
            inicial = d,
            onCerrar = { aEditar = null }
        ) { nombre, correo, pin ->
            vm.actualizar(d.id, nombre, correo, pin) {
                aEditar = null
                confirmacion = "Cambios guardados" to "Los datos de ${nombre.trim()} fueron actualizados."
            }
        }
    }

    confirmacion?.let { (titulo, mensaje) ->
        DialogoConfirmacion(titulo, mensaje) { confirmacion = null }
    }

    aQuitar?.let { d ->
        AlertDialog(
            onDismissRequest = { aQuitar = null },
            title = { Text("¿Quitar a ${d.nombre}?") },
            text = { Text("Ya no podrá ingresar ni reservar. Su historial de préstamos se conserva.") },
            confirmButton = { Button(onClick = { vm.eliminar(d.id); aQuitar = null }) { Text("Quitar") } },
            dismissButton = { TextButton(onClick = { aQuitar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FormularioDocente(
    titulo: String,
    textoBoton: String,
    onCerrar: () -> Unit,
    inicial: Usuario? = null,
    onConfirmar: (String, String, String) -> Unit
) {
    var nombre by remember { mutableStateOf(inicial?.nombre.orEmpty()) }
    var correo by remember { mutableStateOf(inicial?.correo.orEmpty()) }
    var pin by remember { mutableStateOf("") }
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
        confirmButton = { Button(onClick = { onConfirmar(nombre, correo, pin) }) { Text(textoBoton) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
