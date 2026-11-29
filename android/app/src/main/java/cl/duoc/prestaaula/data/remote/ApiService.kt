package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.TipoEquipo
import cl.duoc.prestaaula.data.model.Usuario
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/v1/usuarios/login")
    suspend fun login(@Body datos: LoginRequest): Response<Usuario>

    @GET("api/v1/usuarios")
    suspend fun listarUsuarios(): Response<List<Usuario>>

    @POST("api/v1/usuarios")
    suspend fun crearDocente(@Body usuario: Usuario): Response<Usuario>

    @PUT("api/v1/usuarios/{id}")
    suspend fun actualizarDocente(@Path("id") id: Long, @Body usuario: Usuario): Response<Usuario>

    @DELETE("api/v1/usuarios/{id}")
    suspend fun eliminarDocente(@Path("id") id: Long): Response<Unit>

    @GET("api/v1/tipos")
    suspend fun listarTipos(): Response<List<TipoEquipo>>

    @POST("api/v1/tipos")
    suspend fun crearTipo(@Body tipo: TipoEquipo): Response<TipoEquipo>

    @PUT("api/v1/tipos/{id}")
    suspend fun actualizarTipo(@Path("id") id: Long, @Body tipo: TipoEquipo): Response<TipoEquipo>

    @DELETE("api/v1/tipos/{id}")
    suspend fun eliminarTipo(@Path("id") id: Long): Response<Unit>

    @POST("api/v1/equipos/stock")
    suspend fun agregarStock(@Body datos: StockRequest): Response<List<Equipo>>

    @DELETE("api/v1/equipos/stock")
    suspend fun quitarStock(@Query("tipo") tipo: String, @Query("cantidad") cantidad: Int): Response<Unit>

    @GET("api/v1/horarios")
    suspend fun listarHorarios(): Response<List<HorarioDocente>>

    @GET("api/v1/equipos")
    suspend fun listarEquipos(): Response<List<Equipo>>

    @POST("api/v1/equipos")
    suspend fun crearEquipo(@Body equipo: Equipo): Response<Equipo>

    @PUT("api/v1/equipos/{id}")
    suspend fun actualizarEquipo(@Path("id") id: Long, @Body equipo: Equipo): Response<Equipo>

    @PUT("api/v1/equipos/{id}/estado")
    suspend fun cambiarEstadoEquipo(@Path("id") id: Long, @Query("estado") estado: EstadoEquipo): Response<Equipo>

    @DELETE("api/v1/equipos/{id}")
    suspend fun eliminarEquipo(@Path("id") id: Long): Response<Unit>

    @GET("api/v1/reservas")
    suspend fun listarReservas(): Response<List<Reserva>>

    @POST("api/v1/reservas")
    suspend fun crearReserva(@Body datos: ReservaRequest): Response<Reserva>

    @PUT("api/v1/reservas/{id}/cancelar")
    suspend fun cancelarReserva(@Path("id") id: Long, @Query("docenteId") docenteId: Long): Response<Reserva>

    @GET("api/v1/prestamos")
    suspend fun listarPrestamos(): Response<List<Prestamo>>

    @POST("api/v1/prestamos")
    suspend fun prestamoDirecto(@Body datos: PrestamoDirectoRequest): Response<Prestamo>

    @POST("api/v1/prestamos/entrega")
    suspend fun entregarReserva(@Body datos: EntregaRequest): Response<Prestamo>

    @PUT("api/v1/prestamos/{id}/devolucion")
    suspend fun recibirDevolucion(@Path("id") id: Long, @Body datos: DevolucionRequest): Response<Prestamo>

    @Multipart
    @POST("api/v1/prestamos/{id}/foto")
    suspend fun subirFotoDevolucion(@Path("id") id: Long, @Part foto: MultipartBody.Part): Response<Prestamo>

    @PUT("api/v1/prestamos/{id}/confirmar")
    suspend fun confirmarRetiro(@Path("id") id: Long, @Query("docenteId") docenteId: Long): Response<Prestamo>

    @PUT("api/v1/prestamos/{id}/aviso")
    suspend fun avisarDevolucion(@Path("id") id: Long, @Query("docenteId") docenteId: Long): Response<Prestamo>
}
