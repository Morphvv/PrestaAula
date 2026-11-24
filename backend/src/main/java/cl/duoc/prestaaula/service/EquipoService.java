package cl.duoc.prestaaula.service;

import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;

@Service
public class EquipoService {

    private static final String SOLO_SISTEMA = "El estado «Prestado» se asigna automáticamente al registrar un préstamo.";
    private static final String CON_PRESTAMO = "El equipo tiene un préstamo activo. Registra primero la devolución.";

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private PrestamoRepository prestamoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    public List<Equipo> listarEquipos() {
        return equipoRepository.findAllByOrderByTipoAscCodigoInternoAsc();
    }

    public Equipo obtenerPorId(Long id) {
        return equipoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Equipo no encontrado"));
    }

    @Transactional
    public Equipo crearEquipo(Equipo datos) {
        Equipo equipo = normalizar(datos);
        equipo.setId(null);
        if (equipo.getEstado() == EstadoEquipo.PRESTADO) throw ApiException.solicitudInvalida(SOLO_SISTEMA);
        if (equipoRepository.existsByCodigoInternoIgnoreCase(equipo.getCodigoInterno()))
            throw ApiException.conflicto("Ya existe un equipo con el código " + equipo.getCodigoInterno());
        return equipoRepository.save(equipo);
    }

    @Transactional
    public Equipo actualizarEquipo(Long id, Equipo datos) {
        obtenerPorId(id);
        Equipo equipo = normalizar(datos);
        equipo.setId(id);
        if (equipoRepository.existsByCodigoInternoIgnoreCaseAndIdNot(equipo.getCodigoInterno(), id))
            throw ApiException.conflicto("Ya existe un equipo con el código " + equipo.getCodigoInterno());
        // El estado Prestado solo lo pone el sistema al registrar un prestamo
        boolean conPrestamo = prestamoRepository.findFirstByEquipoIdAndDevolucionIsNull(id).isPresent();
        if (conPrestamo && equipo.getEstado() != EstadoEquipo.PRESTADO) throw ApiException.conflicto(CON_PRESTAMO);
        if (!conPrestamo && equipo.getEstado() == EstadoEquipo.PRESTADO) throw ApiException.solicitudInvalida(SOLO_SISTEMA);
        return equipoRepository.save(equipo);
    }

    @Transactional
    public Equipo cambiarEstado(Long id, EstadoEquipo estado) {
        if (estado == null) throw ApiException.solicitudInvalida("Indica el nuevo estado");
        if (estado == EstadoEquipo.PRESTADO) throw ApiException.solicitudInvalida(SOLO_SISTEMA);
        Equipo equipo = obtenerPorId(id);
        if (prestamoRepository.findFirstByEquipoIdAndDevolucionIsNull(id).isPresent()) throw ApiException.conflicto(CON_PRESTAMO);
        equipo.setEstado(estado);
        return equipoRepository.save(equipo);
    }

    // Solo se elimina un equipo sin historial, si ya se presto hay que darlo de baja
    @Transactional
    public void eliminarEquipo(Long id) {
        obtenerPorId(id);
        if (reservaRepository.existsByEquipoId(id) || prestamoRepository.existsByEquipoId(id))
            throw ApiException.conflicto("El equipo tiene reservas o préstamos registrados. Dalo de baja en vez de eliminarlo.");
        equipoRepository.deleteById(id);
    }

    private Equipo normalizar(Equipo datos) {
        Equipo e = new Equipo(
                datos.getId(),
                texto(datos.getCodigoInterno()).toUpperCase(Locale.ROOT),
                texto(datos.getTipo()),
                texto(datos.getMarca()),
                texto(datos.getModelo()),
                datos.getEstado() == null ? EstadoEquipo.DISPONIBLE : datos.getEstado(),
                texto(datos.getNotas()));
        if (e.getCodigoInterno().isEmpty()) throw ApiException.solicitudInvalida("Ingresa el número de identificación interno");
        if (e.getTipo().isEmpty()) throw ApiException.solicitudInvalida("Indica el tipo de equipo");
        if (e.getMarca().isEmpty()) throw ApiException.solicitudInvalida("Indica la marca");
        return e;
    }

    private String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
