package cl.duoc.prestaaula.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import cl.duoc.prestaaula.model.HorarioDocente;

@Repository
public interface HorarioDocenteRepository extends JpaRepository<HorarioDocente, Long> {
}
