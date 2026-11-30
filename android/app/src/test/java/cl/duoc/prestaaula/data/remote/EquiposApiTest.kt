package cl.duoc.prestaaula.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class EquiposApiTest {

    private lateinit var servidor: MockWebServer
    private lateinit var api: EquiposApi

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        api = Retrofit.Builder()
            .baseUrl(servidor.url("/api/practica/v1/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EquiposApi::class.java)
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    @Test
    fun listarEquiposConvierteElJson() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"equipos":[{"id":1,"nombre":"Notebook de aula","disponible":true,"ubicacion":null},
                   {"id":2,"nombre":"Proyector","disponible":false,"ubicacion":"Sala B-201"}]}"""
            )
        )

        val catalogo = api.listarEquipos()

        val peticion = servidor.takeRequest()
        assertEquals("GET", peticion.method)
        assertEquals("/api/practica/v1/equipos", peticion.path)
        assertEquals(2, catalogo.equipos.size)
        assertTrue(catalogo.equipos[0].disponible)
        assertNull(catalogo.equipos[0].ubicacion)
        assertEquals("Sala B-201", catalogo.equipos[1].ubicacion)
    }

    @Test
    fun filtrosVanEnLaUrl() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"equipos":[]}"""))

        api.listarEquipos("note", true)

        assertEquals("/api/practica/v1/equipos?q=note&disponible=true", servidor.takeRequest().path)
    }

    @Test
    fun busquedaSinCoincidenciasDevuelveListaVacia() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"equipos":[]}"""))

        val catalogo = api.listarEquipos("impresora3d")

        assertTrue(catalogo.equipos.isEmpty())
    }

    @Test
    fun obtenerEquipoSinEnvoltorio() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"id":2,"nombre":"Proyector","disponible":false,"ubicacion":"Sala B-201"}"""))

        val equipo = api.obtenerEquipo(2)

        assertEquals("/api/practica/v1/equipos/2", servidor.takeRequest().path)
        assertEquals("Proyector", equipo.nombre)
        assertFalse(equipo.disponible)
    }

    @Test
    fun equipoInexistenteLanzaHttpException404() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":{"codigo":"NO_ENCONTRADO","mensaje":"No existe un equipo con ese id"}}""")
        )

        val error = runCatching { api.obtenerEquipo(999) }.exceptionOrNull()

        assertTrue(error is HttpException)
        assertEquals(404, (error as HttpException).code())
    }

    @Test
    fun listarProductosConCategoria() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"productos":[{"id":2,"nombre":"Mouse Inalámbrico Pro","categoria":"Accesorios","precio":14990,
                   "descripcion":"Mouse de demostración con sensor óptico."}]}"""
            )
        )

        val catalogo = api.listarProductos(categoria = "Accesorios")

        assertEquals("/api/practica/v1/productos?categoria=Accesorios", servidor.takeRequest().path)
        assertEquals(14990, catalogo.productos[0].precio)
        assertEquals("Accesorios", catalogo.productos[0].categoria)
    }
}
