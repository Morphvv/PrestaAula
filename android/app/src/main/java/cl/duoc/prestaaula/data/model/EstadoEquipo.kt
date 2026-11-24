package cl.duoc.prestaaula.data.model

enum class EstadoEquipo(val etiqueta: String) {
    DISPONIBLE("Disponible"),
    PRESTADO("Prestado"),
    MANTENCION("En mantención"),
    EXTRAVIADO("Extraviado"),
    DE_BAJA("De baja")
}
