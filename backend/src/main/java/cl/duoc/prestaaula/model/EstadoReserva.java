package cl.duoc.prestaaula.model;

public enum EstadoReserva {
    PENDIENTE("Pendiente de retiro"),
    RETIRADA("Retirada"),
    FINALIZADA("Finalizada"),
    CANCELADA("Cancelada"),
    NO_RETIRADA("No retirada");

    private final String etiqueta;

    EstadoReserva(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
