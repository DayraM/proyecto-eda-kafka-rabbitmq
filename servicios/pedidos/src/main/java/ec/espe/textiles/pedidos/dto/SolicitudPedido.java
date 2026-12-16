package ec.espe.textiles.pedidos.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Lo que el comprador envía: quién, qué producto, cuántas unidades y cómo paga
public record SolicitudPedido(
        @NotBlank @Size(max = 80) String clienteNombre,
        @NotBlank String productoId,
        @NotNull @Min(1) @Max(5) Integer cantidad,
        @NotNull @Pattern(regexp = "CONTADO|CUOTAS") String modalidad) {
}
