package cl.duoc.prestaaula.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.prestaaula.dto.ReservaRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.service.ReservaService;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(ReservaController.class)
@ActiveProfiles("test")
class ReservaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservaService reservaService;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private Reserva reserva;

    @BeforeEach
    void setUp() {
        reserva = new Reserva(5L, 1L, 2L, "8° Básico B", "2026-12-01", 3, 4, EstadoReserva.PENDIENTE, 0L);
    }

    @Test
    void listarReservas() throws Exception {
        when(reservaService.listarReservas()).thenReturn(List.of(reserva));

        mockMvc.perform(get("/api/v1/reservas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fecha").value("2026-12-01"))
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
    }

    @Test
    void crearReserva() throws Exception {
        when(reservaService.reservar(any(ReservaRequest.class))).thenReturn(reserva);

        mockMvc.perform(post("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReservaRequest(1L, 2L, "8° Básico B", "2026-12-01", 3, 4))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/reservas/5"))
                .andExpect(jsonPath("$.bloqueInicio").value(3))
                .andExpect(jsonPath("$.bloqueFin").value(4));
    }

    @Test
    void crearReservaConChoque() throws Exception {
        when(reservaService.reservar(any(ReservaRequest.class)))
                .thenThrow(ApiException.conflicto("NB-01 ya está reservado en ese horario. Elige otro equipo o bloque."));

        mockMvc.perform(post("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReservaRequest(1L, 2L, "8° Básico B", "2026-12-01", 3, 4))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("NB-01 ya está reservado en ese horario. Elige otro equipo o bloque."));
    }

    @Test
    void cancelarReserva() throws Exception {
        reserva.setEstado(EstadoReserva.CANCELADA);
        when(reservaService.cancelarReserva(5L, 2L)).thenReturn(reserva);

        mockMvc.perform(put("/api/v1/reservas/5/cancelar").param("docenteId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
    }

    @Test
    void cancelarReservaDeOtroDocente() throws Exception {
        when(reservaService.cancelarReserva(5L, 3L))
                .thenThrow(ApiException.conflicto("Solo puedes cancelar tus propias reservas"));

        mockMvc.perform(put("/api/v1/reservas/5/cancelar").param("docenteId", "3"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Solo puedes cancelar tus propias reservas"));
    }
}
