package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.prestaaula.PrestaAulaApp
import cl.duoc.prestaaula.data.Avisos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Clase base para no repetir codigo en todos los ViewModels
abstract class BaseViewModel : ViewModel() {
    protected fun avisar(texto: String) = Avisos.emitir(texto)

    // Ejecuta una accion del repositorio y muestra el mensaje de exito o el error en un Snackbar
    protected fun <T> ejecutar(exito: String?, accion: suspend () -> Result<T>, alTerminar: (T) -> Unit = {}) {
        viewModelScope.launch {
            accion()
                .onSuccess { valor ->
                    if (exito != null) avisar(exito)
                    alTerminar(valor)
                }
                .onFailure { avisar(it.message ?: "Ocurrió un error inesperado") }
        }
    }

    // Convierte un Flow de Room en StateFlow para que Compose lo pueda observar.
    // WhileSubscribed(5000) mantiene la consulta viva 5 segundos al girar la pantalla.
    protected fun <T> Flow<T>.estado(inicial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), inicial)
}

// Fabrica de ViewModels: les pasa el repositorio y la sesion que viven en PrestaAulaApp
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { LoginViewModel(app().repo, app().sesion) }
        initializer { MainViewModel(app().repo) }
        initializer { DisponibilidadViewModel(app().repo, app().sesion) }
        initializer { DocenteViewModel(app().repo, app().sesion) }
        initializer { PrestamosCraViewModel(app().repo, app().sesion) }
        initializer { InventarioViewModel(app().repo) }
        initializer { EquipoDetalleViewModel(createSavedStateHandle(), app().repo, app().sesion) }
        initializer { EquipoFormViewModel(createSavedStateHandle(), app().repo) }
        initializer { ReportesViewModel(app().repo) }
    }
}

private fun CreationExtras.app(): PrestaAulaApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PrestaAulaApp
