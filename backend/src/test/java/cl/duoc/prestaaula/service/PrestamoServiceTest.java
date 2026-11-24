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

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.prestaaula.RelojFijo;
import cl.duoc.prestaaula.dto.DevolucionRequest;
import cl.duoc.prestaaula.dto.EntregaRequest;
import cl.duoc.prestaaula.dto.PrestamoDirectoRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Condicion;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Prestamo;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class PrestamoServiceTest {

    @Mock
    private PrestamoRepository prestamoRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ArchivoFotoService archivoFotoService;

    @InjectMocks
    private PrestamoService prestamoService;

    private Equipo equipo;
    private Reserva reserva;
    private Prestamo prestamo;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(prestamoService, "reloj", RelojFijo.RELOJ);
        equipo = new Equipo(1L, "HD-02", "Cable HDMI", "Genérico", "3 metros", EstadoEquipo.DISPONIBLE, "");
        reserva = new Reserva(10L, 1L, 2L, "7° Básico A", "2026-12-02", 1, 2, EstadoReserva.PENDIENTE, 0L);
        prestamo = new Prestamo();
        prestamo.setId(20L);
        prestamo.setEquipoId(1L);
        prestamo.setDocenteId(2L);
        prestamo.setReservaId(10L);
        prestamo.setCurso("7° Básico A");
        prestamo.setRetiro(1_000L);
        prestamo.setEntregadoPorId(1L);
    }

    @Test
    void listarPrestamos() {
        when(prestamoRepository.findAll()).thenReturn(List.of(prestamo));

        List<Prestamo> resultado = prestamoService.listarPrestamos();

        assertEquals(1, resultado.size());
        verify(prestamoRepository, times(1)).findAll();
    }

    @Test
    void entregarReservaDejaElEquipoPrestado() {
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        Prestamo resultado = prestamoService.entregarReserva(new EntregaRequest(10L, Condicion.BUENO, "", 1L));

        assertEquals(2L, resultado.getDocenteId());
        assertEquals(10L, resultado.getReservaId());
        assertEquals("7° Básico A", resultado.getCurso());
        assertEquals(Condicion.BUENO, resultado.getCondicionEntrega());
        assertEquals(RelojFijo.RELOJ.millis(), resultado.getRetiro());
        assertNull(resultado.getDevolucion());
        assertEquals(EstadoEquipo.PRESTADO, equipo.getEstado());
        assertEquals(EstadoReserva.RETIRADA, reserva.getEstado());
        verify(equipoRepository, times(1)).save(equipo);
        verify(reservaRepository, times(1)).save(reserva);
    }

    @Test
    void entregarReservaYaProcesada() {
        reserva.setEstado(EstadoReserva.RETIRADA);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));

        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.entregarReserva(new EntregaRequest(10L, Condicion.BUENO, "", 1L)));

        assertEquals("Esta reserva ya fue procesada", ex.getMessage());
        verify(prestamoRepository, never()).save(any(Prestamo.class));
    }

    @Test
    void entregarEquipoQueNoHaSidoDevuelto() {
        equipo.setEstado(EstadoEquipo.PRESTADO);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));

        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.entregarReserva(new EntregaRequest(10L, Condicion.BUENO, "", 1L)));

        assertEquals("HD-02 aún no ha sido devuelto del préstamo anterior", ex.getMessage());
        verify(prestamoRepository, never()).save(any(Prestamo.class));
    }

    @Test
    void entregarEquipoEnMantencion() {
        equipo.setEstado(EstadoEquipo.MANTENCION);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));

        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.entregarReserva(new EntregaRequest(10L, Condicion.BUENO, "", 1L)));

        assertEquals("HD-02 no se puede prestar: en mantención", ex.getMessage());
    }

    @Test
    void entregarConDanoSinObservaciones() {
        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.entregarReserva(new EntregaRequest(10L, Condicion.DANADO, " ", 1L)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("Describe el estado del equipo en las observaciones", ex.getMessage());
        verify(reservaRepository, never()).findById(any());
    }

    @Test
    void entregarSinCondicion() {
        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.entregarReserva(new EntregaRequest(10L, null, "", 1L)));

        assertEquals("Indica el estado del equipo", ex.getMessage());
    }

    @Test
    void prestamoDirectoCreaReservaYPrestamo() {
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.contarChoques(1L, "2026-12-02", 3, 8)).thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> {
            Reserva nueva = inv.getArgument(0);
            nueva.setId(50L);
            return nueva;
        });
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        Prestamo resultado = prestamoService.prestamoDirecto(
                new PrestamoDirectoRequest(1L, 2L, " 2° Medio A ", 8, Condicion.BUENO, "", 1L));

        assertEquals(50L, resultado.getReservaId());
        assertEquals("2° Medio A", resultado.getCurso());
        assertEquals(EstadoEquipo.PRESTADO, equipo.getEstado());
        verify(reservaRepository, times(1)).save(any(Reserva.class));
    }

    @Test
    void prestamoDirectoConReservaDeOtroDocente() {
        when(usuarioRepository.existsById(2L)).thenReturn(true);
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.contarChoques(eq(1L), anyString(), anyInt(), anyInt())).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.prestamoDirecto(
                new PrestamoDirectoRequest(1L, 2L, "2° Medio A", 8, Condicion.BUENO, "", 1L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(reservaRepository, never()).save(any(Reserva.class));
        verify(prestamoRepository, never()).save(any(Prestamo.class));
    }

    @Test
    void prestamoDirectoSinCurso() {
        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.prestamoDirecto(
                new PrestamoDirectoRequest(1L, 2L, "", 8, Condicion.BUENO, "", 1L)));

        assertEquals("Indica el curso", ex.getMessage());
    }

    @Test
    void prestamoDirectoConDocenteNoExistente() {
        when(usuarioRepository.existsById(99L)).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.prestamoDirecto(
                new PrestamoDirectoRequest(1L, 99L, "2° Medio A", 8, Condicion.BUENO, "", 1L)));

        assertEquals("Docente no encontrado", ex.getMessage());
    }

    @Test
    void recibirEnBuenEstadoDejaDisponible() {
        equipo.setEstado(EstadoEquipo.PRESTADO);
        reserva.setEstado(EstadoReserva.RETIRADA);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        Prestamo resultado = prestamoService.recibirDevolucion(20L, new DevolucionRequest(Condicion.BUENO, "", 1L));

        assertEquals(RelojFijo.RELOJ.millis(), resultado.getDevolucion());
        assertEquals(Condicion.BUENO, resultado.getCondicionDevolucion());
        assertEquals(1L, resultado.getRecibidoPorId());
        assertEquals(EstadoEquipo.DISPONIBLE, equipo.getEstado());
        assertEquals(EstadoReserva.FINALIZADA, reserva.getEstado());
    }

    @Test
    void recibirDanadoEnviaAMantencion() {
        equipo.setEstado(EstadoEquipo.PRESTADO);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        Prestamo resultado = prestamoService.recibirDevolucion(20L,
                new DevolucionRequest(Condicion.DANADO, " Pantalla trizada ", 1L));

        assertEquals("Pantalla trizada", resultado.getObservacionesDevolucion());
        assertEquals(EstadoEquipo.MANTENCION, equipo.getEstado());
    }

    @Test
    void recibirIncompletoEnviaAMantencion() {
        equipo.setEstado(EstadoEquipo.PRESTADO);
        prestamo.setReservaId(null);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        prestamoService.recibirDevolucion(20L, new DevolucionRequest(Condicion.INCOMPLETO, "Falta cargador", 1L));

        assertEquals(EstadoEquipo.MANTENCION, equipo.getEstado());
        verify(reservaRepository, never()).findById(any());
    }

    @Test
    void recibirExtraviadoMarcaExtraviado() {
        equipo.setEstado(EstadoEquipo.PRESTADO);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(equipoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        prestamoService.recibirDevolucion(20L, new DevolucionRequest(Condicion.EXTRAVIADO, "No volvió", 1L));

        assertEquals(EstadoEquipo.EXTRAVIADO, equipo.getEstado());
    }

    @Test
    void recibirDevolucionYaRegistrada() {
        prestamo.setDevolucion(2_000L);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));

        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.recibirDevolucion(20L, new DevolucionRequest(Condicion.BUENO, "", 1L)));

        assertEquals("Esta devolución ya fue registrada", ex.getMessage());
        verify(prestamoRepository, never()).save(any(Prestamo.class));
    }

    @Test
    void recibirDevolucionDePrestamoNoExistente() {
        when(prestamoRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> prestamoService.recibirDevolucion(99L, new DevolucionRequest(Condicion.BUENO, "", 1L)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void guardarFotoDevolucion() {
        MockMultipartFile foto = new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", new byte[] { 1 });
        prestamo.setDevolucion(2_000L);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(archivoFotoService.guardar(foto)).thenReturn("abc.jpg");
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        Prestamo resultado = prestamoService.guardarFotoDevolucion(20L, foto);

        assertEquals("abc.jpg", resultado.getFotoDevolucion());
        verify(archivoFotoService, times(1)).guardar(foto);
    }

    @Test
    void guardarFotoAntesDeLaDevolucion() {
        MockMultipartFile foto = new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", new byte[] { 1 });
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));

        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.guardarFotoDevolucion(20L, foto));

        assertEquals("Registra primero la devolución del equipo", ex.getMessage());
        verify(archivoFotoService, never()).guardar(any());
    }

    @Test
    void cargarFotoDevolucion() {
        Resource archivo = new ByteArrayResource(new byte[] { 1, 2 });
        prestamo.setFotoDevolucion("abc.jpg");
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(archivoFotoService.cargar("abc.jpg")).thenReturn(Optional.of(archivo));

        Resource resultado = prestamoService.cargarFotoDevolucion(20L);

        assertEquals(archivo, resultado);
    }

    @Test
    void cargarFotoDePrestamoSinFoto() {
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));

        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.cargarFotoDevolucion(20L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals("Este préstamo no tiene foto", ex.getMessage());
    }

    @Test
    void confirmarRetiroPropio() {
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        Prestamo resultado = prestamoService.confirmarRetiro(20L, 2L);

        assertTrue(resultado.getRetiroConfirmado());
    }

    @Test
    void confirmarRetiroAjeno() {
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));

        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.confirmarRetiro(20L, 3L));

        assertEquals("Este préstamo no está a tu nombre", ex.getMessage());
    }

    @Test
    void avisarDevolucion() {
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);

        Prestamo resultado = prestamoService.avisarDevolucion(20L, 2L);

        assertNotNull(resultado.getDevolucionAvisada());
        assertTrue(resultado.getRetiroConfirmado());
        assertNull(resultado.getDevolucion());
    }

    @Test
    void avisarDevolucionDePrestamoCerrado() {
        prestamo.setDevolucion(2_000L);
        when(prestamoRepository.findById(20L)).thenReturn(Optional.of(prestamo));

        ApiException ex = assertThrows(ApiException.class, () -> prestamoService.avisarDevolucion(20L, 2L));

        assertEquals("Este préstamo ya fue cerrado", ex.getMessage());
    }
}
