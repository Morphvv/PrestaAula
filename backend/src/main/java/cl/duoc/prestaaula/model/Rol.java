package cl.duoc.prestaaula.model;

public enum Rol {
    DOCENTE("Docente"),
    ENCARGADO_CRA("Encargado CRA"),
    JEFE_UTP("Jefe UTP"),
    ADMINISTRACION("Jefe Adm. y Finanzas");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
