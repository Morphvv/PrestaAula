package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.crearReserva
import cl.duoc.prestaaula.crearReservaDetalle
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import cl.duoc.prestaaula.repository.ReglaNegocio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocenteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>()
    private val sesion = Sesion()
    private lateinit var vm: DocenteViewModel

    @Before
    fun setUp() {
        vm = DocenteViewModel(repo, sesion)
    }

    @Test
    fun muestraLasReservasDelDocenteConectado() = runTest {
        val reserva = crearReservaDetalle(crearReserva())
        every { repo.observarReservasDocente(2L) } returns flowOf(listOf(reserva))
        sesion.iniciar(crearUsuario())

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.reservas.collect {} }

        assertEquals(listOf(reserva), vm.reservas.value)
    }

    @Test
    fun cancelarUsaElDocenteConectado() = runTest {
        val avisos = escucharAvisos()
        sesion.iniciar(crearUsuario())
        coEvery { repo.cancelarReserva(5L, 2L) } returns Result.success(Unit)

        vm.cancelar(5L)

        coVerify { repo.cancelarReserva(5L, 2L) }
        assertEquals(listOf("Reserva cancelada"), avisos)
    }

    @Test
    fun cancelarConErrorMuestraElMensaje() = runTest {
        val avisos = escucharAvisos()
        sesion.iniciar(crearUsuario())
        coEvery { repo.cancelarReserva(5L, 2L) } returns Result.failure(ReglaNegocio("Solo se pueden cancelar reservas pendientes"))

        vm.cancelar(5L)

        assertEquals(listOf("Solo se pueden cancelar reservas pendientes"), avisos)
    }

    @Test
    fun sinSesionNoHaceNada() = runTest {
        vm.cancelar(5L)

        coVerify(exactly = 0) { repo.cancelarReserva(any(), any()) }
    }

    @Test
    fun confirmarRetiro() = runTest {
        val avisos = escucharAvisos()
        sesion.iniciar(crearUsuario())
        coEvery { repo.confirmarRetiro(20L, 2L) } returns Result.success(Unit)

        vm.confirmarRetiro(20L)

        assertEquals(listOf("Retiro confirmado. Quedas como responsable del equipo."), avisos)
    }

    @Test
    fun avisarDevolucion() = runTest {
        val avisos = escucharAvisos()
        sesion.iniciar(crearUsuario())
        coEvery { repo.avisarDevolucion(20L, 2L) } returns Result.success(Unit)

        vm.avisarDevolucion(20L)

        assertEquals(listOf("Aviso enviado. El CRA revisará el equipo."), avisos)
    }
}
