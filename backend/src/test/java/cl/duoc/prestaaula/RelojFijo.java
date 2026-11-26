package cl.duoc.prestaaula;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class RelojFijo {

    public static final ZoneId ZONA = ZoneId.of("America/Santiago");
    public static final Clock RELOJ = Clock.fixed(ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, ZONA).toInstant(), ZONA);
    public static final LocalDate HOY = LocalDate.of(2026, 12, 2);
    public static final LocalDate MANANA = LocalDate.of(2026, 12, 3);
    public static final LocalDate AYER = LocalDate.of(2026, 12, 1);
    public static final LocalDate SABADO = LocalDate.of(2026, 12, 5);

    @Bean
    @Primary
    public Clock relojFijo() {
        return RELOJ;
    }
}
