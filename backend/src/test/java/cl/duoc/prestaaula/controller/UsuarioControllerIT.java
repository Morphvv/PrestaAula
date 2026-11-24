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
import cl.duoc.prestaaula.dto.LoginRequest;
import cl.duoc.prestaaula.model.Rol;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.UsuarioRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(RelojFijo.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UsuarioControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @BeforeEach
    void prepararBase() {
        usuarioRepository.save(new Usuario(null, "Patricia Rojas", "cra@marcelapaz.cl", "1234", Rol.ENCARGADO_CRA));
        usuarioRepository.save(new Usuario(null, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE));
    }

    @Test
    void listarUsuariosOrdenadosSinPin() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nombre").value("María Fuentes"))
                .andExpect(jsonPath("$[0].pin").doesNotExist());
    }

    @Test
    void loginSinImportarMayusculas() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("CRA@marcelapaz.cl", "1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ENCARGADO_CRA"))
                .andExpect(jsonPath("$.pin").doesNotExist());
    }

    @Test
    void loginConPinIncorrecto() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("cra@marcelapaz.cl", "0000"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o PIN incorrectos"));
    }
}
