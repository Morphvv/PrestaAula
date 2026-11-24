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

import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.service.EquipoService;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(EquipoController.class)
@ActiveProfiles("test")
class EquipoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EquipoService equipoService;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private Equipo equipo;

    @BeforeEach
    void setUp() {
        equipo = new Equipo(1L, "NB-01", "Notebook", "Lenovo", "ThinkPad E14", EstadoEquipo.DISPONIBLE, "");
    }

    @Test
    void listarEquipos() throws Exception {
        Equipo otro = new Equipo(2L, "PR-01", "Proyector", "Epson", "PowerLite X49", EstadoEquipo.MANTENCION, "");
        when(equipoService.listarEquipos()).thenReturn(List.of(equipo, otro));

        mockMvc.perform(get("/api/v1/equipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].codigoInterno").value("NB-01"))
                .andExpect(jsonPath("$[1].estado").value("MANTENCION"));
    }

    @Test
    void obtenerPorIdExistente() throws Exception {
        when(equipoService.obtenerPorId(1L)).thenReturn(equipo);

        mockMvc.perform(get("/api/v1/equipos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tipo").value("Notebook"))
                .andExpect(jsonPath("$.marca").value("Lenovo"))
                .andExpect(jsonPath("$.modelo").value("ThinkPad E14"))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
    }

    @Test
    void obtenerPorIdNoExistente() throws Exception {
        when(equipoService.obtenerPorId(99L)).thenThrow(ApiException.noEncontrado("Equipo no encontrado"));

        mockMvc.perform(get("/api/v1/equipos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Equipo no encontrado"));
    }

    @Test
    void crearEquipo() throws Exception {
        when(equipoService.crearEquipo(any(Equipo.class))).thenReturn(equipo);

        mockMvc.perform(post("/api/v1/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(equipo)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/equipos/1"))
                .andExpect(jsonPath("$.codigoInterno").value("NB-01"));
    }

    @Test
    void crearEquipoConCodigoRepetido() throws Exception {
        when(equipoService.crearEquipo(any(Equipo.class)))
                .thenThrow(ApiException.conflicto("Ya existe un equipo con el código NB-01"));

        mockMvc.perform(post("/api/v1/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(equipo)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un equipo con el código NB-01"));
    }

    @Test
    void crearEquipoConJsonInvalido() throws Exception {
        mockMvc.perform(post("/api/v1/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigoInterno\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los datos enviados no tienen el formato correcto"));
    }

    @Test
    void actualizarEquipo() throws Exception {
        equipo.setModelo("ThinkPad E16");
        when(equipoService.actualizarEquipo(eq(1L), any(Equipo.class))).thenReturn(equipo);

        mockMvc.perform(put("/api/v1/equipos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(equipo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelo").value("ThinkPad E16"));
    }

    @Test
    void cambiarEstado() throws Exception {
        equipo.setEstado(EstadoEquipo.MANTENCION);
        when(equipoService.cambiarEstado(1L, EstadoEquipo.MANTENCION)).thenReturn(equipo);

        mockMvc.perform(put("/api/v1/equipos/1/estado").param("estado", "MANTENCION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("MANTENCION"));
    }

    @Test
    void cambiarEstadoConValorInvalido() throws Exception {
        mockMvc.perform(put("/api/v1/equipos/1/estado").param("estado", "VOLANDO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los datos enviados no tienen el formato correcto"));
    }

    @Test
    void eliminarEquipo() throws Exception {
        doNothing().when(equipoService).eliminarEquipo(1L);

        mockMvc.perform(delete("/api/v1/equipos/1"))
                .andExpect(status().isNoContent());

        verify(equipoService, times(1)).eliminarEquipo(1L);
    }

    @Test
    void eliminarEquipoConHistorial() throws Exception {
        doThrow(ApiException.conflicto("El equipo tiene reservas o préstamos registrados. Dalo de baja en vez de eliminarlo."))
                .when(equipoService).eliminarEquipo(1L);

        mockMvc.perform(delete("/api/v1/equipos/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
