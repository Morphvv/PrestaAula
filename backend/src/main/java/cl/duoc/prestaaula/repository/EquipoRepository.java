package cl.duoc.prestaaula.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    List<Equipo> findAllByOrderByTipoAscCodigoInternoAsc();

    boolean existsByCodigoInternoIgnoreCase(String codigoInterno);

    boolean existsByCodigoInternoIgnoreCaseAndIdNot(String codigoInterno, Long id);

    boolean existsByTipoIgnoreCase(String tipo);

    List<Equipo> findByTipoIgnoreCase(String tipo);

    List<Equipo> findByCodigoInternoStartingWith(String prefijo);

    List<Equipo> findByTipoIgnoreCaseAndEstadoOrderByCodigoInternoDesc(String tipo, EstadoEquipo estado);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Equipo e SET e.tipo = :nuevo WHERE lower(e.tipo) = lower(:anterior)")
    int renombrarTipo(@Param("anterior") String anterior, @Param("nuevo") String nuevo);

    @Query(value = "SELECT * FROM equipos WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Equipo> buscarParaActualizar(@Param("id") Long id);
}
