package ec.espe.textiles.cobranza.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.UUID;

// Datos que llegan para cobrar: qué compra, cuánto, al contado o a cuotas, y en cuántas cuotas
public record SolicitudPago(
        @NotNull UUID transactionId,
        @NotNull @DecimalMin("0.01") BigDecimal monto,
        @NotNull @Pattern(regexp = "CONTADO|CUOTAS") String modalidad,
        @NotNull @Min(1) @Max(3) Integer numCuotas) {
}
