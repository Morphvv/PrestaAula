package cl.duoc.prestaaula.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import cl.duoc.prestaaula.dto.LoginRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAllByOrderByNombreAsc();
    }

    public Usuario login(LoginRequest datos) {
        String correo = datos.getCorreo() == null ? "" : datos.getCorreo().trim();
        String pin = datos.getPin() == null ? "" : datos.getPin().trim();
        return usuarioRepository.findByCorreoIgnoreCaseAndPin(correo, pin)
                .orElseThrow(() -> ApiException.noAutorizado("Correo o PIN incorrectos"));
    }
}
