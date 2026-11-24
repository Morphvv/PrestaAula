package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Prueba que cada metodo de ApiService arme bien la peticion HTTP y lea bien el JSON
class ApiServiceTest {

    private lateinit var servidor: MockWebServer
    private lateinit var api: ApiService

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        api = Retrofit.Builder()
            .baseUrl(servidor.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    private fun cuerpoEnviado(): JsonObject =
        JsonParser.parseString(servidor.takeRequest().body.readUtf8()).asJsonObject

    @Test
    fun listarEquiposConvierteElJson() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """[{"id":1,"codigoInterno":"NB-01","tipo":"Notebook","marca":"Lenovo","modelo":"ThinkPad E14","estado":"MANTENCION","notas":""}]"""
            )
        )

        val respuesta = api.listarEquipos()

        val peticion = servidor.takeRequest()
        assertEquals("GET", peticion.method)
        assertEquals("/api/v1/equipos", peticion.path)
        assertTrue(respuesta.isSuccessful)
        assertEquals("NB-01", respuesta.body()!![0].codigoInterno)
        assertEquals(EstadoEquipo.MANTENCION, respuesta.body()!![0].estado)
    }

    @Test
    fun listarPrestamosConCamposNulos() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """[{"id":20,"equipoId":1,"docenteId":2,"reservaId":null,"curso":"7° Básico A","retiro":1000,"devolucion":null,
                   "condicionEntrega":"BUENO","condicionDevolucion":null,"observacionesEntrega":"","observacionesDevolucion":"",
                   "entregadoPorId":1,"recibidoPorId":null,"retiroConfirmado":false,"devolucionAvisada":null}]"""
            )
        )

        val prestamo = api.listarPrestamos().body()!![0]

        assertNull(prestamo.reservaId)
        assertNull(prestamo.devolucion)
        assertNull(prestamo.condicionDevolucion)
        assertEquals(Condicion.BUENO, prestamo.condicionEntrega)
        assertFalse(prestamo.retiroConfirmado)
    }

    @Test
    fun loginEnviaCorreoYPin() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"id":1,"nombre":"Patricia Rojas","correo":"cra@marcelapaz.cl","rol":"ENCARGADO_CRA"}"""))

        val respuesta = api.login(LoginRequest("cra@marcelapaz.cl", "1234"))

        val cuerpo = cuerpoEnviado()
        assertEquals("cra@marcelapaz.cl", cuerpo["correo"].asString)
        assertEquals("1234", cuerpo["pin"].asString)
        assertEquals("Patricia Rojas", respuesta.body()!!.nombre)
    }

    @Test
    fun loginIncorrectoDevuelve401() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(401).setBody("""{"status":401,"mensaje":"Correo o PIN incorrectos"}"""))

        val respuesta = api.login(LoginRequest("cra@marcelapaz.cl", "0000"))

        assertEquals(401, respuesta.code())
        assertNull(respuesta.body())
    }

    @Test
    fun crearReservaEnviaPostConElCuerpo() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"id":5,"equipoId":1,"docenteId":2,"curso":"8° Básico B","fecha":"2026-12-01","bloqueInicio":3,"bloqueFin":4,"estado":"PENDIENTE","creadaEn":0}"""
            )
        )

        val respuesta = api.crearReserva(ReservaRequest(1L, 2L, "8° Básico B", "2026-12-01", 3, 4))

        val peticion = servidor.takeRequest()
        val cuerpo = JsonParser.parseString(peticion.body.readUtf8()).asJsonObject
        assertEquals("POST", peticion.method)
        assertEquals("/api/v1/reservas", peticion.path)
        assertEquals("2026-12-01", cuerpo["fecha"].asString)
        assertEquals(4, cuerpo["bloqueFin"].asInt)
        assertEquals(5L, respuesta.body()!!.id)
    }

    @Test
    fun crearEquipoEnviaPost() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"id":27,"codigoInterno":"NB-09","tipo":"Notebook","marca":"Lenovo","modelo":"","estado":"DISPONIBLE","notas":""}"""
            )
        )

        val respuesta = api.crearEquipo(cl.duoc.prestaaula.data.model.Equipo(codigoInterno = "NB-09", tipo = "Notebook", marca = "Lenovo"))

        val peticion = servidor.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/api/v1/equipos", peticion.path)
        assertEquals(27L, respuesta.body()!!.id)
    }

    @Test
    fun actualizarEquipoEnviaPut() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"id":1,"codigoInterno":"NB-01","tipo":"Notebook","marca":"Lenovo","modelo":"E16","estado":"DISPONIBLE","notas":""}"""
            )
        )

        api.actualizarEquipo(1L, cl.duoc.prestaaula.data.model.Equipo(id = 1L, codigoInterno = "NB-01", tipo = "Notebook", marca = "Lenovo", modelo = "E16"))

        val peticion = servidor.takeRequest()
        assertEquals("PUT", peticion.method)
        assertEquals("/api/v1/equipos/1", peticion.path)
    }

    @Test
    fun cambiarEstadoEnviaElEstadoEnLaUrl() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"id":3,"codigoInterno":"NB-03","tipo":"Notebook","marca":"Lenovo","modelo":"","estado":"MANTENCION","notas":""}"""
            )
        )

        api.cambiarEstadoEquipo(3L, EstadoEquipo.MANTENCION)

        val peticion = servidor.takeRequest()
        assertEquals("PUT", peticion.method)
        assertEquals("/api/v1/equipos/3/estado?estado=MANTENCION", peticion.path)
    }

    @Test
    fun eliminarEquipoUsaDelete() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(204))

        val respuesta = api.eliminarEquipo(3L)

        val peticion = servidor.takeRequest()
        assertEquals("DELETE", peticion.method)
        assertEquals("/api/v1/equipos/3", peticion.path)
        assertTrue(respuesta.isSuccessful)
    }

    @Test
    fun cancelarReservaEnviaElDocente() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"id":5,"equipoId":1,"docenteId":2,"curso":"8° Básico B","fecha":"2026-12-01","bloqueInicio":3,"bloqueFin":4,"estado":"CANCELADA","creadaEn":0}"""
            )
        )

        api.cancelarReserva(5L, 2L)

        val peticion = servidor.takeRequest()
        assertEquals("PUT", peticion.method)
        assertEquals("/api/v1/reservas/5/cancelar?docenteId=2", peticion.path)
    }

    @Test
    fun recibirDevolucionEnviaLaCondicion() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"id":20,"equipoId":1,"docenteId":2,"curso":"7° Básico A","retiro":1000,"devolucion":2000,"condicionEntrega":"BUENO",
                   "condicionDevolucion":"DANADO","observacionesEntrega":"","observacionesDevolucion":"Pantalla trizada","entregadoPorId":1,
                   "recibidoPorId":1,"retiroConfirmado":true}"""
            )
        )

        val respuesta = api.recibirDevolucion(20L, DevolucionRequest(Condicion.DANADO, "Pantalla trizada", 1L))

        val peticion = servidor.takeRequest()
        val cuerpo = JsonParser.parseString(peticion.body.readUtf8()).asJsonObject
        assertEquals("PUT", peticion.method)
        assertEquals("/api/v1/prestamos/20/devolucion", peticion.path)
        assertEquals("DANADO", cuerpo["condicion"].asString)
        assertEquals(Condicion.DANADO, respuesta.body()!!.condicionDevolucion)
    }

    @Test
    fun subirFotoEnviaMultipart() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"id":20,"equipoId":1,"docenteId":2,"curso":"7° Básico A","retiro":1000,"devolucion":2000,"condicionEntrega":"BUENO",
                   "observacionesEntrega":"","observacionesDevolucion":"","entregadoPorId":1,"retiroConfirmado":true,"fotoDevolucion":"abc.jpg"}"""
            )
        )
        val parte = MultipartBody.Part.createFormData(
            "foto", "devolucion.jpg", byteArrayOf(1, 2, 3).toRequestBody("image/jpeg".toMediaType())
        )

        val respuesta = api.subirFotoDevolucion(20L, parte)

        val peticion = servidor.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/api/v1/prestamos/20/foto", peticion.path)
        assertTrue(peticion.getHeader("Content-Type")!!.startsWith("multipart/form-data"))
        assertTrue(peticion.body.readUtf8().contains("name=\"foto\"; filename=\"devolucion.jpg\""))
        assertEquals("abc.jpg", respuesta.body()!!.fotoDevolucion)
    }

    @Test
    fun entregarReservaEnviaPost() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"id":21,"equipoId":1,"docenteId":2,"reservaId":5,"curso":"7° Básico A","retiro":1000,"condicionEntrega":"BUENO",
                   "observacionesEntrega":"","observacionesDevolucion":"","entregadoPorId":1,"retiroConfirmado":false}"""
            )
        )

        api.entregarReserva(EntregaRequest(5L, Condicion.BUENO, "", 1L))

        val peticion = servidor.takeRequest()
        val cuerpo = JsonParser.parseString(peticion.body.readUtf8()).asJsonObject
        assertEquals("/api/v1/prestamos/entrega", peticion.path)
        assertEquals(5L, cuerpo["reservaId"].asLong)
    }
}
