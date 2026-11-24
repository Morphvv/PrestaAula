package cl.duoc.prestaaula.data.remote

data class ReservaRequest(
    val equipoId: Long,
    val docenteId: Long,
    val curso: String,
    val fecha: String,
    val bloqueInicio: Int,
    val bloqueFin: Int
)
