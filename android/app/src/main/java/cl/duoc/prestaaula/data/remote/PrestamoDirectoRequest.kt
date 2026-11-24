package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.model.Condicion

data class PrestamoDirectoRequest(
    val equipoId: Long,
    val docenteId: Long,
    val curso: String,
    val hastaBloque: Int,
    val condicion: Condicion,
    val observaciones: String,
    val encargadoId: Long
)
