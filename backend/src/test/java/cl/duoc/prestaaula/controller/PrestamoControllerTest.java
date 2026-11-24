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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.prestaaula.dto.DevolucionRequest;
import cl.duoc.prestaaula.dto.EntregaRequest;
import cl.duoc.prestaaula.dto.PrestamoDirectoRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Condicion;
import cl.duoc.prestaaula.model.Prestamo;
import cl.duoc.prestaaula.service.PrestamoService;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(PrestamoController.class)
@ActiveProfiles("test")
class PrestamoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PrestamoService prestamoService;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private Prestamo prestamo;

    @BeforeEach
    void setUp() {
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
    void listarPrestamos() throws Exception {
        when(prestamoService.listarPrestamos()).thenReturn(List.of(prestamo));

        mockMvc.perform(get("/api/v1/prestamos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].curso").value("7° Básico A"))
                .andExpect(jsonPath("$[0].condicionEntrega").value("BUENO"))
                .andExpect(jsonPath("$[0].retiroConfirmado").value(false));
    }

    @Test
    void prestamoDirecto() throws Exception {
        when(prestamoService.prestamoDirecto(any(PrestamoDirectoRequest.class))).thenReturn(prestamo);

        mockMvc.perform(post("/api/v1/prestamos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new PrestamoDirectoRequest(1L, 2L, "7° Básico A", 2, Condicion.BUENO, "", 1L))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/prestamos/20"));
    }

    @Test
    void entregarReserva() throws Exception {
        when(prestamoService.entregarReserva(any(EntregaRequest.class))).thenReturn(prestamo);

        mockMvc.perform(post("/api/v1/prestamos/entrega")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EntregaRequest(10L, Condicion.BUENO, "", 1L))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reservaId").value(10));
    }

    @Test
    void entregarReservaYaProcesada() throws Exception {
        when(prestamoService.entregarReserva(any(EntregaRequest.class)))
                .thenThrow(ApiException.conflicto("Esta reserva ya fue procesada"));

        mockMvc.perform(post("/api/v1/prestamos/entrega")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EntregaRequest(10L, Condicion.BUENO, "", 1L))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Esta reserva ya fue procesada"));
    }

    @Test
    void recibirDevolucion() throws Exception {
        prestamo.setDevolucion(2_000L);
        prestamo.setCondicionDevolucion(Condicion.DANADO);
        when(prestamoService.recibirDevolucion(eq(20L), any(DevolucionRequest.class))).thenReturn(prestamo);

        mockMvc.perform(put("/api/v1/prestamos/20/devolucion")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DevolucionRequest(Condicion.DANADO, "Pantalla trizada", 1L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.condicionDevolucion").value("DANADO"));
    }

    @Test
    void recibirDevolucionSinObservaciones() throws Exception {
        when(prestamoService.recibirDevolucion(eq(20L), any(DevolucionRequest.class)))
                .thenThrow(ApiException.solicitudInvalida("Describe el estado del equipo en las observaciones"));

        mockMvc.perform(put("/api/v1/prestamos/20/devolucion")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DevolucionRequest(Condicion.DANADO, "", 1L))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Describe el estado del equipo en las observaciones"));
    }

    @Test
    void subirFotoDevolucion() throws Exception {
        prestamo.setFotoDevolucion("abc.jpg");
        when(prestamoService.guardarFotoDevolucion(eq(20L), any(MultipartFile.class))).thenReturn(prestamo);

        mockMvc.perform(multipart("/api/v1/prestamos/20/foto")
                .file(new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", new byte[] { 1, 2, 3 })))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoDevolucion").value("abc.jpg"));
    }

    @Test
    void subirFotoAntesDeLaDevolucion() throws Exception {
        when(prestamoService.guardarFotoDevolucion(eq(20L), any(MultipartFile.class)))
                .thenThrow(ApiException.conflicto("Registra primero la devolución del equipo"));

        mockMvc.perform(multipart("/api/v1/prestamos/20/foto")
                .file(new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", new byte[] { 1 })))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Registra primero la devolución del equipo"));
    }

    @Test
    void subirSinFoto() throws Exception {
        mockMvc.perform(multipart("/api/v1/prestamos/20/foto"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Adjunta la foto del equipo"));
    }

    @Test
    void obtenerFotoDevolucion() throws Exception {
        when(prestamoService.cargarFotoDevolucion(20L)).thenReturn(new ByteArrayResource(new byte[] { 7, 8, 9 }));
        when(prestamoService.tipoFotoDevolucion(20L)).thenReturn("image/jpeg");

        mockMvc.perform(get("/api/v1/prestamos/20/foto"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(new byte[] { 7, 8, 9 }));
    }

    @Test
    void obtenerFotoDePrestamoSinFoto() throws Exception {
        when(prestamoService.cargarFotoDevolucion(20L)).thenThrow(ApiException.noEncontrado("Este préstamo no tiene foto"));

        mockMvc.perform(get("/api/v1/prestamos/20/foto"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Este préstamo no tiene foto"));
    }

    @Test
    void confirmarRetiro() throws Exception {
        prestamo.setRetiroConfirmado(true);
        when(prestamoService.confirmarRetiro(20L, 2L)).thenReturn(prestamo);

        mockMvc.perform(put("/api/v1/prestamos/20/confirmar").param("docenteId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retiroConfirmado").value(true));
    }

    @Test
    void avisarDevolucion() throws Exception {
        prestamo.setDevolucionAvisada(3_000L);
        when(prestamoService.avisarDevolucion(20L, 2L)).thenReturn(prestamo);

        mockMvc.perform(put("/api/v1/prestamos/20/aviso").param("docenteId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.devolucionAvisada").value(3000));
    }
}
