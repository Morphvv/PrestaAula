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
import cl.duoc.prestaaula.dto.ReservaRequest;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.model.Rol;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(RelojFijo.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservaControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private Long maria;
    private Long carlos;
    private Long notebook;
    private String fecha;

    @BeforeEach
    void prepararBase() {
        maria = usuarioRepository.save(new Usuario(null, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE)).getId();
        carlos = usuarioRepository.save(new Usuario(null, "Carlos Silva", "csilva@marcelapaz.cl", "2222", Rol.DOCENTE)).getId();
        notebook = equipoRepository.save(new Equipo(null, "NB-01", "Notebook", "Lenovo", "", EstadoEquipo.DISPONIBLE, "")).getId();
        fecha = RelojFijo.MANANA.toString();
    }

    private String reserva(Long docente, int inicio, int fin) throws Exception {
        return objectMapper.writeValueAsString(new ReservaRequest(notebook, docente, "8° Básico B", fecha, inicio, fin));
    }

    @Test
    void reservarYDetectarChoque() throws Exception {
        mockMvc.perform(post("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reserva(maria, 3, 4)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        mockMvc.perform(post("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reserva(carlos, 4, 5)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("NB-01 ya está reservado en ese horario. Elige otro equipo o bloque."));

        mockMvc.perform(post("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reserva(carlos, 5, 6)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/reservas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void cancelarLiberaElBloque() throws Exception {
        Reserva guardada = reservaRepository.save(new Reserva(null, notebook, maria, "8° Básico B", fecha, 3, 4, EstadoReserva.PENDIENTE, 0L));

        mockMvc.perform(put("/api/v1/reservas/" + guardada.getId() + "/cancelar").param("docenteId", String.valueOf(carlos)))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/v1/reservas/" + guardada.getId() + "/cancelar").param("docenteId", String.valueOf(maria)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mockMvc.perform(post("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reserva(carlos, 3, 4)))
                .andExpect(status().isCreated());
    }

    @Test
    void reservasPasadasQuedanNoRetiradas() throws Exception {
        Reserva antigua = reservaRepository.save(new Reserva(null, notebook, maria, "8° Básico B",
                RelojFijo.HOY.minusDays(3).toString(), 1, 2, EstadoReserva.PENDIENTE, 0L));

        mockMvc.perform(get("/api/v1/reservas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("NO_RETIRADA"));

        assertEquals(EstadoReserva.NO_RETIRADA, reservaRepository.findById(antigua.getId()).orElseThrow().getEstado());
    }
}
