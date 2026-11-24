package cl.duoc.prestaaula.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.duoc.prestaaula.dto.LoginRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Rol;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioService usuarioService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario(1L, "Patricia Rojas", "cra@marcelapaz.cl", "1234", Rol.ENCARGADO_CRA);
    }

    @Test
    void listarUsuarios() {
        Usuario otro = new Usuario(2L, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE);
        when(usuarioRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(otro, usuario));

        List<Usuario> resultado = usuarioService.listarUsuarios();

        assertEquals(2, resultado.size());
        verify(usuarioRepository, times(1)).findAllByOrderByNombreAsc();
    }

    @Test
    void loginCorrectoQuitaEspacios() {
        when(usuarioRepository.findByCorreoIgnoreCaseAndPin("cra@marcelapaz.cl", "1234")).thenReturn(Optional.of(usuario));

        Usuario resultado = usuarioService.login(new LoginRequest("  cra@marcelapaz.cl ", " 1234 "));

        assertEquals(1L, resultado.getId());
        assertEquals(Rol.ENCARGADO_CRA, resultado.getRol());
    }

    @Test
    void loginIncorrecto() {
        when(usuarioRepository.findByCorreoIgnoreCaseAndPin("cra@marcelapaz.cl", "9999")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> usuarioService.login(new LoginRequest("cra@marcelapaz.cl", "9999")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertEquals("Correo o PIN incorrectos", ex.getMessage());
    }

    @Test
    void loginSinDatos() {
        when(usuarioRepository.findByCorreoIgnoreCaseAndPin("", "")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> usuarioService.login(new LoginRequest(null, null)));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }
}
