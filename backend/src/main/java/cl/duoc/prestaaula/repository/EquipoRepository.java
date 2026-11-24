package cl.duoc.prestaaula.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import cl.duoc.prestaaula.model.Equipo;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    List<Equipo> findAllByOrderByTipoAscCodigoInternoAsc();

    boolean existsByCodigoInternoIgnoreCase(String codigoInterno);

    boolean existsByCodigoInternoIgnoreCaseAndIdNot(String codigoInterno, Long id);

    // Bloquea la fila del equipo hasta terminar la transaccion,
    // asi dos reservas al mismo tiempo no pasan juntas la validacion de choque.
    // Va en SQL nativo porque FOR UPDATE se escribe igual en MySQL, MariaDB (XAMPP) y H2
    @Query(value = "SELECT * FROM equipos WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Equipo> buscarParaActualizar(@Param("id") Long id);
}
