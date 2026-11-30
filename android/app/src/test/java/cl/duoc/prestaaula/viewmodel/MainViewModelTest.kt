package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.MainDispatcherRule
import cl.duoc.prestaaula.escucharAvisos
import cl.duoc.prestaaula.repository.PrestaRepository
import cl.duoc.prestaaula.repository.ReglaNegocio
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = mockk<PrestaRepository>()

    @Test
    fun actualizarSincronizaConElServidor() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.sincronizar() } returns Unit
        val vm = MainViewModel(repo)

        vm.actualizar()

        assertEquals(listOf("Datos actualizados"), avisos)
    }

    @Test
    fun actualizarSinConexionAvisa() = runTest {
        val avisos = escucharAvisos()
        coEvery { repo.sincronizar() } throws ReglaNegocio("No se pudo conectar con el servidor")
        val vm = MainViewModel(repo)

        vm.actualizar()

        assertEquals(listOf("No se pudo conectar con el servidor"), avisos)
    }
}
