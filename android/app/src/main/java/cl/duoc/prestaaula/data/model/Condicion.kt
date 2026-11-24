package cl.duoc.prestaaula.data.model

enum class Condicion(val etiqueta: String) {
    BUENO("Buen estado"),
    CON_OBSERVACIONES("Con observaciones"),
    DANADO("Dañado"),
    INCOMPLETO("Incompleto"),
    EXTRAVIADO("Extraviado")
}
