package cl.duoc.prestaaula.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import cl.duoc.prestaaula.model.TipoEquipo;

@Repository
public interface TipoEquipoRepository extends JpaRepository<TipoEquipo, Long> {

    List<TipoEquipo> findAllByOrderByNombreAsc();

    Optional<TipoEquipo> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByPrefijoIgnoreCase(String prefijo);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByPrefijoIgnoreCaseAndIdNot(String prefijo, Long id);
}
