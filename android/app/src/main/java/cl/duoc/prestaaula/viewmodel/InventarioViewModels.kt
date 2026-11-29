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

class InventarioViewModel(repo: PrestaRepository) : BaseViewModel() {
    val busqueda = MutableStateFlow("")
    val filtro = MutableStateFlow<EstadoEquipo?>(null)
    val filtroTipo = MutableStateFlow<String?>(null)

    private val todos = repo.observarEquipos()

    val equipos = combine(todos, busqueda, filtro, filtroTipo) { lista, q, f, t ->
        val texto = q.trim()
        lista.filter { e ->
            (f == null || e.estado == f) &&
                (t == null || e.tipo.equals(t, ignoreCase = true)) &&
                (texto.isEmpty() || listOf(e.codigoInterno, e.tipo, e.marca, e.modelo).any { it.contains(texto, ignoreCase = true) })
        }
    }.estado(emptyList())

    val categorias = todos.map { lista ->
        lista.groupingBy { it.tipo }.eachCount().toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }.estado(sortedMapOf())

    val resumen = todos.map { lista -> lista.groupingBy { it.estado }.eachCount() }.estado(emptyMap())
}

class EquipoDetalleViewModel(
    handle: SavedStateHandle,
    private val repo: PrestaRepository,
    sesion: Sesion
) : BaseViewModel() {
    private val id: Long = checkNotNull(handle.get<Long>("id"))
    val equipo = repo.observarEquipo(id).estado(null)
    val historial = repo.observarHistorialEquipo(id).estado(emptyList())
    val puedeGestionar = sesion.actual?.rol == Rol.ENCARGADO_CRA

    fun cambiarEstado(estado: EstadoEquipo) {
        ejecutar("Estado actualizado: ${estado.etiqueta}", { repo.cambiarEstadoEquipo(id, estado) })
    }

    fun eliminar(alTerminar: () -> Unit) {
        ejecutar("Equipo eliminado del inventario", { repo.eliminarEquipo(id) }) { alTerminar() }
    }
}

class EquipoFormViewModel(handle: SavedStateHandle, private val repo: PrestaRepository) : BaseViewModel() {
    private val id: Long = handle.get<Long>("id") ?: -1L
    val esNuevo = id <= 0L

    val tipos = repo.observarTiposConStock().map { lista -> lista.map { it.tipo.nombre } }.estado(emptyList())

    var codigo by mutableStateOf("")
    var tipo by mutableStateOf("")
    var otroTipo by mutableStateOf(false)
    var nuevoTipo by mutableStateOf("")
    var nuevoPrefijo by mutableStateOf("")
    var marca by mutableStateOf("")
    var modelo by mutableStateOf("")
    var notas by mutableStateOf("")
    var estado by mutableStateOf(EstadoEquipo.DISPONIBLE)
    var guardando by mutableStateOf(false)
        private set
    var guardado by mutableStateOf(false)
        private set

    init {
        if (!esNuevo) viewModelScope.launch {
            repo.obtenerEquipo(id)?.let { e ->
                codigo = e.codigoInterno; tipo = e.tipo; marca = e.marca
                modelo = e.modelo; notas = e.notas; estado = e.estado
            }
        }
    }

    fun elegirTipo(nombre: String) {
        tipo = nombre
        otroTipo = false
    }

    fun elegirOtro() {
        otroTipo = true
    }

    fun guardar() {
        if (guardando) return
        if (otroTipo && nuevoTipo.isBlank()) {
            avisar("Indica qué tipo de equipo es")
            return
        }
        guardando = true
        viewModelScope.launch {
            val nombreTipo = if (otroTipo) nuevoTipo.trim() else tipo
            val tipoListo = if (otroTipo && tipos.value.none { it.equals(nombreTipo, ignoreCase = true) }) {
                repo.crearTipo(nombreTipo, nuevoPrefijo)
            } else {
                Result.success(Unit)
            }
            tipoListo
                .mapCatching {
                    repo.guardarEquipo(
                        Equipo(
                            id = if (esNuevo) 0L else id, codigoInterno = codigo, tipo = nombreTipo,
                            marca = marca, modelo = modelo, estado = estado, notas = notas
                        )
                    ).getOrThrow()
                }
                .onSuccess {
                    if (otroTipo) elegirTipo(nombreTipo)
                    guardado = true
                }
                .onFailure { avisar(it.message ?: "No se pudo guardar") }
            guardando = false
        }
    }
}

class StockViewModel(private val repo: PrestaRepository) : BaseViewModel() {
    val tipos = repo.observarTiposConStock().estado(emptyList())

    fun crearTipo(nombre: String, prefijo: String, alTerminar: () -> Unit) {
        ejecutar(null, { repo.crearTipo(nombre, prefijo) }) { alTerminar() }
    }

    fun actualizarTipo(id: Long, nombre: String, prefijo: String, alTerminar: () -> Unit) {
        ejecutar(null, { repo.actualizarTipo(id, nombre, prefijo) }) { alTerminar() }
    }

    fun eliminarTipo(id: Long) {
        ejecutar("Tipo de equipo eliminado", { repo.eliminarTipo(id) })
    }

    fun agregarStock(tipo: String, cantidad: Int, marca: String, modelo: String, alTerminar: () -> Unit) {
        ejecutar(null, { repo.agregarStock(tipo, cantidad, marca, modelo) }) { alTerminar() }
    }

    fun quitarStock(tipo: String, cantidad: Int, alTerminar: () -> Unit) {
        ejecutar("Se quitaron $cantidad unidades de $tipo", { repo.quitarStock(tipo, cantidad) }) { alTerminar() }
    }
}
