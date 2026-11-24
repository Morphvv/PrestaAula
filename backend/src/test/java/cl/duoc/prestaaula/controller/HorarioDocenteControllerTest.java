package cl.duoc.prestaaula.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.prestaaula.model.HorarioDocente;
import cl.duoc.prestaaula.service.HorarioDocenteService;

@WebMvcTest(HorarioDocenteController.class)
@ActiveProfiles("test")
class HorarioDocenteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HorarioDocenteService horarioDocenteService;

    @Test
    void listarHorarios() throws Exception {
        when(horarioDocenteService.listarHorarios())
                .thenReturn(List.of(new HorarioDocente(1L, 2L, 1, 3, "8° Básico B", "Lenguaje")));

        mockMvc.perform(get("/api/v1/horarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].docenteId").value(2))
                .andExpect(jsonPath("$[0].bloque").value(3))
                .andExpect(jsonPath("$[0].curso").value("8° Básico B"));
    }
}
