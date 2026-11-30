package cl.duoc.prestaaula.data.remote

data class EquipoDto(
    val id: Int,
    val nombre: String,
    val disponible: Boolean,
    val ubicacion: String?
)
