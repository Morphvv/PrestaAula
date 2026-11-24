package cl.duoc.prestaaula.data

import cl.duoc.prestaaula.crearPrestamo
import cl.duoc.prestaaula.crearPrestamoDetalle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class HorarioTest {

    @Test
    fun rangoDeUnBloque() {
        assertEquals("Bloque 1 (08:00–08:45)", Horario.rango(1, 1))
    }

    @Test
    fun rangoDeVariosBloques() {
        assertEquals("Bloques 3–4 (09:45–11:15)", Horario.rango(3, 4))
    }

    @Test
    fun bloqueActualDuranteLaJornada() {
        assertEquals(1, Horario.bloqueActual(LocalTime.of(7, 30)))
        assertEquals(2, Horario.bloqueActual(LocalTime.of(8, 45)))
        assertEquals(3, Horario.bloqueActual(LocalTime.of(9, 35)))
    }

    @Test
    fun bloqueActualDespuesDeLaJornada() {
        assertNull(Horario.bloqueActual(LocalTime.of(15, 30)))
    }

    @Test
    fun prestamoAtrasadoDespuesDeQuinceMinutos() {
        val detalle = crearPrestamoDetalle(fecha = LocalDate.of(2026, 12, 1), bloqueFin = 2)

        assertFalse(detalle.estaAtrasado(LocalDate.of(2026, 12, 1).atTime(9, 45)))
        assertTrue(detalle.estaAtrasado(LocalDate.of(2026, 12, 1).atTime(9, 46)))
    }

    @Test
    fun prestamoDevueltoNoEstaAtrasado() {
        val detalle = crearPrestamoDetalle(crearPrestamo(devolucion = 2_000L), fecha = LocalDate.of(2026, 12, 1))

        assertFalse(detalle.estaAtrasado(LocalDate.of(2026, 12, 2).atTime(8, 0)))
    }

    @Test
    fun prestamoSinReservaNoEstaAtrasado() {
        val detalle = crearPrestamoDetalle(fecha = null, bloqueFin = null)

        assertFalse(detalle.estaAtrasado(LocalDate.of(2026, 12, 2).atTime(8, 0)))
    }
}
