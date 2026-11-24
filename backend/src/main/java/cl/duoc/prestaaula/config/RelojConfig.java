package cl.duoc.prestaaula.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Las fechas y horas se toman de este reloj y no directo del sistema,
// asi los tests pueden fijar el dia y la hora y dan el mismo resultado siempre.
// Usa la hora de Chile aunque el PC este configurado en otra zona horaria.
@Configuration
public class RelojConfig {

    @Bean
    public Clock reloj() {
        return Clock.system(ZoneId.of("America/Santiago"));
    }
}
