package cl.duoc.prestaaula.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "horarios_docente")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HorarioDocente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long docenteId;

    // 1 es lunes y 5 es viernes
    @Column(nullable = false)
    private Integer diaSemana;

    @Column(nullable = false)
    private Integer bloque;

    @Column(nullable = false, length = 50)
    private String curso;

    @Column(nullable = false, length = 50)
    private String asignatura;
}
