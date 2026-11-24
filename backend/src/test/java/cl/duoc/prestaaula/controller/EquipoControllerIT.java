package cl.duoc.prestaaula.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.RelojFijo;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(RelojFijo.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EquipoControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private Equipo nuevoEquipo(String codigo) {
        return new Equipo(null, codigo, "Notebook", "Lenovo", "ThinkPad E14", EstadoEquipo.DISPONIBLE, "");
    }

    @Test
    void crearYListarEquipos() throws Exception {
        mockMvc.perform(post("/api/v1/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(nuevoEquipo("nb-01"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.codigoInterno").value("NB-01"));

        mockMvc.perform(post("/api/v1/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(nuevoEquipo("NB-02"))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/equipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void crearEquipoConCodigoRepetido() throws Exception {
        equipoRepository.save(nuevoEquipo("NB-01"));

        mockMvc.perform(post("/api/v1/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(nuevoEquipo("nb-01"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un equipo con el código NB-01"));
    }

    @Test
    void actualizarYCambiarEstado() throws Exception {
        Equipo guardado = equipoRepository.save(nuevoEquipo("NB-01"));
        Equipo datos = nuevoEquipo("NB-01");
        datos.setNotas("Incluye cargador");

        mockMvc.perform(put("/api/v1/equipos/" + guardado.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(datos)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notas").value("Incluye cargador"));

        mockMvc.perform(put("/api/v1/equipos/" + guardado.getId() + "/estado").param("estado", "MANTENCION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("MANTENCION"));

        mockMvc.perform(put("/api/v1/equipos/" + guardado.getId() + "/estado").param("estado", "PRESTADO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eliminarEquipoSinHistorial() throws Exception {
        Equipo guardado = equipoRepository.save(nuevoEquipo("NB-01"));

        mockMvc.perform(delete("/api/v1/equipos/" + guardado.getId()))
                .andExpect(status().isNoContent());

        assertFalse(equipoRepository.existsById(guardado.getId()));
    }

    @Test
    void eliminarEquipoConReservas() throws Exception {
        Equipo guardado = equipoRepository.save(nuevoEquipo("NB-01"));
        reservaRepository.save(new Reserva(null, guardado.getId(), 2L, "7° Básico A", "2026-12-01", 1, 2, EstadoReserva.PENDIENTE, 0L));

        mockMvc.perform(delete("/api/v1/equipos/" + guardado.getId()))
                .andExpect(status().isConflict());

        assertEquals(1, equipoRepository.count());
    }

    @Test
    void obtenerEquipoNoExistente() throws Exception {
        mockMvc.perform(get("/api/v1/equipos/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Equipo no encontrado"));
    }
}
