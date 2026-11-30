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
import cl.duoc.prestaaula.data.local.TipoEquipoDao
import cl.duoc.prestaaula.data.local.UsuarioDao
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.EstadoReserva
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.model.TipoEquipo
import cl.duoc.prestaaula.data.model.Usuario
import cl.duoc.prestaaula.data.remote.ApiService
import cl.duoc.prestaaula.data.remote.CatalogoDto
import cl.duoc.prestaaula.data.remote.CatalogoProductosDto
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.ProductoDto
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
import io.mockk.verify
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
import retrofit2.HttpException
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
    private val tipoDao = mockk<TipoEquipoDao>(relaxed = true)
    private val api = mockk<ApiService>()
    private val equiposApi = mockk<EquiposApi>()

    private lateinit var local: PrestaRepository
    private lateinit var remoto: PrestaRepository

    @Before
    fun setUp() {
        every { db.usuarioDao() } returns usuarioDao
        every { db.equipoDao() } returns equipoDao
        every { db.reservaDao() } returns reservaDao
        every { db.prestamoDao() } returns prestamoDao
        every { db.tipoEquipoDao() } returns tipoDao
        mockkStatic("androidx.room.RoomDatabaseKt")
        val bloque = slot<suspend () -> Any?>()
        coEvery { db.withTransaction(capture(bloque)) } coAnswers { bloque.captured.invoke() }
        local = PrestaRepository(db, carpetaFotos = carpeta.newFolder("fotos"), equiposApi = equiposApi)
        remoto = PrestaRepository(db, api)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun servidorSinDatos() {
        coEvery { api.listarUsuarios() } returns Response.success(emptyList())
        coEvery { api.listarHorarios() } returns Response.success(emptyList())
        coEvery { api.listarTipos() } returns Response.success(emptyList())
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

    @Test
    fun crearDocenteConPinCorto() = runTest {
        val resultado = local.crearDocente("Ana Pérez", "ana@marcelapaz.cl", "12")

        assertEquals("El PIN debe tener entre 4 y 10 dígitos", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { usuarioDao.insertar(any()) }
    }

    @Test
    fun crearDocenteGuardaComoDocente() = runTest {
        coEvery { usuarioDao.existeCorreo(any()) } returns false

        val resultado = local.crearDocente(" Ana Pérez ", " Ana@MarcelaPaz.cl ", "4321")

        assertTrue(resultado.isSuccess)
        coVerify { usuarioDao.insertar(match { it.rol == Rol.DOCENTE && it.correo == "ana@marcelapaz.cl" && it.nombre == "Ana Pérez" }) }
    }

    @Test
    fun eliminarDocenteConHistorialLoDesactiva() = runTest {
        coEvery { usuarioDao.porId(2L) } returns crearUsuario()
        coEvery { prestamoDao.contarDeDocente(2L) } returns 3

        val resultado = local.eliminarDocente(2L)

        assertTrue(resultado.isSuccess)
        coVerify { usuarioDao.desactivar(2L) }
        coVerify { reservaDao.cancelarPendientesDeDocente(2L) }
        coVerify(exactly = 0) { usuarioDao.eliminar(any()) }
    }

    @Test
    fun crearPersonaConRolElegido() = runTest {
        coEvery { usuarioDao.existeCorreo(any()) } returns false

        val resultado = local.crearDocente("Pedro Soto", "psoto@marcelapaz.cl", "5678", Rol.JEFE_UTP)

        assertTrue(resultado.isSuccess)
        coVerify { usuarioDao.insertar(match { it.rol == Rol.JEFE_UTP && it.correo == "psoto@marcelapaz.cl" }) }
    }

    @Test
    fun actualizarPersonaCambiaElRol() = runTest {
        coEvery { usuarioDao.porId(2L) } returns crearUsuario()
        coEvery { usuarioDao.existeCorreoDeOtro(any(), 2L) } returns false

        val resultado = local.actualizarDocente(2L, "María Fuentes", "mfuentes@marcelapaz.cl", "", Rol.ENCARGADO_CRA)

        assertTrue(resultado.isSuccess)
        coVerify { usuarioDao.actualizar(match { it.rol == Rol.ENCARGADO_CRA }) }
    }

    @Test
    fun eliminarPersonaQueNoEsDocenteLaDesactiva() = runTest {
        coEvery { usuarioDao.porId(1L) } returns crearUsuario(id = 1L, rol = Rol.ENCARGADO_CRA)

        val resultado = local.eliminarDocente(1L)

        assertTrue(resultado.isSuccess)
        coVerify { usuarioDao.desactivar(1L) }
        coVerify(exactly = 0) { usuarioDao.eliminar(any()) }
    }

    @Test
    fun eliminarDocenteConPrestamoActivo() = runTest {
        coEvery { usuarioDao.porId(2L) } returns crearUsuario()
        coEvery { prestamoDao.contarActivosDeDocente(2L) } returns 1

        val resultado = local.eliminarDocente(2L)

        assertEquals("El docente tiene un préstamo sin devolver", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { usuarioDao.desactivar(any()) }
    }

    @Test
    fun agregarStockContinuaLaNumeracion() = runTest {
        coEvery { tipoDao.porNombre("Notebook") } returns TipoEquipo(1L, "Notebook", "NB")
        coEvery { equipoDao.codigosConPrefijo("NB-") } returns listOf("NB-01", "NB-08")

        val resultado = local.agregarStock("Notebook", 2, "Lenovo", "ThinkPad E14")

        assertTrue(resultado.isSuccess)
        coVerify { equipoDao.insertar(match { it.codigoInterno == "NB-09" }) }
        coVerify { equipoDao.insertar(match { it.codigoInterno == "NB-10" }) }
    }

    @Test
    fun quitarStockSinUnidadesSuficientes() = runTest {
        coEvery { tipoDao.porNombre("Notebook") } returns TipoEquipo(1L, "Notebook", "NB")
        coEvery { equipoDao.disponiblesDeTipo("Notebook") } returns listOf(crearEquipo())

        val resultado = local.quitarStock("Notebook", 2)

        assertEquals("Solo hay 1 unidades disponibles de Notebook", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { equipoDao.eliminar(any()) }
    }

    @Test
    fun quitarStockDaDeBajaLosQueTienenHistorial() = runTest {
        coEvery { tipoDao.porNombre("Notebook") } returns TipoEquipo(1L, "Notebook", "NB")
        coEvery { equipoDao.disponiblesDeTipo("Notebook") } returns listOf(crearEquipo(id = 2L, codigo = "NB-02"), crearEquipo())
        coEvery { prestamoDao.contarDeEquipo(2L) } returns 1

        val resultado = local.quitarStock("Notebook", 2)

        assertTrue(resultado.isSuccess)
        coVerify { equipoDao.cambiarEstado(2L, EstadoEquipo.DE_BAJA) }
        coVerify { equipoDao.eliminar(1L) }
    }

    @Test
    fun eliminarTipoConEquipoPrestado() = runTest {
        coEvery { tipoDao.porId(1L) } returns TipoEquipo(1L, "Notebook", "NB")
        coEvery { equipoDao.deTipo("Notebook") } returns listOf(crearEquipo(estado = EstadoEquipo.PRESTADO))

        val resultado = local.eliminarTipo(1L)

        assertEquals("Hay equipos de Notebook prestados. Registra primero la devolución.", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { tipoDao.eliminar(any()) }
    }

    @Test
    fun eliminarTipoConEquiposLosQuitaYLoElimina() = runTest {
        coEvery { tipoDao.porId(1L) } returns TipoEquipo(1L, "Notebook", "NB")
        coEvery { equipoDao.deTipo("Notebook") } returns listOf(crearEquipo(id = 1L), crearEquipo(id = 2L, codigo = "NB-02"))
        coEvery { prestamoDao.contarDeEquipo(2L) } returns 1

        val resultado = local.eliminarTipo(1L)

        assertTrue(resultado.isSuccess)
        coVerify { equipoDao.eliminar(1L) }
        coVerify { equipoDao.cambiarEstado(2L, EstadoEquipo.DE_BAJA) }
        coVerify { tipoDao.eliminar(1L) }
    }

    @Test
    fun equiposExternosDevuelveLaLista() = runTest {
        val notebook = EquipoDto(1, "Notebook de aula", true, null)
        coEvery { equiposApi.listarEquipos(null, true) } returns CatalogoDto(listOf(notebook))

        val resultado = local.equiposExternos("  ", true)

        assertEquals(listOf(notebook), resultado.getOrNull())
    }

    @Test
    fun equipoExternoInexistenteDa404() = runTest {
        coEvery { equiposApi.obtenerEquipo(999) } throws HttpException(
            errorDelServidor<Any>(404, """{"error":{"codigo":"NO_ENCONTRADO","mensaje":"No existe"}}""")
        )

        val resultado = local.equipoExterno(999)

        assertEquals("No existe un equipo con ese ID (error 404)", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun equiposExternosSinRed() = runTest {
        coEvery { equiposApi.listarEquipos(any(), any()) } throws IOException("sin red")

        val resultado = local.equiposExternos()

        assertEquals("Sin conexión con la API externa. Revisa el internet.", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun productosExternosConCategoria() = runTest {
        val mouse = ProductoDto(2, "Mouse Inalámbrico Pro", "Accesorios", 14990, "Mouse de demostración")
        coEvery { equiposApi.listarProductos("mouse", "Accesorios") } returns CatalogoProductosDto(listOf(mouse))

        val resultado = local.productosExternos(" mouse ", "Accesorios")

        assertEquals(listOf(mouse), resultado.getOrNull())
    }

    @Test
    fun importarProductoAgregaStockConElNombreComoModelo() = runTest {
        coEvery { tipoDao.porNombre("Notebook") } returns TipoEquipo(1L, "Notebook", "NB")
        coEvery { equipoDao.codigosConPrefijo("NB-") } returns emptyList()
        val producto = ProductoDto(1, "Notebook Gamer X15", "Computadores", 899990, "Notebook de demostración")

        val resultado = local.importarProducto(producto, "Notebook", 2, "Genérico")

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 2) { equipoDao.insertar(match { it.marca == "Genérico" && it.modelo == "Notebook Gamer X15" }) }
    }

    @Test
    fun conBackendAgregarStockUsaLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.agregarStock(any()) } returns Response.success(emptyList())

        val resultado = remoto.agregarStock("Notebook", 3, " Lenovo ", "")

        assertTrue(resultado.isSuccess)
        coVerify { api.agregarStock(match { it.tipo == "Notebook" && it.cantidad == 3 && it.marca == "Lenovo" }) }
        coVerify(exactly = 0) { equipoDao.insertar(any()) }
    }

    @Test
    fun inicializarSinDatosCargaLosDatosDeDemo() = runTest {
        coEvery { usuarioDao.contar() } returns 0

        local.inicializar()

        coVerify { tipoDao.insertarTodos(any()) }
        coVerify(exactly = 6) { usuarioDao.insertar(any()) }
        coVerify(exactly = 26) { equipoDao.insertar(any()) }
        coVerify { reservaDao.marcarNoRetiradas(HOY.toString()) }
    }

    @Test
    fun conBackendSincronizarGuardaUsuariosSinPin() = runTest {
        servidorSinDatos()
        coEvery { api.listarUsuarios() } returns Response.success(listOf(crearUsuario().copy(pin = "1111")))

        remoto.sincronizar()

        coVerify { usuarioDao.borrarTodos() }
        coVerify { usuarioDao.insertarTodos(match { it.single().pin == "" }) }
    }

    @Test
    fun cursoSegunHorarioDelDocente() = runTest {
        coEvery { usuarioDao.horarioDelDia(2L, HOY.dayOfWeek.value) } returns listOf(
            HorarioDocente(docenteId = 2L, diaSemana = HOY.dayOfWeek.value, bloque = 1, curso = "7° Básico A", asignatura = "Lenguaje")
        )

        assertEquals("7° Básico A", local.cursoSegunHorario(2L, HOY, 1))
        assertNull(local.cursoSegunHorario(2L, HOY, 5))
    }

    @Test
    fun consultasDeLecturaUsanLosDao() {
        local.observarPersonas()
        local.observarDocentes()
        local.observarEquipos()
        local.observarEquipo(1L)
        local.observarTiposConStock()
        local.observarReservasActivas(HOY)
        local.observarReservasDocente(2L)
        local.observarEntregasPendientes(HOY)
        local.observarPrestamosActivos()
        local.observarPrestamosDocente(2L)
        local.observarHistorialEquipo(1L)
        local.contarPrestamos(0L)
        local.usoPorTipo(0L)
        local.usoPorDocente(0L)
        local.equiposConIncidencias(0L)
        local.ultimasIncidencias(0L)

        verify { usuarioDao.observarPersonas() }
        verify { reservaDao.observarDeDocente(2L, HOY.minusDays(14).toString()) }
        verify { reservaDao.observarPendientesDelDia(HOY.toString()) }
        verify { prestamoDao.contarDesde(0L) }
        verify { prestamoDao.observarIncidencias(0L) }
    }

    @Test
    fun crearTipoConPrefijoInvalido() = runTest {
        val resultado = local.crearTipo("Mouse", "M1")

        assertEquals("El prefijo debe tener de 2 a 4 letras", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun crearTipoRepetido() = runTest {
        coEvery { tipoDao.existeNombre("Notebook") } returns true

        val resultado = local.crearTipo("Notebook", "nx")

        assertEquals("Ya existe el tipo de equipo Notebook", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun crearTipoConPrefijoEnUso() = runTest {
        coEvery { tipoDao.existePrefijo("NB") } returns true

        val resultado = local.crearTipo("Netbook", "nb")

        assertEquals("El prefijo NB ya está en uso", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun crearTipoNormalizaElPrefijo() = runTest {
        val resultado = local.crearTipo(" Mouse ", "ms")

        assertTrue(resultado.isSuccess)
        coVerify { tipoDao.insertar(TipoEquipo(nombre = "Mouse", prefijo = "MS")) }
    }

    @Test
    fun actualizarTipoRenombraSusEquipos() = runTest {
        coEvery { tipoDao.porId(1L) } returns TipoEquipo(1L, "Notebook", "NB")

        val resultado = local.actualizarTipo(1L, "Notebooks", "NB")

        assertTrue(resultado.isSuccess)
        coVerify { tipoDao.actualizar(TipoEquipo(1L, "Notebooks", "NB")) }
        coVerify { equipoDao.renombrarTipo("Notebook", "Notebooks") }
    }

    @Test
    fun actualizarTipoQueNoExiste() = runTest {
        coEvery { tipoDao.porId(9L) } returns null

        val resultado = local.actualizarTipo(9L, "Mouse", "MS")

        assertEquals("Tipo de equipo no encontrado", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun eliminarTipoSinEquiposLoBorra() = runTest {
        coEvery { tipoDao.porId(1L) } returns TipoEquipo(1L, "Mouse", "MS")
        coEvery { equipoDao.deTipo("Mouse") } returns emptyList()

        val resultado = local.eliminarTipo(1L)

        assertTrue(resultado.isSuccess)
        coVerify { tipoDao.eliminar(1L) }
    }

    @Test
    fun guardarEquipoSinCodigo() = runTest {
        val resultado = local.guardarEquipo(crearEquipo(id = 0L, codigo = " "))

        assertEquals("Ingresa el número de identificación interno", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun guardarEquipoNuevoNormalizaElCodigo() = runTest {
        coEvery { equipoDao.insertar(any()) } returns 9L

        val resultado = local.guardarEquipo(crearEquipo(id = 0L, codigo = " nb-09 "))

        assertEquals(9L, resultado.getOrNull())
        coVerify { equipoDao.insertar(match { it.codigoInterno == "NB-09" }) }
    }

    @Test
    fun guardarEquipoNuevoComoPrestadoNoSePermite() = runTest {
        val resultado = local.guardarEquipo(crearEquipo(id = 0L, estado = EstadoEquipo.PRESTADO))

        assertEquals("El estado «Prestado» se asigna automáticamente al registrar un préstamo.", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun guardarEquipoConPrestamoActivo() = runTest {
        coEvery { prestamoDao.activoDeEquipo(1L) } returns crearPrestamo()

        val resultado = local.guardarEquipo(crearEquipo(estado = EstadoEquipo.MANTENCION))

        assertEquals("El equipo tiene un préstamo activo. Registra primero la devolución.", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { equipoDao.actualizar(any()) }
    }

    @Test
    fun guardarEquipoExistenteLoActualiza() = runTest {
        coEvery { prestamoDao.activoDeEquipo(1L) } returns null

        val resultado = local.guardarEquipo(crearEquipo(estado = EstadoEquipo.MANTENCION))

        assertEquals(1L, resultado.getOrNull())
        coVerify { equipoDao.actualizar(match { it.estado == EstadoEquipo.MANTENCION }) }
    }

    @Test
    fun conBackendGuardarEquipoUsaLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.crearEquipo(any()) } returns Response.success(crearEquipo(id = 7L))

        val resultado = remoto.guardarEquipo(crearEquipo(id = 0L))

        assertEquals(7L, resultado.getOrNull())
        coVerify(exactly = 0) { equipoDao.insertar(any()) }
    }

    @Test
    fun cambiarEstadoConPrestamoActivo() = runTest {
        coEvery { prestamoDao.activoDeEquipo(1L) } returns crearPrestamo()

        val resultado = local.cambiarEstadoEquipo(1L, EstadoEquipo.MANTENCION)

        assertEquals("El equipo tiene un préstamo activo. Registra primero la devolución.", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun cambiarEstadoSinPrestamo() = runTest {
        coEvery { prestamoDao.activoDeEquipo(1L) } returns null

        val resultado = local.cambiarEstadoEquipo(1L, EstadoEquipo.MANTENCION)

        assertTrue(resultado.isSuccess)
        coVerify { equipoDao.cambiarEstado(1L, EstadoEquipo.MANTENCION) }
    }

    @Test
    fun eliminarEquipoSinHistorial() = runTest {
        val resultado = local.eliminarEquipo(1L)

        assertTrue(resultado.isSuccess)
        coVerify { equipoDao.eliminar(1L) }
    }

    @Test
    fun cancelarReservaDeOtroDocente() = runTest {
        coEvery { reservaDao.porId(5L) } returns crearReserva(docenteId = 3L)

        val resultado = local.cancelarReserva(5L, 2L)

        assertEquals("Solo puedes cancelar tus propias reservas", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun cancelarReservaYaRetirada() = runTest {
        coEvery { reservaDao.porId(5L) } returns crearReserva(estado = EstadoReserva.RETIRADA)

        val resultado = local.cancelarReserva(5L, 2L)

        assertEquals("Solo se pueden cancelar reservas pendientes", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun cancelarReservaPendiente() = runTest {
        coEvery { reservaDao.porId(5L) } returns crearReserva()

        val resultado = local.cancelarReserva(5L, 2L)

        assertTrue(resultado.isSuccess)
        coVerify { reservaDao.cambiarEstado(5L, EstadoReserva.CANCELADA) }
    }

    @Test
    fun conBackendCancelarReservaUsaLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.cancelarReserva(5L, 2L) } returns Response.success(crearReserva(estado = EstadoReserva.CANCELADA))

        val resultado = remoto.cancelarReserva(5L, 2L)

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 0) { reservaDao.cambiarEstado(any(), any()) }
    }

    @Test
    fun entregarReservaRegistraElPrestamo() = runTest {
        coEvery { reservaDao.porId(5L) } returns crearReserva(fecha = HOY)
        coEvery { equipoDao.porId(1L) } returns crearEquipo()

        val resultado = local.entregarReserva(5L, Condicion.BUENO, "", 1L)

        assertTrue(resultado.isSuccess)
        coVerify { prestamoDao.insertar(match { it.reservaId == 5L && it.entregadoPorId == 1L }) }
        coVerify { equipoDao.cambiarEstado(1L, EstadoEquipo.PRESTADO) }
        coVerify { reservaDao.cambiarEstado(5L, EstadoReserva.RETIRADA) }
    }

    @Test
    fun entregarReservaYaProcesada() = runTest {
        coEvery { reservaDao.porId(5L) } returns crearReserva(estado = EstadoReserva.RETIRADA)

        val resultado = local.entregarReserva(5L, Condicion.BUENO, "", 1L)

        assertEquals("Esta reserva ya fue procesada", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun prestamoDirectoSinCurso() = runTest {
        val resultado = local.prestamoDirecto(1L, 2L, " ", 4, Condicion.BUENO, "", 1L)

        assertEquals("Indica el curso", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun prestamoDirectoConReservaEnEseHorario() = runTest {
        coEvery { equipoDao.porId(1L) } returns crearEquipo()
        coEvery { reservaDao.contarChoques(1L, HOY.toString(), any(), any()) } returns 1

        val resultado = local.prestamoDirecto(1L, 2L, "7° Básico A", 4, Condicion.BUENO, "", 1L)

        assertTrue(resultado.exceptionOrNull()?.message!!.startsWith("NB-01 tiene una reserva en ese horario"))
    }

    @Test
    fun prestamoDirectoRegistraReservaYPrestamo() = runTest {
        coEvery { equipoDao.porId(1L) } returns crearEquipo()
        coEvery { reservaDao.insertar(any()) } returns 30L

        val resultado = local.prestamoDirecto(1L, 2L, "7° Básico A", 4, Condicion.BUENO, "", 1L)

        assertTrue(resultado.isSuccess)
        coVerify { reservaDao.insertar(match { it.estado == EstadoReserva.RETIRADA && it.fecha == HOY.toString() }) }
        coVerify { prestamoDao.insertar(match { it.reservaId == 30L }) }
    }

    @Test
    fun prestamoDirectoDeEquipoPrestado() = runTest {
        coEvery { equipoDao.porId(1L) } returns crearEquipo(estado = EstadoEquipo.PRESTADO)

        val resultado = local.prestamoDirecto(1L, 2L, "7° Básico A", 4, Condicion.BUENO, "", 1L)

        assertEquals("NB-01 aún no ha sido devuelto del préstamo anterior", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun prestamoDirectoDeEquipoEnMantencion() = runTest {
        coEvery { equipoDao.porId(1L) } returns crearEquipo(estado = EstadoEquipo.MANTENCION)

        val resultado = local.prestamoDirecto(1L, 2L, "7° Básico A", 4, Condicion.BUENO, "", 1L)

        assertEquals("NB-01 no se puede prestar: en mantención", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun conBackendPrestamoDirectoUsaLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.prestamoDirecto(any()) } returns Response.success(crearPrestamo())

        val resultado = remoto.prestamoDirecto(1L, 2L, " 7° Básico A ", 4, Condicion.BUENO, "", 1L)

        assertTrue(resultado.isSuccess)
        coVerify { api.prestamoDirecto(match { it.curso == "7° Básico A" && it.hastaBloque == 4 }) }
    }

    @Test
    fun confirmarRetiroPropio() = runTest {
        coEvery { prestamoDao.porId(20L) } returns crearPrestamo()

        val resultado = local.confirmarRetiro(20L, 2L)

        assertTrue(resultado.isSuccess)
        coVerify { prestamoDao.actualizar(match { it.retiroConfirmado }) }
    }

    @Test
    fun confirmarRetiroDeOtroDocente() = runTest {
        coEvery { prestamoDao.porId(20L) } returns crearPrestamo()

        val resultado = local.confirmarRetiro(20L, 9L)

        assertEquals("Este préstamo no está a tu nombre", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun avisarDevolucionDePrestamoCerrado() = runTest {
        coEvery { prestamoDao.porId(20L) } returns crearPrestamo(devolucion = 5_000L)

        val resultado = local.avisarDevolucion(20L, 2L)

        assertEquals("Este préstamo ya fue cerrado", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun avisarDevolucionGuardaElAviso() = runTest {
        coEvery { prestamoDao.porId(20L) } returns crearPrestamo()

        val resultado = local.avisarDevolucion(20L, 2L)

        assertTrue(resultado.isSuccess)
        coVerify { prestamoDao.actualizar(match { it.devolucionAvisada != null && it.retiroConfirmado }) }
    }

    @Test
    fun conBackendConfirmarYAvisarUsanLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.confirmarRetiro(20L, 2L) } returns Response.success(crearPrestamo())
        coEvery { api.avisarDevolucion(20L, 2L) } returns Response.success(crearPrestamo())

        assertTrue(remoto.confirmarRetiro(20L, 2L).isSuccess)
        assertTrue(remoto.avisarDevolucion(20L, 2L).isSuccess)
        coVerify(exactly = 0) { prestamoDao.actualizar(any()) }
    }

    @Test
    fun conBackendTiposYStockUsanLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.crearTipo(any()) } returns Response.success(TipoEquipo(9L, "Mouse", "MS"))
        coEvery { api.actualizarTipo(9L, any()) } returns Response.success(TipoEquipo(9L, "Mouse", "MO"))
        coEvery { api.eliminarTipo(9L) } returns Response.success(Unit)
        coEvery { api.quitarStock("Notebook", 2) } returns Response.success(Unit)
        coEvery { api.cambiarEstadoEquipo(1L, EstadoEquipo.MANTENCION) } returns Response.success(crearEquipo())

        assertTrue(remoto.crearTipo("Mouse", "ms").isSuccess)
        assertTrue(remoto.actualizarTipo(9L, "Mouse", "mo").isSuccess)
        assertTrue(remoto.eliminarTipo(9L).isSuccess)
        assertTrue(remoto.quitarStock("Notebook", 2).isSuccess)
        assertTrue(remoto.cambiarEstadoEquipo(1L, EstadoEquipo.MANTENCION).isSuccess)
        coVerify(exactly = 0) { tipoDao.insertar(any()) }
    }

    @Test
    fun conBackendPersonasUsanLaApi() = runTest {
        servidorSinDatos()
        coEvery { api.crearDocente(any()) } returns Response.success(crearUsuario())
        coEvery { api.actualizarDocente(2L, any()) } returns Response.success(crearUsuario())
        coEvery { api.eliminarDocente(2L) } returns Response.success(Unit)

        assertTrue(remoto.crearDocente("Ana", "ana@marcelapaz.cl", "4321", Rol.JEFE_UTP).isSuccess)
        assertTrue(remoto.actualizarDocente(2L, "Ana", "ana@marcelapaz.cl", "", Rol.DOCENTE).isSuccess)
        assertTrue(remoto.eliminarDocente(2L).isSuccess)
        coVerify { api.crearDocente(match { it.rol == Rol.JEFE_UTP }) }
    }

    @Test
    fun equipoExternoExistente() = runTest {
        val proyector = EquipoDto(2, "Proyector", false, "Sala B-201")
        coEvery { equiposApi.obtenerEquipo(2) } returns proyector

        assertEquals(proyector, local.equipoExterno(2).getOrNull())
    }

    @Test
    fun equiposExternosConErrorDelServidor() = runTest {
        coEvery { equiposApi.listarEquipos(any(), any()) } throws HttpException(errorDelServidor<Any>(400, "{}"))

        val resultado = local.equiposExternos("x")

        assertEquals("Consulta no válida (error 400)", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun apiExternaNoConfigurada() = runTest {
        val resultado = remoto.equiposExternos()

        assertEquals("La API externa no está disponible", resultado.exceptionOrNull()?.message)
    }
}
