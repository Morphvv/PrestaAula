package cl.duoc.prestaaula

import cl.duoc.prestaaula.data.Fechas
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

val ZONA: ZoneId = ZoneId.of("America/Santiago")
val HOY: LocalDate = LocalDate.of(2026, 12, 2)
val MANANA: LocalDate = LocalDate.of(2026, 12, 3)
val AYER: LocalDate = LocalDate.of(2026, 12, 1)
val SABADO: LocalDate = LocalDate.of(2026, 12, 5)

class RelojFijoRule : TestWatcher() {
    override fun starting(description: Description) {
        Fechas.reloj = Clock.fixed(ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, ZONA).toInstant(), ZONA)
    }

    override fun finished(description: Description) {
        Fechas.reloj = Clock.system(Fechas.zonaColegio)
    }
}
