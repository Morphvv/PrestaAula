package cl.duoc.prestaaula.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Las fechas van en milisegundos, igual que en la app
@Entity
@Table(name = "prestamos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Prestamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long equipoId;

    @Column(nullable = false)
    private Long docenteId;

    private Long reservaId;

    @Column(nullable = false, length = 50)
    private String curso;

    @Column(nullable = false)
    private Long retiro;

    private Long devolucion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Condicion condicionEntrega = Condicion.BUENO;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Condicion condicionDevolucion;

    @Column(nullable = false, length = 255)
    private String observacionesEntrega = "";

    @Column(nullable = false, length = 255)
    private String observacionesDevolucion = "";

    @Column(nullable = false)
    private Long entregadoPorId;

    private Long recibidoPorId;

    @Column(nullable = false)
    private Boolean retiroConfirmado = false;

    private Long devolucionAvisada;

    // Nombre del archivo de la foto tomada al recibir el equipo
    @Column(length = 100)
    private String fotoDevolucion;
}
