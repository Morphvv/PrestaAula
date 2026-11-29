package cl.duoc.prestaaula.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.dto.StockRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.TipoEquipo;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.TipoEquipoRepository;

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

    @Autowired
    private TipoEquipoRepository tipoEquipoRepository;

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

    @Transactional
    public void eliminarEquipo(Long id) {
        obtenerPorId(id);
        if (reservaRepository.existsByEquipoId(id) || prestamoRepository.existsByEquipoId(id))
            throw ApiException.conflicto("El equipo tiene reservas o préstamos registrados. Dalo de baja en vez de eliminarlo.");
        equipoRepository.deleteById(id);
    }

    @Transactional
    public List<Equipo> agregarStock(StockRequest datos) {
        TipoEquipo tipo = tipoDe(datos.getTipo());
        int cantidad = cantidadValida(datos.getCantidad());
        String marca = texto(datos.getMarca());
        if (marca.isEmpty()) throw ApiException.solicitudInvalida("Indica la marca");
        String prefijo = tipo.getPrefijo() + "-";
        int ultimo = 0;
        for (Equipo e : equipoRepository.findByCodigoInternoStartingWith(prefijo)) {
            String resto = e.getCodigoInterno().substring(prefijo.length());
            if (resto.matches("\\d+")) ultimo = Math.max(ultimo, Integer.parseInt(resto));
        }
        List<Equipo> nuevos = new ArrayList<>();
        for (int n = 1; n <= cantidad; n++) {
            String codigo = String.format("%s%02d", prefijo, ultimo + n);
            nuevos.add(new Equipo(null, codigo, tipo.getNombre(), marca, texto(datos.getModelo()), EstadoEquipo.DISPONIBLE, ""));
        }
        return equipoRepository.saveAll(nuevos);
    }

    @Transactional
    public void quitarStock(String nombreTipo, Integer cantidad) {
        TipoEquipo tipo = tipoDe(nombreTipo);
        int n = cantidadValida(cantidad);
        List<Equipo> disponibles = equipoRepository
                .findByTipoIgnoreCaseAndEstadoOrderByCodigoInternoDesc(tipo.getNombre(), EstadoEquipo.DISPONIBLE);
        if (disponibles.size() < n)
            throw ApiException.conflicto("Solo hay " + disponibles.size() + " unidades disponibles de " + tipo.getNombre());
        for (Equipo e : disponibles.subList(0, n)) {
            if (reservaRepository.existsByEquipoId(e.getId()) || prestamoRepository.existsByEquipoId(e.getId())) {
                e.setEstado(EstadoEquipo.DE_BAJA);
                equipoRepository.save(e);
            } else {
                equipoRepository.delete(e);
            }
        }
    }

    private TipoEquipo tipoDe(String nombre) {
        return tipoEquipoRepository.findByNombreIgnoreCase(texto(nombre))
                .orElseThrow(() -> ApiException.noEncontrado("Tipo de equipo no encontrado"));
    }

    private int cantidadValida(Integer cantidad) {
        if (cantidad == null || cantidad < 1 || cantidad > 50)
            throw ApiException.solicitudInvalida("La cantidad debe estar entre 1 y 50");
        return cantidad;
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
