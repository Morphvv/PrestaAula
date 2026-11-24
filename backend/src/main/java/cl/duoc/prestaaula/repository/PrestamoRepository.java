package cl.duoc.prestaaula.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import cl.duoc.prestaaula.model.Prestamo;

@Repository
public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {

    // Un prestamo sin fecha de devolucion significa que el equipo sigue afuera
    Optional<Prestamo> findFirstByEquipoIdAndDevolucionIsNull(Long equipoId);

    boolean existsByEquipoId(Long equipoId);
}
