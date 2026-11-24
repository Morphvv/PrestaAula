package cl.duoc.prestaaula.data.model

enum class EstadoReserva(val etiqueta: String) {
    PENDIENTE("Pendiente de retiro"),
    RETIRADA("Retirada"),
    FINALIZADA("Finalizada"),
    CANCELADA("Cancelada"),
    NO_RETIRADA("No retirada")
}
