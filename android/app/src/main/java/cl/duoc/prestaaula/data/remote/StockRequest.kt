package cl.duoc.prestaaula.data.remote

data class StockRequest(
    val tipo: String,
    val cantidad: Int,
    val marca: String,
    val modelo: String
)
