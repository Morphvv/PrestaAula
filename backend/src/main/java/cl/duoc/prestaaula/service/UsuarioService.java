package cl.duoc.prestaaula.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.dto.LoginRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Rol;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.HorarioDocenteRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private HorarioDocenteRepository horarioRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private PrestamoRepository prestamoRepository;

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAllByOrderByNombreAsc();
    }

    public Usuario login(LoginRequest datos) {
        String correo = datos.getCorreo() == null ? "" : datos.getCorreo().trim();
        String pin = datos.getPin() == null ? "" : datos.getPin().trim();
        return usuarioRepository.findByCorreoIgnoreCaseAndPinAndActivoTrue(correo, pin)
                .orElseThrow(() -> ApiException.noAutorizado("Correo o PIN incorrectos"));
    }

    @Transactional
    public Usuario crearDocente(Usuario datos) {
        String nombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        String correo = datos.getCorreo() == null ? "" : datos.getCorreo().trim().toLowerCase();
        String pin = datos.getPin() == null ? "" : datos.getPin().trim();
        Rol rol = datos.getRol() == null ? Rol.DOCENTE : datos.getRol();
        if (nombre.isEmpty()) throw ApiException.solicitudInvalida("Indica el nombre de la persona");
        if (!correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw ApiException.solicitudInvalida("Ingresa un correo válido");
        if (!pin.matches("\\d{4,10}")) throw ApiException.solicitudInvalida("El PIN debe tener entre 4 y 10 dígitos");
        if (usuarioRepository.existsByCorreoIgnoreCase(correo))
            throw ApiException.conflicto("Ya existe un usuario con el correo " + correo);
        return usuarioRepository.save(new Usuario(null, nombre, correo, pin, rol, true));
    }

    @Transactional
    public Usuario actualizarDocente(Long id, Usuario datos) {
        Usuario docente = usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Persona no encontrada"));
        String nombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        String correo = datos.getCorreo() == null ? "" : datos.getCorreo().trim().toLowerCase();
        String pin = datos.getPin() == null ? "" : datos.getPin().trim();
        if (nombre.isEmpty()) throw ApiException.solicitudInvalida("Indica el nombre de la persona");
        if (!correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw ApiException.solicitudInvalida("Ingresa un correo válido");
        if (!pin.isEmpty() && !pin.matches("\\d{4,10}")) throw ApiException.solicitudInvalida("El PIN debe tener entre 4 y 10 dígitos");
        if (usuarioRepository.existsByCorreoIgnoreCaseAndIdNot(correo, id))
            throw ApiException.conflicto("Ya existe un usuario con el correo " + correo);
        docente.setNombre(nombre);
        docente.setCorreo(correo);
        if (datos.getRol() != null) docente.setRol(datos.getRol());
        if (!pin.isEmpty()) docente.setPin(pin);
        return usuarioRepository.save(docente);
    }

    @Transactional
    public void eliminarDocente(Long id) {
        Usuario docente = usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Persona no encontrada"));
        if (docente.getRol() != Rol.DOCENTE) {
            docente.setActivo(false);
            usuarioRepository.save(docente);
            return;
        }
        if (prestamoRepository.existsByDocenteIdAndDevolucionIsNull(id))
            throw ApiException.conflicto("El docente tiene un préstamo sin devolver");
        horarioRepository.deleteByDocenteId(id);
        if (reservaRepository.existsByDocenteId(id) || prestamoRepository.existsByDocenteId(id)) {
            reservaRepository.cancelarPendientesDeDocente(id);
            docente.setActivo(false);
            usuarioRepository.save(docente);
        } else {
            usuarioRepository.delete(docente);
        }
    }
}
