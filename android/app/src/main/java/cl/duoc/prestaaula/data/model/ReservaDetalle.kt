package cl.duoc.prestaaula.data.model

import androidx.room.Embedded

data class ReservaDetalle(
    @Embedded val reserva: Reserva,
    val codigoEquipo: String,
    val tipoEquipo: String,
    val marcaEquipo: String,
    val nombreDocente: String
)
