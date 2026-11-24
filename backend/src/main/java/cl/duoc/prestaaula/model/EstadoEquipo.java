package cl.duoc.prestaaula.model;

public enum EstadoEquipo {
    DISPONIBLE("Disponible"),
    PRESTADO("Prestado"),
    MANTENCION("En mantención"),
    EXTRAVIADO("Extraviado"),
    DE_BAJA("De baja");

    private final String etiqueta;

    EstadoEquipo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
