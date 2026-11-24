package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.model.Condicion

data class EntregaRequest(
    val reservaId: Long,
    val condicion: Condicion,
    val observaciones: String,
    val encargadoId: Long
)
