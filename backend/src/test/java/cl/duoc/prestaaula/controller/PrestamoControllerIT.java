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
import cl.duoc.prestaaula.dto.DevolucionRequest;
import cl.duoc.prestaaula.dto.EntregaRequest;
import cl.duoc.prestaaula.model.Condicion;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.model.Rol;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(RelojFijo.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PrestamoControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private PrestamoRepository prestamoRepository;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private Long cra;
    private Long maria;
    private Equipo proyector;
    private Reserva reserva;

    @BeforeEach
    void prepararBase() {
        cra = usuarioRepository.save(new Usuario(null, "Patricia Rojas", "cra@marcelapaz.cl", "1234", Rol.ENCARGADO_CRA)).getId();
        maria = usuarioRepository.save(new Usuario(null, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE)).getId();
        proyector = equipoRepository.save(new Equipo(null, "PR-01", "Proyector", "Epson", "", EstadoEquipo.DISPONIBLE, ""));
        reserva = reservaRepository.save(new Reserva(null, proyector.getId(), maria, "7° Básico A",
                RelojFijo.MANANA.toString(), 1, 2, EstadoReserva.PENDIENTE, 0L));
    }

    @Test
    void cicloCompletoDeEntregaYDevolucion() throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/prestamos/entrega")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EntregaRequest(reserva.getId(), Condicion.BUENO, "", cra))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.docenteId").value(maria.intValue()))
                .andReturn().getResponse().getContentAsString();
        Long prestamoId = objectMapper.readTree(respuesta).get("id").asLong();

        assertEquals(EstadoEquipo.PRESTADO, equipoRepository.findById(proyector.getId()).orElseThrow().getEstado());
        assertEquals(EstadoReserva.RETIRADA, reservaRepository.findById(reserva.getId()).orElseThrow().getEstado());

        mockMvc.perform(put("/api/v1/prestamos/" + prestamoId + "/confirmar").param("docenteId", String.valueOf(maria)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retiroConfirmado").value(true));

        mockMvc.perform(put("/api/v1/prestamos/" + prestamoId + "/devolucion")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DevolucionRequest(Condicion.INCOMPLETO, "Falta control remoto", cra))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.condicionDevolucion").value("INCOMPLETO"))
                .andExpect(jsonPath("$.devolucion").exists());

        assertEquals(EstadoEquipo.MANTENCION, equipoRepository.findById(proyector.getId()).orElseThrow().getEstado());
        assertEquals(EstadoReserva.FINALIZADA, reservaRepository.findById(reserva.getId()).orElseThrow().getEstado());
    }

    @Test
    void noSeEntregaDosVecesLaMismaReserva() throws Exception {
        mockMvc.perform(post("/api/v1/prestamos/entrega")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EntregaRequest(reserva.getId(), Condicion.BUENO, "", cra))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/prestamos/entrega")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EntregaRequest(reserva.getId(), Condicion.BUENO, "", cra))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Esta reserva ya fue procesada"));

        assertEquals(1, prestamoRepository.count());
    }

    @Test
    void entregaConDanoSinObservaciones() throws Exception {
        mockMvc.perform(post("/api/v1/prestamos/entrega")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EntregaRequest(reserva.getId(), Condicion.DANADO, "", cra))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Describe el estado del equipo en las observaciones"));

        mockMvc.perform(get("/api/v1/prestamos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
