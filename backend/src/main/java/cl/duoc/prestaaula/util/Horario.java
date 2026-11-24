package cl.duoc.prestaaula.util;

import java.time.LocalTime;

// Bloques de clase del colegio, son los mismos que usa la app
public final class Horario {

    private static final LocalTime[] INICIOS = {
            LocalTime.of(8, 0), LocalTime.of(8, 45), LocalTime.of(9, 45), LocalTime.of(10, 30),
            LocalTime.of(11, 30), LocalTime.of(12, 15), LocalTime.of(14, 0), LocalTime.of(14, 45)
    };

    private static final LocalTime[] TERMINOS = {
            LocalTime.of(8, 45), LocalTime.of(9, 30), LocalTime.of(10, 30), LocalTime.of(11, 15),
            LocalTime.of(12, 15), LocalTime.of(13, 0), LocalTime.of(14, 45), LocalTime.of(15, 30)
    };

    public static final int ULTIMO = TERMINOS.length;

    private Horario() {
    }

    public static boolean esValido(Integer bloque) {
        return bloque != null && bloque >= 1 && bloque <= ULTIMO;
    }

    public static LocalTime inicio(int bloque) {
        return INICIOS[bloque - 1];
    }

    public static LocalTime fin(int bloque) {
        return TERMINOS[bloque - 1];
    }

    // Bloque en curso o el siguiente, null si ya termino la jornada
    public static Integer bloqueActual(LocalTime ahora) {
        for (int i = 0; i < TERMINOS.length; i++) {
            if (ahora.isBefore(TERMINOS[i])) return i + 1;
        }
        return null;
    }
}
