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
import org.springframework.http.HttpStatus;

import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.Prestamo;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;

@ExtendWith(MockitoExtension.class)
class EquipoServiceTest {

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private PrestamoRepository prestamoRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @InjectMocks
    private EquipoService equipoService;

    private Equipo equipo;

    @BeforeEach
    void setUp() {
        equipo = new Equipo(1L, "NB-01", "Notebook", "Lenovo", "ThinkPad E14", EstadoEquipo.DISPONIBLE, "");
    }

    @Test
    void listarEquipos() {
        Equipo otro = new Equipo(2L, "PR-01", "Proyector", "Epson", "PowerLite X49", EstadoEquipo.DISPONIBLE, "");
        when(equipoRepository.findAllByOrderByTipoAscCodigoInternoAsc()).thenReturn(List.of(equipo, otro));

        List<Equipo> resultado = equipoService.listarEquipos();

        assertEquals(2, resultado.size());
        verify(equipoRepository, times(1)).findAllByOrderByTipoAscCodigoInternoAsc();
    }

    @Test
    void obtenerPorIdExistente() {
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));

        Equipo resultado = equipoService.obtenerPorId(1L);

        assertEquals("NB-01", resultado.getCodigoInterno());
    }

    @Test
    void obtenerPorIdNoExistente() {
        when(equipoRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.obtenerPorId(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals("Equipo no encontrado", ex.getMessage());
    }

    @Test
    void crearEquipoNormalizaLosDatos() {
        Equipo datos = new Equipo(0L, " nb-09 ", " Notebook ", " Lenovo ", null, null, null);
        when(equipoRepository.existsByCodigoInternoIgnoreCase("NB-09")).thenReturn(false);
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo resultado = equipoService.crearEquipo(datos);

        assertNull(resultado.getId());
        assertEquals("NB-09", resultado.getCodigoInterno());
        assertEquals("Notebook", resultado.getTipo());
        assertEquals("", resultado.getModelo());
        assertEquals(EstadoEquipo.DISPONIBLE, resultado.getEstado());
        verify(equipoRepository, times(1)).save(any(Equipo.class));
    }

    @Test
    void crearEquipoConCodigoRepetido() {
        when(equipoRepository.existsByCodigoInternoIgnoreCase("NB-01")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.crearEquipo(equipo));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("Ya existe un equipo con el código NB-01", ex.getMessage());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void crearEquipoComoPrestado() {
        equipo.setEstado(EstadoEquipo.PRESTADO);

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.crearEquipo(equipo));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void crearEquipoSinMarca() {
        equipo.setMarca("  ");

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.crearEquipo(equipo));

        assertEquals("Indica la marca", ex.getMessage());
    }

    @Test
    void crearEquipoSinCodigo() {
        equipo.setCodigoInterno("");

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.crearEquipo(equipo));

        assertEquals("Ingresa el número de identificación interno", ex.getMessage());
    }

    @Test
    void actualizarEquipoExistente() {
        Equipo datos = new Equipo(null, "NB-01", "Notebook", "Lenovo", "ThinkPad E16", EstadoEquipo.MANTENCION, "Teclado");
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(equipoRepository.existsByCodigoInternoIgnoreCaseAndIdNot("NB-01", 1L)).thenReturn(false);
        when(prestamoRepository.findFirstByEquipoIdAndDevolucionIsNull(1L)).thenReturn(Optional.empty());
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo resultado = equipoService.actualizarEquipo(1L, datos);

        assertEquals(1L, resultado.getId());
        assertEquals("ThinkPad E16", resultado.getModelo());
        assertEquals(EstadoEquipo.MANTENCION, resultado.getEstado());
    }

    @Test
    void actualizarEquipoNoExistente() {
        when(equipoRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.actualizarEquipo(99L, equipo));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void actualizarEquipoConCodigoDeOtro() {
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(equipoRepository.existsByCodigoInternoIgnoreCaseAndIdNot("NB-01", 1L)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.actualizarEquipo(1L, equipo));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void actualizarEquipoConPrestamoActivo() {
        Equipo datos = new Equipo(null, "NB-01", "Notebook", "Lenovo", "", EstadoEquipo.MANTENCION, "");
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(equipoRepository.existsByCodigoInternoIgnoreCaseAndIdNot("NB-01", 1L)).thenReturn(false);
        when(prestamoRepository.findFirstByEquipoIdAndDevolucionIsNull(1L)).thenReturn(Optional.of(new Prestamo()));

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.actualizarEquipo(1L, datos));

        assertEquals("El equipo tiene un préstamo activo. Registra primero la devolución.", ex.getMessage());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void cambiarEstado() {
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(prestamoRepository.findFirstByEquipoIdAndDevolucionIsNull(1L)).thenReturn(Optional.empty());
        when(equipoRepository.save(equipo)).thenReturn(equipo);

        Equipo resultado = equipoService.cambiarEstado(1L, EstadoEquipo.DE_BAJA);

        assertEquals(EstadoEquipo.DE_BAJA, resultado.getEstado());
        verify(equipoRepository, times(1)).save(equipo);
    }

    @Test
    void cambiarEstadoAPrestadoNoSePermite() {
        ApiException ex = assertThrows(ApiException.class,
                () -> equipoService.cambiarEstado(1L, EstadoEquipo.PRESTADO));

        assertEquals("El estado «Prestado» se asigna automáticamente al registrar un préstamo.", ex.getMessage());
        verify(equipoRepository, never()).findById(any());
    }

    @Test
    void cambiarEstadoConPrestamoActivo() {
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(prestamoRepository.findFirstByEquipoIdAndDevolucionIsNull(1L)).thenReturn(Optional.of(new Prestamo()));

        ApiException ex = assertThrows(ApiException.class,
                () -> equipoService.cambiarEstado(1L, EstadoEquipo.MANTENCION));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void eliminarEquipoSinHistorial() {
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.existsByEquipoId(1L)).thenReturn(false);
        when(prestamoRepository.existsByEquipoId(1L)).thenReturn(false);

        equipoService.eliminarEquipo(1L);

        verify(equipoRepository, times(1)).deleteById(1L);
    }

    @Test
    void eliminarEquipoConHistorial() {
        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(reservaRepository.existsByEquipoId(1L)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> equipoService.eliminarEquipo(1L));

        assertEquals("El equipo tiene reservas o préstamos registrados. Dalo de baja en vez de eliminarlo.", ex.getMessage());
        verify(equipoRepository, never()).deleteById(any());
    }
}
