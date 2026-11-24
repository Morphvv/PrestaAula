package cl.duoc.prestaaula.data

import cl.duoc.prestaaula.data.model.PrestamoDetalle
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Bloque(val numero: Int, val inicio: LocalTime, val fin: LocalTime)

// Bloques de clase del colegio, si cambia la jornada solo hay que tocar esta lista
object Horario {
    val bloques = listOf(
        Bloque(1, LocalTime.of(8, 0), LocalTime.of(8, 45)),
        Bloque(2, LocalTime.of(8, 45), LocalTime.of(9, 30)),
        Bloque(3, LocalTime.of(9, 45), LocalTime.of(10, 30)),
        Bloque(4, LocalTime.of(10, 30), LocalTime.of(11, 15)),
        Bloque(5, LocalTime.of(11, 30), LocalTime.of(12, 15)),
        Bloque(6, LocalTime.of(12, 15), LocalTime.of(13, 0)),
        Bloque(7, LocalTime.of(14, 0), LocalTime.of(14, 45)),
        Bloque(8, LocalTime.of(14, 45), LocalTime.of(15, 30))
    )

    val ultimo: Int get() = bloques.last().numero

    fun bloque(numero: Int): Bloque = bloques.first { it.numero == numero }

    // Devuelve el bloque que esta en curso o el siguiente, null si ya termino la jornada
    fun bloqueActual(ahora: LocalTime = Fechas.ahora()): Int? =
        bloques.firstOrNull { ahora < it.fin }?.numero

    fun rango(inicio: Int, fin: Int): String =
        if (inicio == fin) "Bloque $inicio (${bloque(inicio).inicio}–${bloque(inicio).fin})"
        else "Bloques $inicio–$fin (${bloque(inicio).inicio}–${bloque(fin).fin})"
}

// Utilidades para mostrar fechas en español de Chile
object Fechas {
    private val locale = Locale.forLanguageTag("es-CL")
    private val fmtLarga = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale)
    private val fmtCorta = DateTimeFormatter.ofPattern("EEE dd/MM", locale)
    private val fmtFechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", locale)

    // La app toma la fecha y hora de este reloj, los tests lo reemplazan por uno fijo.
    // Usa la hora de Chile aunque el celular o el emulador esten en otra zona horaria.
    val zonaColegio: ZoneId = ZoneId.of("America/Santiago")
    var reloj: Clock = Clock.system(zonaColegio)

    fun hoy(): LocalDate = LocalDate.now(reloj)

    fun ahora(): LocalTime = LocalTime.now(reloj)

    fun ahoraMillis(): Long = reloj.millis()

    fun larga(fecha: LocalDate): String = fecha.format(fmtLarga).replaceFirstChar { it.uppercase() }

    fun corta(iso: String): String = LocalDate.parse(iso).format(fmtCorta).replaceFirstChar { it.uppercase() }

    fun fechaHora(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(reloj.zone).format(fmtFechaHora)

    fun millis(fecha: LocalDate, hora: LocalTime): Long =
        fecha.atTime(hora).atZone(reloj.zone).toInstant().toEpochMilli()
}

// Un prestamo esta atrasado si pasaron 15 minutos desde que termino el ultimo bloque reservado
fun PrestamoDetalle.estaAtrasado(ahora: LocalDateTime = LocalDateTime.now(Fechas.reloj)): Boolean {
    if (prestamo.devolucion != null) return false
    val fecha = fechaReserva ?: return false
    val bloqueFin = bloqueFinReserva ?: return false
    val limite = LocalDate.parse(fecha).atTime(Horario.bloque(bloqueFin).fin).plusMinutes(15)
    return ahora.isAfter(limite)
}
