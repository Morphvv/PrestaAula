package cl.duoc.prestaaula.repository

import androidx.room.withTransaction
import cl.duoc.prestaaula.crearEquipo
import cl.duoc.prestaaula.crearPrestamo
import cl.duoc.prestaaula.crearReserva
import cl.duoc.prestaaula.crearUsuario
import cl.duoc.prestaaula.data.local.AppDatabase
import cl.duoc.prestaaula.data.local.EquipoDao
import cl.duoc.prestaaula.data.local.PrestamoDao
import cl.duoc.prestaaula.data.local.ReservaDao
import cl.duoc.prestaaula.data.local.UsuarioDao
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.Usuario
import cl.duoc.prestaaula.data.remote.ApiService
import cl.duoc.prestaaula.AYER
import cl.duoc.prestaaula.HOY
import cl.duoc.prestaaula.MANANA
import cl.duoc.prestaaula.RelojFijoRule
import cl.duoc.prestaaula.SABADO
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Response
import java.io.IOException

class PrestaRepositoryTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    @get:Rule
    val reloj = RelojFijoRule()

    private val db = mockk<AppDatabase>()
    private val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    private val equipoDao = mockk<EquipoDao>(relaxed = true)
    private val reservaDao = mockk<ReservaDao>(relaxed = true)
    private val prestamoDao = mockk<PrestamoDao>(relaxed = true)
    private val api = mockk<ApiService>()

    private lateinit var local: PrestaRepository
    private lateinit var remoto: PrestaRepository

    @Before
    fun setUp() {
        every { db.usuarioDao() } returns usuarioDao
        every { db.equipoDao() } returns equipoDao
        every { db.reservaDao() } returns reservaDao
        every { db.prestamoDao() } returns prestamoDao
        mockkStatic("androidx.room.RoomDatabaseKt")
        val bloque = slot<suspend () -> Any?>()
        coEvery { db.withTransaction(capture(bloque)) } coAnswers { bloque.captured.invoke() }
        local = PrestaRepository(db, carpetaFotos = carpeta.newFolder("fotos"))
        remoto = PrestaRepository(db, api)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun servidorSinDatos() {
        coEvery { api.listarUsuarios() } returns Response.success(emptyList())
        coEvery { api.listarHorarios() } returns Response.success(emptyList())
        coEvery { api.listarEquipos() } returns Response.success(emptyList())
        coEvery { api.listarReservas() } returns Response.success(emptyList())
        coEvery { api.listarPrestamos() } returns Response.success(emptyList())
    }

    private fun <T> errorDelServidor(codigo: Int, json: String): Response<T> =
        Response.error(codigo, json.toResponseBody("application/json".toMediaType()))

    @Test
    fun reservarSinCurso() = runTest {
        val resultado = local.reservar(1L, 2L, "  ", MANANA, 3, 4)

        assertEquals("Indica el curso", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { reservaDao.insertar(any()) }
    }

    @Test
    fun reservarEnFechaPasada() = runTest {
        val resultado = local.reservar(1L, 2L, "8° Básico B", AYER, 3, 4)

        assertEquals("No puedes reservar en una fecha pasada", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun reservarEnFinDeSemana() = runTest {
        val resultado = local.reservar(1L, 2L, "8° Básico B", SABADO, 3, 4)

        assertEquals("Solo se puede reservar de lunes a viernes", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun reservarHoyUnBloqueQueYaTermino() = runTest {
        val resultado = local.reservar(1L, 2L, "8° Básico B", HOY, 1, 2)

        assertEquals("Ese bloque ya terminó hoy", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun reservarSinChoqueGuardaLaReserva() = runTest {
        val fecha = MANANA
        coEvery { equipoDao.porId(1L) } returns crearEquipo()
        coEvery { reservaDao.contarChoques(1L, fecha.toString(), 3, 4) } returns 0
        coEvery { reservaDao.insertar(any()) } returns 7L

        val resultado = local.reservar(1L, 2L, "8° Básico B", fecha, 3, 4)

        assertEquals(7L, resultado.getOrNull())
    }

    @Test
    fun reservarConChoqueDeHorario() = runTest {
        val fecha = MANANA
        coEvery { equipoDao.porId(1L) } returns crearEquipo()
        coEvery { reservaDao.contarChoques(1L, fecha.toString(), 3, 4) } returns 1

        val resultado = local.reservar(1L, 2L, "8° Básico B", fecha, 3, 4)

        assertEquals("NB-01 ya está reservado en ese horario. Elige otro equipo o bloque.", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { reservaDao.insertar(any()) }
    }

    @Test
    fun reservarEquipoEnMantencion() = runTest {
        coEvery { equipoDao.porId(1L) } returns crearEquipo(estado = EstadoEquipo.MANTENCION)

        val resultado = local.reservar(1L, 2L, "8° Básico B", MANANA, 3, 4)

        assertEquals("NB-01 no está disponible (en mantención)", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun entregarConDanoSinObservaciones() = runTest {
        val resultado = local.entregarReserva(5L, Condicion.DANADO, " ", 1L)

        assertEquals("Describe el estado del equipo en las observaciones", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun cambiarEstadoAPrestadoNoSePermite() = runTest {
        val resultado = local.cambiarEstadoEquipo(1L, EstadoEquipo.PRESTADO)

        assertEquals("El estado «Prestado» se asigna automáticamente al registrar un préstamo.", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun eliminarEquipoConHistorial() = runTest {
        coEvery { prestamoDao.contarDeEquipo(1L) } returns 2

        val resultado = local.eliminarEquipo(1L)

        assertEquals("El equipo tiene reservas o préstamos registrados. Dalo de baja en vez de eliminarlo.", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { equipoDao.eliminar(any()) }
    }

    @Test
    fun conBackendReservarEnviaLaSolicitudYSincroniza() = runTest {
        val fecha = MANANA
        servidorSinDatos()
        coEvery { api.crearReserva(any()) } returns Response.success(crearReserva(id = 15L, fecha = fecha))

        val resultado = remoto.reservar(1L, 2L, " 8° Básico B ", fecha, 3, 4)

        assertEquals(15L, resultado.getOrNull())
        coVerify { api.crearReserva(match { it.curso == "8° Básico B" && it.fecha == fecha.toString() && it.bloqueFin == 4 }) }
        coVerify { reservaDao.insertarTodas(any()) }
        coVerify(exactly = 0) { reservaDao.insertar(any()) }
    }

    @Test
    fun conBackendSeMuestraElMensajeDelServidor() = runTest {
        coEvery { api.crearReserva(any()) } returns errorDelServidor<Reserva>(
            409, """{"status":409,"mensaje":"NB-01 ya está reservado en ese horario. Elige otro equipo o bloque."}"""
        )

        val resultado = remoto.reservar(1L, 2L, "8° Básico B", MANANA, 3, 4)

        assertEquals("NB-01 ya está reservado en ese horario. Elige otro equipo o bloque.", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun conBackendErrorSinMensaje() = runTest {
        coEvery { api.eliminarEquipo(3L) } returns errorDelServidor<Unit>(500, "")

        val resultado = remoto.eliminarEquipo(3L)

        assertEquals("El servidor respondió con error 500", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun conBackendSinConexion() = runTest {
        coEvery { api.crearReserva(any()) } throws IOException("sin red")

        val resultado = remoto.reservar(1L, 2L, "8° Básico B", MANANA, 3, 4)

        assertEquals("No se pudo conectar con el servidor", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun conBackendEliminarUsaDelete() = runTest {
        servidorSinDatos()
        coEvery { api.eliminarEquipo(3L) } returns Response.success(Unit)

        val resultado = remoto.eliminarEquipo(3L)

        assertTrue(resultado.isSuccess)
        coVerify { api.eliminarEquipo(3L) }
        coVerify(exactly = 0) { equipoDao.eliminar(any()) }
    }

    @Test
    fun conBackendLoginIncorrectoDevuelveNull() = runTest {
        servidorSinDatos()
        remoto.inicializar()
        coEvery { api.login(any()) } returns errorDelServidor<Usuario>(401, """{"status":401,"mensaje":"Correo o PIN incorrectos"}""")

        val usuario = remoto.login("cra@marcelapaz.cl", "0000")

        assertNull(usuario)
    }

    @Test
    fun conBackendLoginCorrectoDescargaLosDatos() = runTest {
        servidorSinDatos()
        remoto.inicializar()
        coEvery { api.login(any()) } returns Response.success(crearUsuario())
        coEvery { api.listarUsuarios() } returns Response.success(listOf(crearUsuario()))

        val usuario = remoto.login(" mfuentes@marcelapaz.cl ", "1111")

        assertEquals("María Fuentes", usuario?.nombre)
        coVerify { api.login(match { it.correo == "mfuentes@marcelapaz.cl" && it.pin == "1111" }) }
        coVerify { usuarioDao.insertarTodos(listOf(crearUsuario())) }
    }

    @Test
    fun devolucionSinBackendGuardaLaFoto() = runTest {
        val foto = carpeta.newFile("devolucion.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        coEvery { prestamoDao.porId(20L) } returns crearPrestamo()
        val guardado = slot<Prestamo>()
        coEvery { prestamoDao.actualizar(capture(guardado)) } returns Unit

        val resultado = local.recibirDevolucion(20L, Condicion.DANADO, "Pantalla trizada", 1L, foto)

        assertTrue(resultado.isSuccess)
        val ruta = guardado.captured.fotoDevolucion!!
        assertTrue(ruta.endsWith("prestamo_20.jpg"))
        assertTrue(java.io.File(ruta).exists())
        coVerify { equipoDao.cambiarEstado(1L, EstadoEquipo.MANTENCION) }
    }

    @Test
    fun conBackendDevolucionConFotoSubeLaFoto() = runTest {
        val foto = carpeta.newFile("devolucion.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        servidorSinDatos()
        coEvery { api.recibirDevolucion(20L, any()) } returns Response.success(crearPrestamo(devolucion = 2_000L))
        coEvery { api.subirFotoDevolucion(20L, any()) } returns Response.success(crearPrestamo(devolucion = 2_000L))

        val resultado = remoto.recibirDevolucion(20L, Condicion.BUENO, "", 1L, foto)

        assertTrue(resultado.isSuccess)
        coVerify { api.recibirDevolucion(20L, match { it.condicion == Condicion.BUENO && it.encargadoId == 1L }) }
        coVerify { api.subirFotoDevolucion(20L, any()) }
        coVerify { prestamoDao.insertarTodos(any()) }
    }

    @Test
    fun conBackendDevolucionSinFotoNoSubeNada() = runTest {
        servidorSinDatos()
        coEvery { api.recibirDevolucion(20L, any()) } returns Response.success(crearPrestamo(devolucion = 2_000L))

        val resultado = remoto.recibirDevolucion(20L, Condicion.BUENO, "", 1L)

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 0) { api.subirFotoDevolucion(any(), any()) }
    }

    @Test
    fun conBackendFallaLaFotoPeroLaDevolucionQueda() = runTest {
        val foto = carpeta.newFile("devolucion.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        servidorSinDatos()
        coEvery { api.recibirDevolucion(20L, any()) } returns Response.success(crearPrestamo(devolucion = 2_000L))
        coEvery { api.subirFotoDevolucion(20L, any()) } throws IOException("sin red")

        val resultado = remoto.recibirDevolucion(20L, Condicion.BUENO, "", 1L, foto)

        assertFalse(resultado.isSuccess)
        assertEquals("La devolución quedó registrada, pero no se pudo subir la foto", resultado.exceptionOrNull()?.message)
        coVerify { prestamoDao.insertarTodos(any()) }
    }

    @Test
    fun sinConexionAlIniciarNoFalla() = runTest {
        coEvery { api.listarUsuarios() } throws IOException("sin red")

        remoto.inicializar()

        coVerify(exactly = 0) { usuarioDao.insertarTodos(any()) }
    }
}
