package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PersonasViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>()
    private val sesion = Sesion()
    private val cra = crearUsuario(id = 1L, nombre = "Patricia Rojas", rol = Rol.ENCARGADO_CRA)
    private val docente = crearUsuario(id = 2L, nombre = "María Fuentes")
    private val utp = crearUsuario(id = 3L, nombre = "Jorge Muñoz", rol = Rol.JEFE_UTP)
    private lateinit var vm: PersonasViewModel

    @Before
    fun setUp() {
        every { repo.observarPersonas() } returns flowOf(listOf(docente, utp, cra))
        sesion.iniciar(cra)
        vm = PersonasViewModel(repo, sesion)
    }

    @Test
    fun buscarPorNombre() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.personas.collect {} }

        vm.busqueda.value = "maría"

        assertEquals(listOf("María Fuentes"), vm.personas.value.map { it.nombre })
    }

    @Test
    fun filtrarPorCategoria() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.personas.collect {} }

        vm.filtroRol.value = Rol.JEFE_UTP

        assertEquals(listOf("Jorge Muñoz"), vm.personas.value.map { it.nombre })
    }

    @Test
    fun buscarYFiltrarAlMismoTiempo() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.personas.collect {} }

        vm.filtroRol.value = Rol.DOCENTE
        vm.busqueda.value = "Jorge"

        assertTrue(vm.personas.value.isEmpty())
    }

    @Test
    fun conteoPorRol() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.conteo.collect {} }

        assertEquals(1, vm.conteo.value[Rol.DOCENTE])
        assertEquals(1, vm.conteo.value[Rol.ENCARGADO_CRA])
        assertEquals(3, vm.conteo.value.values.sum())
    }

    @Test
    fun crearEnviaElRolElegido() = runTest {
        coEvery { repo.crearDocente(any(), any(), any(), any()) } returns Result.success(Unit)
        var listo = false

        vm.crear("Pedro Soto", "psoto@marcelapaz.cl", "5678", Rol.ADMINISTRACION) { listo = true }

        assertTrue(listo)
        coVerify { repo.crearDocente("Pedro Soto", "psoto@marcelapaz.cl", "5678", Rol.ADMINISTRACION) }
    }

    @Test
    fun noPuedeQuitarseASiMismo() = runTest {
        val avisos = escucharAvisos()

        vm.eliminar(1L)

        assertEquals(listOf("No puedes quitar tu propia cuenta"), avisos)
        coVerify(exactly = 0) { repo.eliminarDocente(any()) }
    }

    @Test
    fun quitarOtraPersona() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.eliminarDocente(2L) } returns Result.success(Unit)

        vm.eliminar(2L)

        assertEquals(listOf("Persona quitada"), avisos)
    }
}
