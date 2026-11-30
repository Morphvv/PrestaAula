package cl.duoc.prestaaula.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EquiposApi {

    @GET("equipos")
    suspend fun listarEquipos(
        @Query("q") busqueda: String? = null,
        @Query("disponible") disponible: Boolean? = null
    ): CatalogoDto

    @GET("equipos/{id}")
    suspend fun obtenerEquipo(@Path("id") id: Int): EquipoDto

    @GET("productos")
    suspend fun listarProductos(
        @Query("q") busqueda: String? = null,
        @Query("categoria") categoria: String? = null
    ): CatalogoProductosDto
}
