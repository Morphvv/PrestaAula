package cl.duoc.prestaaula.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import cl.duoc.prestaaula.data.Avisos
import cl.duoc.prestaaula.data.Fotos
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Boton para tomar una foto con la camara y vista previa de la foto tomada.
// Pide el permiso de camara la primera vez que se usa.
@Composable
fun SelectorFoto(foto: File?, onCambio: (File?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Se guarda la ruta con rememberSaveable por si Android cierra la app mientras la camara esta abierta
    var pendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val ruta = pendiente
        if (tomada && ruta != null) {
            procesando = true
            scope.launch {
                val archivo = withContext(Dispatchers.IO) { Fotos.comprimir(File(ruta)) }
                procesando = false
                onCambio(archivo)
            }
        }
    }
    val abrirCamara = {
        val archivo = Fotos.nuevoArchivo(context)
        pendiente = archivo.path
        camara.launch(Fotos.uri(context, archivo))
    }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) abrirCamara() else Avisos.emitir("Sin permiso de cámara no se puede tomar la foto")
    }
    val tomarFoto = {
        val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (concedido) abrirCamara() else permiso.launch(Manifest.permission.CAMERA)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Foto del equipo (opcional)", style = MaterialTheme.typography.labelLarge)
        when {
            procesando -> CircularProgressIndicator(Modifier.size(28.dp))
            foto != null -> {
                AsyncImage(
                    model = foto,
                    contentDescription = "Foto del equipo devuelto",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp))
                )
                Row {
                    TextButton(onClick = tomarFoto) { Text("Repetir foto") }
                    TextButton(onClick = { onCambio(null) }) { Text("Quitar") }
                }
            }
            else -> OutlinedButton(onClick = tomarFoto) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tomar foto")
            }
        }
    }
}
