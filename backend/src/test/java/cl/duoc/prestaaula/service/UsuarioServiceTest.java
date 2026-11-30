package cl.duoc.prestaaula.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
import cl.duoc.prestaaula.repository.HorarioDocenteRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private HorarioDocenteRepository horarioRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private PrestamoRepository prestamoRepository;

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
        when(usuarioRepository.findByCorreoIgnoreCaseAndPinAndActivoTrue("cra@marcelapaz.cl", "1234")).thenReturn(Optional.of(usuario));

        Usuario resultado = usuarioService.login(new LoginRequest("  cra@marcelapaz.cl ", " 1234 "));

        assertEquals(1L, resultado.getId());
        assertEquals(Rol.ENCARGADO_CRA, resultado.getRol());
    }

    @Test
    void loginIncorrecto() {
        when(usuarioRepository.findByCorreoIgnoreCaseAndPinAndActivoTrue("cra@marcelapaz.cl", "9999")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> usuarioService.login(new LoginRequest("cra@marcelapaz.cl", "9999")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertEquals("Correo o PIN incorrectos", ex.getMessage());
    }

    @Test
    void loginSinDatos() {
        when(usuarioRepository.findByCorreoIgnoreCaseAndPinAndActivoTrue("", "")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> usuarioService.login(new LoginRequest(null, null)));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void crearUsuarioNormalizaYRespetaRol() {
        when(usuarioRepository.existsByCorreoIgnoreCase("nuevo@marcelapaz.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = usuarioService.crearDocente(
                new Usuario(null, " Ana Pérez ", " Nuevo@MarcelaPaz.cl ", " 4321 ", Rol.ENCARGADO_CRA));

        assertEquals("Ana Pérez", resultado.getNombre());
        assertEquals("nuevo@marcelapaz.cl", resultado.getCorreo());
        assertEquals(Rol.ENCARGADO_CRA, resultado.getRol());
    }

    @Test
    void crearUsuarioSinRolQuedaComoDocente() {
        when(usuarioRepository.existsByCorreoIgnoreCase("ana@marcelapaz.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = usuarioService.crearDocente(new Usuario(null, "Ana", "ana@marcelapaz.cl", "4321", null));

        assertEquals(Rol.DOCENTE, resultado.getRol());
    }

    @Test
    void crearDocenteConCorreoRepetido() {
        when(usuarioRepository.existsByCorreoIgnoreCase("mfuentes@marcelapaz.cl")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> usuarioService.crearDocente(
                new Usuario(null, "María", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void crearDocenteConPinInvalido() {
        ApiException ex = assertThrows(ApiException.class, () -> usuarioService.crearDocente(
                new Usuario(null, "Ana", "ana@marcelapaz.cl", "12", Rol.DOCENTE)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void eliminarDocenteSinHistorialLoBorra() {
        Usuario docente = new Usuario(2L, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(docente));

        usuarioService.eliminarDocente(2L);

        verify(horarioRepository, times(1)).deleteByDocenteId(2L);
        verify(usuarioRepository, times(1)).delete(docente);
    }

    @Test
    void eliminarDocenteConHistorialLoDesactiva() {
        Usuario docente = new Usuario(2L, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(docente));
        when(reservaRepository.existsByDocenteId(2L)).thenReturn(true);

        usuarioService.eliminarDocente(2L);

        assertFalse(docente.isActivo());
        verify(reservaRepository, times(1)).cancelarPendientesDeDocente(2L);
        verify(usuarioRepository, never()).delete(any(Usuario.class));
    }

    @Test
    void eliminarDocenteConPrestamoActivo() {
        Usuario docente = new Usuario(2L, "María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(docente));
        when(prestamoRepository.existsByDocenteIdAndDevolucionIsNull(2L)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> usuarioService.eliminarDocente(2L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void eliminarUsuarioQueNoEsDocenteLoDesactiva() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        usuarioService.eliminarDocente(1L);

        assertFalse(usuario.isActivo());
        verify(usuarioRepository, times(1)).save(usuario);
        verify(usuarioRepository, never()).delete(any(Usuario.class));
    }
}
