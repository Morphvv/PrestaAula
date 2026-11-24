package cl.duoc.prestaaula.model;

public enum Condicion {
    BUENO("Buen estado"),
    CON_OBSERVACIONES("Con observaciones"),
    DANADO("Dañado"),
    INCOMPLETO("Incompleto"),
    EXTRAVIADO("Extraviado");

    private final String etiqueta;

    Condicion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
