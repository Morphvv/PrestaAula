package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.repository.PrestaRepository

class DocentesViewModel(private val repo: PrestaRepository) : BaseViewModel() {
    val docentes = repo.observarDocentes().estado(emptyList())

    fun crear(nombre: String, correo: String, pin: String, alTerminar: () -> Unit) {
        ejecutar(null, { repo.crearDocente(nombre, correo, pin) }) { alTerminar() }
    }

    fun actualizar(id: Long, nombre: String, correo: String, pin: String, alTerminar: () -> Unit) {
        ejecutar(null, { repo.actualizarDocente(id, nombre, correo, pin) }) { alTerminar() }
    }

    fun eliminar(id: Long) {
        ejecutar("Docente quitado", { repo.eliminarDocente(id) })
    }
}
