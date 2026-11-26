package cl.duoc.prestaaula.data

import cl.duoc.prestaaula.data.model.Usuario
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class Sesion {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()
    val actual: Usuario? get() = _usuario.value

    fun iniciar(usuario: Usuario) { _usuario.value = usuario }
    fun cerrar() { _usuario.value = null }
}

object Avisos {
    private val _flujo = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val flujo: SharedFlow<String> = _flujo.asSharedFlow()
    fun emitir(texto: String) { _flujo.tryEmit(texto) }
}
