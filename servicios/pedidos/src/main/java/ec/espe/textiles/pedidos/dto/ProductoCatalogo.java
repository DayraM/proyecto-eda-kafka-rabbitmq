package ec.espe.textiles.pedidos.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

// Lo que Pedidos necesita saber de cada producto: sus precios y su número de cuotas.
// Llega desde Inventario (GET /productos); los demás campos, como el stock, se ignoran.
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductoCatalogo(String productoId, String nombre, String medida,
                               BigDecimal precioContado, BigDecimal precioCuotas, Integer numCuotas) {
}
