package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.crearPrestamoDetalle
import cl.duoc.prestaaula.crearReserva
import cl.duoc.prestaaula.crearReservaDetalle
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import cl.duoc.prestaaula.repository.ReglaNegocio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

class PrestamosCraViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>(relaxed = true)
    private val sesion = Sesion()
    private lateinit var vm: PrestamosCraViewModel

    @Before
    fun setUp() {
        sesion.iniciar(crearUsuario(1L, "Patricia Rojas", Rol.ENCARGADO_CRA))
        vm = PrestamosCraViewModel(repo, sesion)
    }

    @Test
    fun entregarRegistraAlEncargado() = runTest {
        val avisos = escucharAvisos()
        val reserva = crearReservaDetalle(crearReserva())
        coEvery { repo.entregarReserva(5L, Condicion.BUENO, "", 1L) } returns Result.success(Unit)
        var cerrado = false

        vm.entregar(reserva, Condicion.BUENO, "") { cerrado = true }

        assertTrue(cerrado)
        assertEquals(listOf("Entregado NB-01 a María Fuentes"), avisos)
    }

    @Test
    fun entregarConErrorNoCierraElDialogo() = runTest {
        val avisos = escucharAvisos()
        val reserva = crearReservaDetalle(crearReserva())
        coEvery { repo.entregarReserva(5L, Condicion.BUENO, "", 1L) } returns Result.failure(ReglaNegocio("Esta reserva ya fue procesada"))
        var cerrado = false

        vm.entregar(reserva, Condicion.BUENO, "") { cerrado = true }

        assertFalse(cerrado)
        assertEquals(listOf("Esta reserva ya fue procesada"), avisos)
    }

    @Test
    fun recibirEnBuenEstado() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.recibirDevolucion(20L, Condicion.BUENO, "", 1L, null) } returns Result.success(Unit)

        vm.recibir(crearPrestamoDetalle(), Condicion.BUENO, "", null) { }

        assertEquals(listOf("Devolución registrada: HD-02 disponible"), avisos)
    }

    @Test
    fun recibirConDanoAvisaLaIncidencia() = runTest {
        val avisos = escucharAvisos()
        val foto = File("devolucion.jpg")
        coEvery { repo.recibirDevolucion(20L, Condicion.DANADO, "Conector doblado", 1L, foto) } returns Result.success(Unit)

        vm.recibir(crearPrestamoDetalle(), Condicion.DANADO, "Conector doblado", foto) { }

        coVerify { repo.recibirDevolucion(20L, Condicion.DANADO, "Conector doblado", 1L, foto) }
        assertEquals(listOf("Devolución registrada con incidencia (dañado)"), avisos)
    }

    @Test
    fun prestamoDirecto() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.prestamoDirecto(3L, 2L, "2° Medio A", 6, Condicion.BUENO, "", 1L) } returns Result.success(Unit)

        vm.prestamoDirecto(3L, 2L, "2° Medio A", 6, Condicion.BUENO, "") { }

        assertEquals(listOf("Préstamo registrado"), avisos)
    }
}
