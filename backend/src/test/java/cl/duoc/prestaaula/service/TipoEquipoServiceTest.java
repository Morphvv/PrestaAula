package cl.duoc.prestaaula.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.TipoEquipo;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.TipoEquipoRepository;

@ExtendWith(MockitoExtension.class)
class TipoEquipoServiceTest {

    @Mock
    private TipoEquipoRepository tipoEquipoRepository;

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private PrestamoRepository prestamoRepository;

    @InjectMocks
    private TipoEquipoService tipoEquipoService;

    @Test
    void crearTipoNormalizaElPrefijo() {
        when(tipoEquipoRepository.save(any(TipoEquipo.class))).thenAnswer(inv -> inv.getArgument(0));

        TipoEquipo resultado = tipoEquipoService.crearTipo(new TipoEquipo(null, " Mouse ", " ms "));

        assertEquals("Mouse", resultado.getNombre());
        assertEquals("MS", resultado.getPrefijo());
    }

    @Test
    void crearTipoConPrefijoInvalido() {
        ApiException ex = assertThrows(ApiException.class,
                () -> tipoEquipoService.crearTipo(new TipoEquipo(null, "Mouse", "M1")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void crearTipoRepetido() {
        when(tipoEquipoRepository.existsByNombreIgnoreCase("Notebook")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> tipoEquipoService.crearTipo(new TipoEquipo(null, "Notebook", "NX")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void eliminarTipoConEquipoPrestado() {
        when(tipoEquipoRepository.findById(1L)).thenReturn(Optional.of(new TipoEquipo(1L, "Notebook", "NB")));
        when(equipoRepository.findByTipoIgnoreCase("Notebook")).thenReturn(List.of(
                new Equipo(1L, "NB-01", "Notebook", "Lenovo", "", EstadoEquipo.PRESTADO, "")));

        ApiException ex = assertThrows(ApiException.class, () -> tipoEquipoService.eliminarTipo(1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(tipoEquipoRepository, never()).deleteById(1L);
    }

    @Test
    void eliminarTipoConEquiposBorraOLosDaDeBaja() {
        Equipo nuevo = new Equipo(1L, "NB-01", "Notebook", "Lenovo", "", EstadoEquipo.DISPONIBLE, "");
        Equipo usado = new Equipo(2L, "NB-02", "Notebook", "Lenovo", "", EstadoEquipo.DISPONIBLE, "");
        when(tipoEquipoRepository.findById(1L)).thenReturn(Optional.of(new TipoEquipo(1L, "Notebook", "NB")));
        when(equipoRepository.findByTipoIgnoreCase("Notebook")).thenReturn(List.of(nuevo, usado));
        when(prestamoRepository.existsByEquipoId(1L)).thenReturn(false);
        when(prestamoRepository.existsByEquipoId(2L)).thenReturn(true);

        tipoEquipoService.eliminarTipo(1L);

        verify(equipoRepository, times(1)).delete(nuevo);
        assertEquals(EstadoEquipo.DE_BAJA, usado.getEstado());
        verify(equipoRepository, times(1)).save(usado);
        verify(tipoEquipoRepository, times(1)).deleteById(1L);
    }

    @Test
    void eliminarTipoSinEquipos() {
        when(tipoEquipoRepository.findById(1L)).thenReturn(Optional.of(new TipoEquipo(1L, "Mouse", "MS")));
        when(equipoRepository.findByTipoIgnoreCase("Mouse")).thenReturn(List.of());

        tipoEquipoService.eliminarTipo(1L);

        verify(tipoEquipoRepository, times(1)).deleteById(1L);
    }
}
