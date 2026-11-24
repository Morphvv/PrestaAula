package cl.duoc.prestaaula.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.repository.PrestaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Lista del inventario con buscador y filtro por estado
class InventarioViewModel(repo: PrestaRepository) : BaseViewModel() {
    val busqueda = MutableStateFlow("")
    val filtro = MutableStateFlow<EstadoEquipo?>(null)

    private val todos = repo.observarEquipos()

    val equipos = combine(todos, busqueda, filtro) { lista, q, f ->
        val texto = q.trim()
        lista.filter { e ->
            (f == null || e.estado == f) &&
                (texto.isEmpty() || listOf(e.codigoInterno, e.tipo, e.marca, e.modelo).any { it.contains(texto, ignoreCase = true) })
        }
    }.estado(emptyList())

    // Cantidad de equipos por estado, se muestra en los chips de filtro
    val resumen = todos.map { lista -> lista.groupingBy { it.estado }.eachCount() }.estado(emptyMap())
}

// Detalle de un equipo con su historial de prestamos
class EquipoDetalleViewModel(
    handle: SavedStateHandle,
    private val repo: PrestaRepository,
    sesion: Sesion
) : BaseViewModel() {
    // El id llega como argumento de la ruta de navegacion
    private val id: Long = checkNotNull(handle.get<Long>("id"))
    val equipo = repo.observarEquipo(id).estado(null)
    val historial = repo.observarHistorialEquipo(id).estado(emptyList())
    // Solo el encargado CRA puede cambiar el estado o editar
    val puedeGestionar = sesion.actual?.rol == Rol.ENCARGADO_CRA

    fun cambiarEstado(estado: EstadoEquipo) {
        ejecutar("Estado actualizado: ${estado.etiqueta}", { repo.cambiarEstadoEquipo(id, estado) })
    }

    fun eliminar(alTerminar: () -> Unit) {
        ejecutar("Equipo eliminado del inventario", { repo.eliminarEquipo(id) }) { alTerminar() }
    }
}

// Formulario para crear o editar un equipo, si el id es -1 es un equipo nuevo
class EquipoFormViewModel(handle: SavedStateHandle, private val repo: PrestaRepository) : BaseViewModel() {
    private val id: Long = handle.get<Long>("id") ?: -1L
    val esNuevo = id <= 0L

    var codigo by mutableStateOf("")
    var tipo by mutableStateOf("")
    var marca by mutableStateOf("")
    var modelo by mutableStateOf("")
    var notas by mutableStateOf("")
    var estado by mutableStateOf(EstadoEquipo.DISPONIBLE)
    var guardando by mutableStateOf(false)
        private set

    init {
        // Si es edicion, se cargan los datos actuales en el formulario
        if (!esNuevo) viewModelScope.launch {
            repo.obtenerEquipo(id)?.let { e ->
                codigo = e.codigoInterno; tipo = e.tipo; marca = e.marca
                modelo = e.modelo; notas = e.notas; estado = e.estado
            }
        }
    }

    fun guardar(alTerminar: () -> Unit) {
        if (guardando) return
        guardando = true
        val equipo = Equipo(
            id = if (esNuevo) 0L else id, codigoInterno = codigo, tipo = tipo,
            marca = marca, modelo = modelo, estado = estado, notas = notas
        )
        viewModelScope.launch {
            repo.guardarEquipo(equipo)
                .onSuccess {
                    avisar(if (esNuevo) "Equipo agregado al inventario" else "Cambios guardados")
                    alTerminar()
                }
                .onFailure { avisar(it.message ?: "No se pudo guardar") }
            guardando = false
        }
    }
}
