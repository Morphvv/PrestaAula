package cl.duoc.prestaaula.service;

import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.TipoEquipo;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.TipoEquipoRepository;

@Service
public class TipoEquipoService {

    @Autowired
    private TipoEquipoRepository tipoEquipoRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    public List<TipoEquipo> listarTipos() {
        return tipoEquipoRepository.findAllByOrderByNombreAsc();
    }

    @Transactional
    public TipoEquipo crearTipo(TipoEquipo datos) {
        String nombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        String prefijo = datos.getPrefijo() == null ? "" : datos.getPrefijo().trim().toUpperCase(Locale.ROOT);
        if (nombre.isEmpty()) throw ApiException.solicitudInvalida("Indica el nombre del tipo de equipo");
        if (!prefijo.matches("[A-Z]{2,4}")) throw ApiException.solicitudInvalida("El prefijo debe tener de 2 a 4 letras");
        if (tipoEquipoRepository.existsByNombreIgnoreCase(nombre))
            throw ApiException.conflicto("Ya existe el tipo de equipo " + nombre);
        if (tipoEquipoRepository.existsByPrefijoIgnoreCase(prefijo))
            throw ApiException.conflicto("El prefijo " + prefijo + " ya está en uso");
        return tipoEquipoRepository.save(new TipoEquipo(null, nombre, prefijo));
    }

    @Transactional
    public TipoEquipo actualizarTipo(Long id, TipoEquipo datos) {
        TipoEquipo tipo = tipoEquipoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Tipo de equipo no encontrado"));
        String nombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        String prefijo = datos.getPrefijo() == null ? "" : datos.getPrefijo().trim().toUpperCase(Locale.ROOT);
        if (nombre.isEmpty()) throw ApiException.solicitudInvalida("Indica el nombre del tipo de equipo");
        if (!prefijo.matches("[A-Z]{2,4}")) throw ApiException.solicitudInvalida("El prefijo debe tener de 2 a 4 letras");
        if (tipoEquipoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id))
            throw ApiException.conflicto("Ya existe el tipo de equipo " + nombre);
        if (tipoEquipoRepository.existsByPrefijoIgnoreCaseAndIdNot(prefijo, id))
            throw ApiException.conflicto("El prefijo " + prefijo + " ya está en uso");
        String anterior = tipo.getNombre();
        tipo.setNombre(nombre);
        tipo.setPrefijo(prefijo);
        TipoEquipo guardado = tipoEquipoRepository.save(tipo);
        if (!anterior.equals(nombre)) equipoRepository.renombrarTipo(anterior, nombre);
        return guardado;
    }

    @Transactional
    public void eliminarTipo(Long id) {
        TipoEquipo tipo = tipoEquipoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Tipo de equipo no encontrado"));
        if (equipoRepository.existsByTipoIgnoreCase(tipo.getNombre()))
            throw ApiException.conflicto("Aún hay equipos de " + tipo.getNombre() + ". Quita su stock primero.");
        tipoEquipoRepository.deleteById(id);
    }
}
