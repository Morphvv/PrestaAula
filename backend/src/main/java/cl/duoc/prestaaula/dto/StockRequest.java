package cl.duoc.prestaaula.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockRequest {

    private String tipo;

    private Integer cantidad;

    private String marca;

    private String modelo;
}
