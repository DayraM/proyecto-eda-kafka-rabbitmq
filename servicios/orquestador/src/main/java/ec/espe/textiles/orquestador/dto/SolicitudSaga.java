package ec.espe.textiles.orquestador.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

// Lo que Pedidos envía para iniciar la Saga de una compra
public record SolicitudSaga(
        @NotNull UUID transactionId,
        @NotNull UUID pedidoId,
        @NotBlank String productoId,
        @NotNull Integer cantidad,
        @NotNull BigDecimal monto,
        @NotBlank String modalidad,
        @NotNull Integer numCuotas,
        @NotNull Long inicioMs) {
}
