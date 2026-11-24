package cl.duoc.prestaaula.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.prestaaula.RelojFijo;
import cl.duoc.prestaaula.dto.ReservaRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ReservaService reservaService;

    private Equipo equipo;
    private LocalDate fecha;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(reservaService, "reloj", RelojFijo.RELOJ);
        equipo = new Equipo(1L, "NB-01", "Notebook", "Lenovo", "ThinkPad E14", EstadoEquipo.DISPONIBLE, "");
        fecha = RelojFijo.MANANA;
    }

    private ReservaRequest solicitud(String curso, LocalDate dia, int inicio, int fin) {
        return new ReservaRequest(1L, 2L, curso, dia.toString(), inicio, fin);
    }

    @Test
    void listarReservasMarcaLasNoRetiradas() {
        Reserva reserva = new Reserva(1L, 1L, 2L, "7° Básico A", fecha.toString(), 1, 2, EstadoReserva.PENDIENTE, 0L);
        when(reservaRepository.findAll()).thenReturn(List.of(reserva));

        List<Reserva> resultado = reservaService.listarReservas();

        assertEquals(1, resultado.size());
        verify(reservaRepository, times(1)).marcarNoRetiradas("2026-12-02");
    }

    @Test
    void reservarSinChoque() {
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.contarChoques(1L, fecha.toString(), 3, 4)).thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva resultado = reservaService.reservar(solicitud("  8° Básico B ", fecha, 3, 4));

        assertEquals("8° Básico B", resultado.getCurso());
        assertEquals(fecha.toString(), resultado.getFecha());
        assertEquals(EstadoReserva.PENDIENTE, resultado.getEstado());
        assertEquals(RelojFijo.RELOJ.millis(), resultado.getCreadaEn());
        verify(reservaRepository, times(1)).save(any(Reserva.class));
    }

    @Test
    void reservarConChoqueDeHorario() {
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.contarChoques(1L, fecha.toString(), 3, 4)).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", fecha, 3, 4)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("NB-01 ya está reservado en ese horario. Elige otro equipo o bloque.", ex.getMessage());
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void reservarEquipoEnMantencion() {
        equipo.setEstado(EstadoEquipo.MANTENCION);
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));

        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", fecha, 3, 4)));

        assertEquals("NB-01 no está disponible (en mantención)", ex.getMessage());
        verify(reservaRepository, never()).contarChoques(any(), anyString(), anyInt(), anyInt());
    }

    @Test
    void reservarEquipoNoExistente() {
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", fecha, 3, 4)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals("Equipo no encontrado", ex.getMessage());
    }

    @Test
    void reservarConDocenteNoExistente() {
        when(usuarioRepository.existsById(2L)).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", fecha, 3, 4)));

        assertEquals("Docente no encontrado", ex.getMessage());
        verify(equipoRepository, never()).buscarParaActualizar(any());
    }

    @Test
    void reservarEnFechaPasada() {
        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", RelojFijo.AYER, 3, 4)));

        assertEquals("No puedes reservar en una fecha pasada", ex.getMessage());
    }

    @Test
    void reservarEnFinDeSemana() {
        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", RelojFijo.SABADO, 3, 4)));

        assertEquals("Solo se puede reservar de lunes a viernes", ex.getMessage());
    }

    @Test
    void reservarHoyUnBloqueQueYaTermino() {
        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", RelojFijo.HOY, 1, 2)));

        assertEquals("Ese bloque ya terminó hoy", ex.getMessage());
    }

    @Test
    void reservarHoyUnBloqueQueNoHaTerminado() {
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.contarChoques(1L, "2026-12-02", 3, 4)).thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva resultado = reservaService.reservar(solicitud("8° Básico B", RelojFijo.HOY, 3, 4));

        assertEquals("2026-12-02", resultado.getFecha());
    }

    @Test
    void reservarSinCurso() {
        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("   ", fecha, 3, 4)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("Indica el curso", ex.getMessage());
    }

    @Test
    void reservarConRangoInvertido() {
        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", fecha, 5, 2)));

        assertEquals("Rango de bloques inválido", ex.getMessage());
    }

    @Test
    void reservarConBloqueFueraDeLaJornada() {
        ApiException ex = assertThrows(ApiException.class,
                () -> reservaService.reservar(solicitud("8° Básico B", fecha, 1, 9)));

        assertEquals("Rango de bloques inválido", ex.getMessage());
    }

    @Test
    void reservarConFechaMalEscrita() {
        ReservaRequest datos = new ReservaRequest(1L, 2L, "8° Básico B", "01-12-2026", 3, 4);

        ApiException ex = assertThrows(ApiException.class, () -> reservaService.reservar(datos));

        assertEquals("La fecha debe tener el formato yyyy-MM-dd", ex.getMessage());
    }

    @Test
    void cancelarReservaPropia() {
        Reserva reserva = new Reserva(5L, 1L, 2L, "7° Básico A", fecha.toString(), 1, 2, EstadoReserva.PENDIENTE, 0L);
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reserva));
        when(reservaRepository.save(reserva)).thenReturn(reserva);

        Reserva resultado = reservaService.cancelarReserva(5L, 2L);

        assertEquals(EstadoReserva.CANCELADA, resultado.getEstado());
    }

    @Test
    void cancelarReservaDeOtroDocente() {
        Reserva reserva = new Reserva(5L, 1L, 2L, "7° Básico A", fecha.toString(), 1, 2, EstadoReserva.PENDIENTE, 0L);
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reserva));

        ApiException ex = assertThrows(ApiException.class, () -> reservaService.cancelarReserva(5L, 3L));

        assertEquals("Solo puedes cancelar tus propias reservas", ex.getMessage());
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void cancelarReservaYaRetirada() {
        Reserva reserva = new Reserva(5L, 1L, 2L, "7° Básico A", fecha.toString(), 1, 2, EstadoReserva.RETIRADA, 0L);
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(reserva));

        ApiException ex = assertThrows(ApiException.class, () -> reservaService.cancelarReserva(5L, 2L));

        assertEquals("Solo se pueden cancelar reservas pendientes", ex.getMessage());
    }

    @Test
    void cancelarReservaNoExistente() {
        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> reservaService.cancelarReserva(99L, 2L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}
