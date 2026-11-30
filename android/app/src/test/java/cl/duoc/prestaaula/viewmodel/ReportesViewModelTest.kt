package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.RelojFijoRule
import cl.duoc.prestaaula.crearEquipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.repository.PrestaRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReportesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val reloj = RelojFijoRule()

    private val repo = mockk<PrestaRepository>()

    @Test
    fun reportesSegunPeriodo() = runTest {
        every { repo.contarPrestamos(any()) } returns flowOf(12)
        every { repo.usoPorTipo(any()) } returns flowOf(emptyList())
        every { repo.usoPorDocente(any()) } returns flowOf(emptyList())
        every { repo.equiposConIncidencias(any()) } returns flowOf(emptyList())
        every { repo.ultimasIncidencias(any()) } returns flowOf(emptyList())
        every { repo.observarEquipos() } returns flowOf(
            listOf(crearEquipo(id = 1L), crearEquipo(id = 2L, estado = EstadoEquipo.MANTENCION), crearEquipo(id = 3L))
        )
        every { repo.observarPrestamosActivos() } returns flowOf(emptyList())
        val vm = ReportesViewModel(repo)
        listOf(vm.totalPrestamos, vm.usoPorTipo, vm.usoPorDocente, vm.equiposIncidencias, vm.ultimasIncidencias, vm.resumenInventario, vm.activos)
            .forEach { flujo -> backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flujo.collect {} } }

        assertEquals(12, vm.totalPrestamos.value)
        assertEquals(mapOf(EstadoEquipo.DISPONIBLE to 2, EstadoEquipo.MANTENCION to 1), vm.resumenInventario.value)

        vm.periodo.value = Periodo.TODO

        verify { repo.contarPrestamos(0L) }
    }
}
