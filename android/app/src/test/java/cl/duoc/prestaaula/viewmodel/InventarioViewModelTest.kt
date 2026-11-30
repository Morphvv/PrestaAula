package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.crearEquipo
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import cl.duoc.prestaaula.repository.ReglaNegocio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class InventarioViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>()
    private val sesion = Sesion()
    private val nb1 = crearEquipo(id = 1L, codigo = "NB-01")
    private val nb2 = crearEquipo(id = 2L, codigo = "NB-02", estado = EstadoEquipo.MANTENCION)
    private val pr1 = crearEquipo(id = 3L, codigo = "PR-01", tipo = "Proyector")

    @Before
    fun setUp() {
        every { repo.observarEquipos() } returns flowOf(listOf(nb1, nb2, pr1))
        every { repo.observarTiposConStock() } returns flowOf(emptyList())
        sesion.iniciar(crearUsuario(id = 1L, rol = Rol.ENCARGADO_CRA))
    }

    @Test
    fun filtrosDelInventario() = runTest {
        val vm = InventarioViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.equipos.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.categorias.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.resumen.collect {} }

        assertEquals(3, vm.equipos.value.size)
        assertEquals(mapOf("Notebook" to 2, "Proyector" to 1), vm.categorias.value)
        assertEquals(1, vm.resumen.value[EstadoEquipo.MANTENCION])

        vm.busqueda.value = "proy"
        assertEquals(listOf(pr1), vm.equipos.value)

        vm.busqueda.value = ""
        vm.filtro.value = EstadoEquipo.MANTENCION
        assertEquals(listOf(nb2), vm.equipos.value)

        vm.filtro.value = null
        vm.filtroTipo.value = "notebook"
        assertEquals(listOf(nb1, nb2), vm.equipos.value)
    }

    @Test
    fun detalleCambiaEstadoYElimina() = runTest {
        val avisos = escucharAvisos()
        every { repo.observarEquipo(1L) } returns flowOf(nb1)
        every { repo.observarHistorialEquipo(1L) } returns flowOf(emptyList())
        coEvery { repo.cambiarEstadoEquipo(1L, EstadoEquipo.MANTENCION) } returns Result.success(Unit)
        coEvery { repo.eliminarEquipo(1L) } returns Result.success(Unit)
        val vm = EquipoDetalleViewModel(SavedStateHandle(mapOf("id" to 1L)), repo, sesion)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.equipo.collect {} }
        var eliminado = false

        vm.cambiarEstado(EstadoEquipo.MANTENCION)
        vm.eliminar { eliminado = true }

        assertTrue(vm.puedeGestionar)
        assertEquals(nb1, vm.equipo.value)
        assertTrue(eliminado)
        assertEquals(listOf("Estado actualizado: En mantención", "Equipo eliminado del inventario"), avisos)
    }

    @Test
    fun formularioCargaElEquipoYLoGuarda() {
        coEvery { repo.obtenerEquipo(1L) } returns nb1
        coEvery { repo.guardarEquipo(any()) } returns Result.success(1L)
        val vm = EquipoFormViewModel(SavedStateHandle(mapOf("id" to 1L)), repo)

        assertFalse(vm.esNuevo)
        assertEquals("NB-01", vm.codigo)
        assertEquals("Lenovo", vm.marca)

        vm.modelo = "ThinkPad E15"
        vm.guardar()

        assertTrue(vm.guardado)
        coVerify { repo.guardarEquipo(match { it.id == 1L && it.modelo == "ThinkPad E15" }) }
    }

    @Test
    fun formularioConTipoNuevoLoCrea() {
        coEvery { repo.crearTipo("Mouse", "MS") } returns Result.success(Unit)
        coEvery { repo.guardarEquipo(any()) } returns Result.success(9L)
        val vm = EquipoFormViewModel(SavedStateHandle(), repo)

        vm.elegirOtro()
        vm.nuevoTipo = "Mouse"
        vm.nuevoPrefijo = "MS"
        vm.codigo = "MS-01"
        vm.marca = "Logitech"
        vm.guardar()

        assertTrue(vm.esNuevo)
        assertTrue(vm.guardado)
        assertEquals("Mouse", vm.tipo)
        assertFalse(vm.otroTipo)
    }

    @Test
    fun formularioSinTipoNuevoAvisa() = runTest {
        val avisos = escucharAvisos()
        val vm = EquipoFormViewModel(SavedStateHandle(), repo)

        vm.elegirOtro()
        vm.guardar()

        assertEquals(listOf("Indica qué tipo de equipo es"), avisos)
        assertFalse(vm.guardado)
    }

    @Test
    fun formularioConErrorAvisa() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.guardarEquipo(any()) } returns Result.failure(ReglaNegocio("Indica la marca"))
        val vm = EquipoFormViewModel(SavedStateHandle(), repo)

        vm.elegirTipo("Notebook")
        vm.guardar()

        assertEquals(listOf("Indica la marca"), avisos)
        assertFalse(vm.guardado)
        assertFalse(vm.guardando)
    }

    @Test
    fun stockAgregaQuitaYEliminaTipos() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.crearTipo(any(), any()) } returns Result.success(Unit)
        coEvery { repo.actualizarTipo(any(), any(), any()) } returns Result.success(Unit)
        coEvery { repo.agregarStock(any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repo.quitarStock(any(), any()) } returns Result.success(Unit)
        coEvery { repo.eliminarTipo(1L) } returns Result.success(Unit)
        val vm = StockViewModel(repo)
        var listos = 0

        vm.crearTipo("Mouse", "MS") { listos++ }
        vm.actualizarTipo(1L, "Mouse", "MO") { listos++ }
        vm.agregarStock("Notebook", 2, "Lenovo", "") { listos++ }
        vm.quitarStock("Notebook", 2) { listos++ }
        vm.eliminarTipo(1L)

        assertEquals(4, listos)
        assertEquals(listOf("Se quitaron 2 unidades de Notebook", "Tipo de equipo eliminado"), avisos)
    }
}
