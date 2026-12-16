package ec.espe.textiles.inventario.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

// Datos que llegan para reservar: qué compra, qué producto y cuántas unidades (1 a 5)
public record SolicitudReserva(
        @NotNull UUID transactionId,
        @NotBlank String productoId,
        @NotNull @Min(1) @Max(5) Integer cantidad) {
}
