package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.ProductoDto
import cl.duoc.prestaaula.repository.PrestaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ApiExternaViewModel(private val repo: PrestaRepository, sesion: Sesion) : BaseViewModel() {

    val busquedaEquipos = MutableStateFlow("")
    private val _disponible = MutableStateFlow<Boolean?>(null)
    val disponible = _disponible.asStateFlow()
    private val _equipos = MutableStateFlow<EstadoConsulta<List<EquipoDto>>>(EstadoConsulta.Cargando)
    val equipos = _equipos.asStateFlow()

    val idConsulta = MutableStateFlow("")
    private val _detalle = MutableStateFlow<EstadoConsulta<EquipoDto>?>(null)
    val detalle = _detalle.asStateFlow()

    val busquedaProductos = MutableStateFlow("")
    private val _categoria = MutableStateFlow<String?>(null)
    val categoria = _categoria.asStateFlow()
    private val _categorias = MutableStateFlow<List<String>>(emptyList())
    val categorias = _categorias.asStateFlow()
    private val _productos = MutableStateFlow<EstadoConsulta<List<ProductoDto>>>(EstadoConsulta.Cargando)
    val productos = _productos.asStateFlow()

    val tipos = repo.observarTiposConStock().map { lista -> lista.map { it.tipo.nombre } }.estado(emptyList())
    val puedeImportar = sesion.actual?.rol == Rol.ENCARGADO_CRA

    init {
        cargarEquipos()
        cargarProductos()
    }

    fun cargarEquipos() {
        viewModelScope.launch {
            _equipos.value = EstadoConsulta.Cargando
            _equipos.value = repo.equiposExternos(busquedaEquipos.value, _disponible.value).aEstado()
        }
    }

    fun elegirDisponible(valor: Boolean?) {
        _disponible.value = valor
        cargarEquipos()
    }

    fun consultarId() {
        val id = idConsulta.value.trim().toIntOrNull()
        if (id == null || id <= 0) {
            avisar("Ingresa un ID válido")
            return
        }
        viewModelScope.launch {
            _detalle.value = EstadoConsulta.Cargando
            _detalle.value = repo.equipoExterno(id).fold(
                onSuccess = { EstadoConsulta.Datos(it) },
                onFailure = { EstadoConsulta.Error(it.message ?: "No se pudo consultar el equipo") }
            )
        }
    }

    fun cerrarDetalle() {
        _detalle.value = null
    }

    fun cargarProductos() {
        viewModelScope.launch {
            _productos.value = EstadoConsulta.Cargando
            val resultado = repo.productosExternos(busquedaProductos.value, _categoria.value)
            if (_categoria.value == null && busquedaProductos.value.isBlank()) {
                resultado.onSuccess { lista -> _categorias.value = lista.map { it.categoria }.distinct().sorted() }
            }
            _productos.value = resultado.aEstado()
        }
    }

    fun elegirCategoria(valor: String?) {
        _categoria.value = valor
        cargarProductos()
    }

    fun importar(producto: ProductoDto, tipo: String, cantidad: Int, marca: String, alTerminar: () -> Unit) {
        if (tipo.isBlank()) {
            avisar("Elige el tipo de equipo")
            return
        }
        ejecutar("Se agregaron $cantidad unidades de $tipo al inventario", { repo.importarProducto(producto, tipo, cantidad, marca) }) {
            alTerminar()
        }
    }

    private fun <T> Result<List<T>>.aEstado(): EstadoConsulta<List<T>> = fold(
        onSuccess = { if (it.isEmpty()) EstadoConsulta.Vacio else EstadoConsulta.Datos(it) },
        onFailure = { EstadoConsulta.Error(it.message ?: "No se pudo consultar la API externa") }
    )
}
