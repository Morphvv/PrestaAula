package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.BuildConfig
import cl.duoc.prestaaula.repository.PrestaRepository

// Boton actualizar de la barra superior, trae los cambios hechos desde otros dispositivos
class MainViewModel(private val repo: PrestaRepository) : BaseViewModel() {
    val usaApi = BuildConfig.USAR_API

    fun actualizar() {
        ejecutar("Datos actualizados", { runCatching { repo.sincronizar() } })
    }
}
