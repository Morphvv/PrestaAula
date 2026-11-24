package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.model.Condicion

data class DevolucionRequest(
    val condicion: Condicion,
    val observaciones: String,
    val encargadoId: Long
)
