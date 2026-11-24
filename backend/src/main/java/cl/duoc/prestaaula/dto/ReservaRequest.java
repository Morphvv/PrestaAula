package cl.duoc.prestaaula.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservaRequest {

    private Long equipoId;

    private Long docenteId;

    private String curso;

    private String fecha;

    private Integer bloqueInicio;

    private Integer bloqueFin;
}
