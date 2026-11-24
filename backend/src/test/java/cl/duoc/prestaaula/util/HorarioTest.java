package cl.duoc.prestaaula.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;

import org.junit.jupiter.api.Test;

class HorarioTest {

    @Test
    void bloquesValidos() {
        assertTrue(Horario.esValido(1));
        assertTrue(Horario.esValido(8));
        assertFalse(Horario.esValido(0));
        assertFalse(Horario.esValido(9));
        assertFalse(Horario.esValido(null));
    }

    @Test
    void inicioYFinDeBloque() {
        assertEquals(LocalTime.of(8, 0), Horario.inicio(1));
        assertEquals(LocalTime.of(9, 30), Horario.fin(2));
        assertEquals(LocalTime.of(15, 30), Horario.fin(Horario.ULTIMO));
    }

    @Test
    void bloqueActualDuranteLaJornada() {
        assertEquals(1, Horario.bloqueActual(LocalTime.of(7, 30)));
        assertEquals(2, Horario.bloqueActual(LocalTime.of(8, 45)));
        assertEquals(3, Horario.bloqueActual(LocalTime.of(9, 35)));
        assertEquals(8, Horario.bloqueActual(LocalTime.of(15, 0)));
    }

    @Test
    void bloqueActualDespuesDeLaJornada() {
        assertNull(Horario.bloqueActual(LocalTime.of(15, 30)));
        assertNull(Horario.bloqueActual(LocalTime.of(18, 0)));
    }
}
