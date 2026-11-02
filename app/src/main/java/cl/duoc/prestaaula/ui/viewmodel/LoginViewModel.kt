package cl.duoc.prestaaula.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.repository.PrestaRepository
import kotlinx.coroutines.launch

class LoginViewModel(private val repo: PrestaRepository, private val sesion: Sesion) : BaseViewModel() {
    var correo by mutableStateOf("")
    var pin by mutableStateOf("")
    var cargando by mutableStateOf(false)
        private set

    // Busca el usuario en la base, si existe inicia la sesion y navega a la pantalla principal
    fun ingresar(alIngresar: () -> Unit) {
        if (cargando) return
        cargando = true
        viewModelScope.launch {
            val usuario = repo.login(correo, pin)
            cargando = false
            if (usuario == null) {
                avisar("Correo o PIN incorrectos")
            } else {
                sesion.iniciar(usuario)
                pin = ""
                alIngresar()
            }
        }
    }
}
