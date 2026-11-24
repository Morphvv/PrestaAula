package cl.duoc.prestaaula.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.duoc.prestaaula.model.HorarioDocente;
import cl.duoc.prestaaula.repository.HorarioDocenteRepository;

@ExtendWith(MockitoExtension.class)
class HorarioDocenteServiceTest {

    @Mock
    private HorarioDocenteRepository horarioDocenteRepository;

    @InjectMocks
    private HorarioDocenteService horarioDocenteService;

    @Test
    void listarHorarios() {
        HorarioDocente lunes = new HorarioDocente(1L, 2L, 1, 1, "7° Básico A", "Lenguaje");
        HorarioDocente martes = new HorarioDocente(2L, 2L, 2, 1, "7° Básico A", "Lenguaje");
        when(horarioDocenteRepository.findAll()).thenReturn(List.of(lunes, martes));

        List<HorarioDocente> resultado = horarioDocenteService.listarHorarios();

        assertEquals(2, resultado.size());
        assertEquals("7° Básico A", resultado.get(0).getCurso());
        verify(horarioDocenteRepository, times(1)).findAll();
    }
}
