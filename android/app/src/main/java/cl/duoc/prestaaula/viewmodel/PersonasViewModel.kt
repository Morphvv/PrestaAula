package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.repository.PrestaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class PersonasViewModel(private val repo: PrestaRepository, private val sesion: Sesion) : BaseViewModel() {
    val busqueda = MutableStateFlow("")
    val filtroRol = MutableStateFlow<Rol?>(null)

    private val todas = repo.observarPersonas()

    val personas = combine(todas, busqueda, filtroRol) { lista, q, rol ->
        val texto = q.trim()
        lista.filter { u ->
            (rol == null || u.rol == rol) &&
                (texto.isEmpty() || u.nombre.contains(texto, ignoreCase = true) ||
                    u.correo.contains(texto, ignoreCase = true) || u.rol.etiqueta.contains(texto, ignoreCase = true))
        }
    }.estado(emptyList())

    val conteo = todas.map { lista -> lista.groupingBy { it.rol }.eachCount() }.estado(emptyMap())

    fun esUsuarioActual(id: Long) = sesion.actual?.id == id

    fun crear(nombre: String, correo: String, pin: String, rol: Rol, alTerminar: () -> Unit) {
        ejecutar(null, { repo.crearDocente(nombre, correo, pin, rol) }) { alTerminar() }
    }

    fun actualizar(id: Long, nombre: String, correo: String, pin: String, rol: Rol, alTerminar: () -> Unit) {
        ejecutar(null, { repo.actualizarDocente(id, nombre, correo, pin, rol) }) { alTerminar() }
    }

    fun eliminar(id: Long) {
        if (esUsuarioActual(id)) {
            avisar("No puedes quitar tu propia cuenta")
            return
        }
        ejecutar("Persona quitada", { repo.eliminarDocente(id) })
    }
}
