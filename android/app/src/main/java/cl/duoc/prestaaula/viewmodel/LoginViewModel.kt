package cl.duoc.prestaaula.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.repository.PrestaRepository
import kotlinx.coroutines.launch

class LoginViewModel(private val repo: PrestaRepository, private val sesion: Sesion) : BaseViewModel() {
    var correo by mutableStateOf("")
    var pin by mutableStateOf("")
    var cargando by mutableStateOf(false)
        private set

    fun ingresar(alIngresar: () -> Unit) {
        if (cargando) return
        cargando = true
        viewModelScope.launch {
            runCatching { repo.login(correo, pin) }
                .onSuccess { usuario ->
                    if (usuario == null) {
                        avisar("Correo o PIN incorrectos")
                    } else {
                        sesion.iniciar(usuario)
                        pin = ""
                        alIngresar()
                    }
                }
                .onFailure { avisar(it.message ?: "No se pudo iniciar sesión") }
            cargando = false
        }
    }
}
