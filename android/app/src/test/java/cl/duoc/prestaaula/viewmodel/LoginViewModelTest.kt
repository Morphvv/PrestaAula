package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import cl.duoc.prestaaula.repository.ReglaNegocio
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>()
    private val sesion = Sesion()
    private lateinit var vm: LoginViewModel

    @Before
    fun setUp() {
        vm = LoginViewModel(repo, sesion)
    }

    @Test
    fun ingresoCorrectoIniciaSesion() = runTest {
        coEvery { repo.login("mfuentes@marcelapaz.cl", "1111") } returns crearUsuario()
        vm.correo = "mfuentes@marcelapaz.cl"
        vm.pin = "1111"
        var ingreso = false

        vm.ingresar { ingreso = true }

        assertTrue(ingreso)
        assertEquals("María Fuentes", sesion.actual?.nombre)
        assertEquals("", vm.pin)
        assertFalse(vm.cargando)
    }

    @Test
    fun ingresoIncorrectoAvisa() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.login(any(), any()) } returns null
        var ingreso = false

        vm.ingresar { ingreso = true }

        assertFalse(ingreso)
        assertNull(sesion.actual)
        assertEquals(listOf("Correo o PIN incorrectos"), avisos)
    }

    @Test
    fun sinConexionMuestraElError() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.login(any(), any()) } throws ReglaNegocio("No se pudo conectar con el servidor")

        vm.ingresar { }

        assertNull(sesion.actual)
        assertFalse(vm.cargando)
        assertEquals(listOf("No se pudo conectar con el servidor"), avisos)
    }
}
