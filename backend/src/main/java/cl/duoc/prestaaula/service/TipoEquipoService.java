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
        if (nombre.isEmpty()) throw ApiException.solicitudInvalida("Indica el nombre del producto");
        if (!prefijo.matches("[A-Z]{2,4}")) throw ApiException.solicitudInvalida("El prefijo debe tener de 2 a 4 letras");
        if (tipoEquipoRepository.existsByNombreIgnoreCase(nombre))
            throw ApiException.conflicto("Ya existe el producto " + nombre);
        if (tipoEquipoRepository.existsByPrefijoIgnoreCase(prefijo))
            throw ApiException.conflicto("El prefijo " + prefijo + " ya está en uso");
        return tipoEquipoRepository.save(new TipoEquipo(null, nombre, prefijo));
    }

    @Transactional
    public void eliminarTipo(Long id) {
        TipoEquipo tipo = tipoEquipoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado"));
        if (equipoRepository.existsByTipoIgnoreCase(tipo.getNombre()))
            throw ApiException.conflicto("Aún hay equipos de " + tipo.getNombre() + ". Quita su stock primero.");
        tipoEquipoRepository.deleteById(id);
    }
}
