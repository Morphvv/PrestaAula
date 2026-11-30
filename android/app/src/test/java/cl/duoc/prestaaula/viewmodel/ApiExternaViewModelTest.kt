package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.ProductoDto
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import cl.duoc.prestaaula.repository.ReglaNegocio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ApiExternaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>()
    private val sesion = Sesion()
    private val notebook = EquipoDto(1, "Notebook de aula", true, null)
    private val proyector = EquipoDto(2, "Proyector", false, "Sala B-201")
    private val notebookGamer = ProductoDto(1, "Notebook Gamer X15", "Computadores", 899990, "Notebook de demostración")
    private val mouse = ProductoDto(2, "Mouse Inalámbrico Pro", "Accesorios", 14990, "Mouse de demostración")

    @Before
    fun setUp() {
        every { repo.observarTiposConStock() } returns flowOf(emptyList())
        coEvery { repo.equiposExternos(any(), any()) } returns Result.success(listOf(notebook, proyector))
        coEvery { repo.productosExternos(any(), any()) } returns Result.success(listOf(notebookGamer, mouse))
        sesion.iniciar(crearUsuario(id = 1L, rol = Rol.ENCARGADO_CRA))
    }

    @Test
    fun muestraLosDosEquiposAlIniciar() {
        val vm = ApiExternaViewModel(repo, sesion)

        assertEquals(EstadoConsulta.Datos(listOf(notebook, proyector)), vm.equipos.value)
    }

    @Test
    fun filtrarDisponiblesMuestraElNotebook() {
        coEvery { repo.equiposExternos(any(), true) } returns Result.success(listOf(notebook))
        val vm = ApiExternaViewModel(repo, sesion)

        vm.elegirDisponible(true)

        assertEquals(true, vm.disponible.value)
        assertEquals(EstadoConsulta.Datos(listOf(notebook)), vm.equipos.value)
    }

    @Test
    fun busquedaSinResultadosQuedaVacia() {
        coEvery { repo.equiposExternos("impresora", any()) } returns Result.success(emptyList())
        val vm = ApiExternaViewModel(repo, sesion)

        vm.busquedaEquipos.value = "impresora"
        vm.cargarEquipos()

        assertEquals(EstadoConsulta.Vacio, vm.equipos.value)
    }

    @Test
    fun consultarId999MuestraEl404() {
        coEvery { repo.equipoExterno(999) } returns Result.failure(ReglaNegocio("No existe un equipo con ese ID (error 404)"))
        val vm = ApiExternaViewModel(repo, sesion)

        vm.idConsulta.value = "999"
        vm.consultarId()

        assertEquals(EstadoConsulta.Error("No existe un equipo con ese ID (error 404)"), vm.detalle.value)
    }

    @Test
    fun consultarIdExistente() {
        coEvery { repo.equipoExterno(2) } returns Result.success(proyector)
        val vm = ApiExternaViewModel(repo, sesion)

        vm.idConsulta.value = "2"
        vm.consultarId()

        assertEquals(EstadoConsulta.Datos(proyector), vm.detalle.value)
        vm.cerrarDetalle()
        assertNull(vm.detalle.value)
    }

    @Test
    fun idInvalidoAvisaSinLlamarALaApi() = runTest {
        val avisos = escucharAvisos()
        val vm = ApiExternaViewModel(repo, sesion)

        vm.idConsulta.value = "0"
        vm.consultarId()

        assertEquals(listOf("Ingresa un ID válido"), avisos)
        coVerify(exactly = 0) { repo.equipoExterno(any()) }
    }

    @Test
    fun sinRedMuestraErrorDeComunicacion() {
        coEvery { repo.equiposExternos(any(), any()) } returns
            Result.failure(ReglaNegocio("Sin conexión con la API externa. Revisa el internet."))

        val vm = ApiExternaViewModel(repo, sesion)

        assertEquals(EstadoConsulta.Error("Sin conexión con la API externa. Revisa el internet."), vm.equipos.value)
    }

    @Test
    fun productosYCategoriasAlIniciar() {
        val vm = ApiExternaViewModel(repo, sesion)

        assertEquals(EstadoConsulta.Datos(listOf(notebookGamer, mouse)), vm.productos.value)
        assertEquals(listOf("Accesorios", "Computadores"), vm.categorias.value)
    }

    @Test
    fun elegirCategoriaConsultaLaApi() {
        coEvery { repo.productosExternos(any(), "Accesorios") } returns Result.success(listOf(mouse))
        val vm = ApiExternaViewModel(repo, sesion)

        vm.elegirCategoria("Accesorios")

        assertEquals(EstadoConsulta.Datos(listOf(mouse)), vm.productos.value)
        assertEquals(listOf("Accesorios", "Computadores"), vm.categorias.value)
    }

    @Test
    fun soloElEncargadoPuedeImportar() {
        assertTrue(ApiExternaViewModel(repo, sesion).puedeImportar)
        sesion.iniciar(crearUsuario(rol = Rol.DOCENTE))
        assertFalse(ApiExternaViewModel(repo, sesion).puedeImportar)
    }

    @Test
    fun importarAgregaAlInventario() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.importarProducto(notebookGamer, "Notebook", 2, "Genérico") } returns Result.success(Unit)
        val vm = ApiExternaViewModel(repo, sesion)
        var listo = false

        vm.importar(notebookGamer, "Notebook", 2, "Genérico") { listo = true }

        assertTrue(listo)
        assertEquals(listOf("Se agregaron 2 unidades de Notebook al inventario"), avisos)
    }
}
