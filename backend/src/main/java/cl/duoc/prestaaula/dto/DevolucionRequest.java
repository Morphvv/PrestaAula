package cl.duoc.prestaaula.dto;

import cl.duoc.prestaaula.model.Condicion;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DevolucionRequest {

    private Condicion condicion;

    private String observaciones;

    private Long encargadoId;
}
