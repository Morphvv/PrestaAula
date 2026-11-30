package cl.duoc.prestaaula.data.remote

data class ProductoDto(
    val id: Int,
    val nombre: String,
    val categoria: String,
    val precio: Int,
    val descripcion: String
)
