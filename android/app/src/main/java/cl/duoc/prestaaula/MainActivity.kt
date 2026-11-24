package cl.duoc.prestaaula

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.data.Avisos
import cl.duoc.prestaaula.ui.navigation.AppNavHost
import cl.duoc.prestaaula.ui.theme.PrestaAulaTheme
import kotlinx.coroutines.launch

// Unica Activity de la app, todas las pantallas son Composables que maneja el NavHost
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrestaAulaTheme { RaizApp() }
        }
    }
}

@Composable
private fun RaizApp() {
    val snackbar = remember { SnackbarHostState() }
    // Escucha los mensajes que mandan los ViewModels y los muestra abajo como Snackbar
    LaunchedEffect(Unit) {
        Avisos.flujo.collect { mensaje ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(mensaje)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        AppNavHost()
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 80.dp)
        )
    }
}
