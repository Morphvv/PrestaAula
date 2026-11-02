package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.ui.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.ui.viewmodel.LoginViewModel

// Usuarios de prueba que aparecen abajo del login para la demo
private val usuariosDemo = listOf(
    Triple("Encargado CRA", "cra@marcelapaz.cl", "1234"),
    Triple("Docente · María Fuentes", "mfuentes@marcelapaz.cl", "1111"),
    Triple("Docente · Carlos Silva", "csilva@marcelapaz.cl", "2222"),
    Triple("Jefe UTP", "utp@marcelapaz.cl", "5555"),
    Triple("Jefe Adm. y Finanzas", "admin@marcelapaz.cl", "6666")
)

@Composable
fun LoginScreen(
    onIngresar: () -> Unit,
    vm: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(88.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Laptop, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Text("PrestaAula", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Colegio Marcela Paz · Préstamo de recursos CRA",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.correo,
                onValueChange = { vm.correo = it },
                label = { Text("Correo institucional") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            // El PIN solo acepta numeros y maximo 6 digitos
            OutlinedTextField(
                value = vm.pin,
                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) vm.pin = it },
                label = { Text("PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.ingresar(onIngresar) }),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { vm.ingresar(onIngresar) },
                enabled = !vm.cargando && vm.correo.isNotBlank() && vm.pin.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (vm.cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text("Ingresar")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Usuarios de demostración", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Toca uno para completar los datos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    usuariosDemo.forEach { (rol, correo, pin) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.correo = correo; vm.pin = pin }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(rol, style = MaterialTheme.typography.labelLarge)
                                Text(correo, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("PIN $pin", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
