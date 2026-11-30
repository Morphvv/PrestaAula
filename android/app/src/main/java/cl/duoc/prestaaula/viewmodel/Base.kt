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

abstract class BaseViewModel : ViewModel() {
    protected fun avisar(texto: String) = Avisos.emitir(texto)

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

    protected fun <T> Flow<T>.estado(inicial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), inicial)
}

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
        initializer { PersonasViewModel(app().repo, app().sesion) }
        initializer { ApiExternaViewModel(app().repo, app().sesion) }
        initializer { StockViewModel(app().repo) }
    }
}

private fun CreationExtras.app(): PrestaAulaApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PrestaAulaApp
