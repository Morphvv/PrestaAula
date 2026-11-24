package cl.duoc.prestaaula.data.model

import androidx.room.Embedded

data class PrestamoDetalle(
    @Embedded val prestamo: Prestamo,
    val codigoEquipo: String,
    val tipoEquipo: String,
    val marcaEquipo: String,
    val nombreDocente: String,
    val fechaReserva: String?,
    val bloqueFinReserva: Int?
)
