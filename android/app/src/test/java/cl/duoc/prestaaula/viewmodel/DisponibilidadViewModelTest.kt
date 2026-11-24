package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.HOY
import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.RelojFijoRule
import cl.duoc.prestaaula.crearEquipo
import cl.duoc.prestaaula.crearReserva
import cl.duoc.prestaaula.crearReservaDetalle
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DisponibilidadViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val reloj = RelojFijoRule()

    private val repo = mockk<PrestaRepository>()
    private val sesion = Sesion()
    private lateinit var vm: DisponibilidadViewModel

    private val libre = crearEquipo(1L, "NB-01")
    private val ocupado = crearEquipo(2L, "NB-02")
    private val mio = crearEquipo(3L, "NB-03")
    private val enMantencion = crearEquipo(4L, "PR-01", "Proyector", EstadoEquipo.MANTENCION)
    private val deBaja = crearEquipo(5L, "PA-01", "Parlante", EstadoEquipo.DE_BAJA)

    @Before
    fun setUp() {
        every { repo.observarEquipos() } returns flowOf(listOf(libre, ocupado, mio, enMantencion, deBaja))
        every { repo.observarReservasActivas(any()) } returns flowOf(
            listOf(
                crearReservaDetalle(crearReserva(1L, equipoId = 2L, docenteId = 9L, fecha = HOY, inicio = 1, fin = 8), "NB-02", "Carlos Silva"),
                crearReservaDetalle(crearReserva(2L, equipoId = 3L, docenteId = 2L, fecha = HOY, inicio = 1, fin = 8), "NB-03")
            )
        )
        sesion.iniciar(crearUsuario())
        vm = DisponibilidadViewModel(repo, sesion)
    }

    private fun TestScope.observar() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.filas.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.tipos.collect {} }
    }

    @Test
    fun losEquiposDeBajaNoAparecen() = runTest {
        observar()

        assertFalse(vm.filas.value.any { it.equipo.id == deBaja.id })
        assertEquals(listOf("Notebook", "Proyector"), vm.tipos.value)
    }

    @Test
    fun losDisponiblesVanPrimero() = runTest {
        observar()

        val primera = vm.filas.value.first()
        assertEquals("NB-01", primera.equipo.codigoInterno)
        assertTrue(primera.disponible)
        assertEquals("Disponible", primera.detalle)
    }

    @Test
    fun equipoReservadoPorOtroDocente() = runTest {
        observar()

        val fila = vm.filas.value.first { it.equipo.id == ocupado.id }
        assertFalse(fila.disponible)
        assertTrue(fila.detalle.startsWith("Reservado por Carlos Silva"))
    }

    @Test
    fun equipoReservadoPorMi() = runTest {
        observar()

        val fila = vm.filas.value.first { it.equipo.id == mio.id }
        assertFalse(fila.disponible)
        assertTrue(fila.esMia)
    }

    @Test
    fun equipoEnMantencionNoEstaDisponible() = runTest {
        observar()

        val fila = vm.filas.value.first { it.equipo.id == enMantencion.id }
        assertFalse(fila.disponible)
        assertEquals("En mantención", fila.detalle)
    }

    @Test
    fun filtrarPorTipo() = runTest {
        observar()

        vm.cambiarTipo("Proyector")

        assertEquals(listOf("PR-01"), vm.filas.value.map { it.equipo.codigoInterno })
    }

    @Test
    fun empiezaEnElBloqueActual() {
        assertEquals(HOY, vm.fecha.value)
        assertEquals(3..3, vm.bloques.value)
    }

    @Test
    fun reservarConfirmaConElBloqueElegido() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.reservar(1L, 2L, "8° Básico B", HOY, 3, 3) } returns Result.success(10L)
        var cerrado = false

        vm.reservar(libre, "8° Básico B") { cerrado = true }

        assertTrue(cerrado)
        assertEquals(listOf("Reserva confirmada: NB-01 · ${Horario.rango(3, 3)}"), avisos)
    }

    @Test
    fun tocarOtroBloqueArmaUnRango() {
        vm.tocarBloque(5)

        assertEquals(3..5, vm.bloques.value)
    }
}
