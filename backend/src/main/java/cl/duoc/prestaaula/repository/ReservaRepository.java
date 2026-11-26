package cl.duoc.prestaaula.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import cl.duoc.prestaaula.model.Reserva;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Query("""
            SELECT COUNT(r) FROM Reserva r
            WHERE r.equipoId = :equipoId AND r.fecha = :fecha
              AND r.estado IN (cl.duoc.prestaaula.model.EstadoReserva.PENDIENTE, cl.duoc.prestaaula.model.EstadoReserva.RETIRADA)
              AND r.bloqueInicio <= :fin AND r.bloqueFin >= :inicio
            """)
    long contarChoques(@Param("equipoId") Long equipoId, @Param("fecha") String fecha,
            @Param("inicio") Integer inicio, @Param("fin") Integer fin);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reserva r SET r.estado = cl.duoc.prestaaula.model.EstadoReserva.NO_RETIRADA
            WHERE r.estado = cl.duoc.prestaaula.model.EstadoReserva.PENDIENTE AND r.fecha < :hoy
            """)
    int marcarNoRetiradas(@Param("hoy") String hoy);

    boolean existsByEquipoId(Long equipoId);

    boolean existsByDocenteId(Long docenteId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reserva r SET r.estado = cl.duoc.prestaaula.model.EstadoReserva.CANCELADA
            WHERE r.docenteId = :docenteId AND r.estado = cl.duoc.prestaaula.model.EstadoReserva.PENDIENTE
            """)
    int cancelarPendientesDeDocente(@Param("docenteId") Long docenteId);
}
