package ec.espe.textiles.cobranza.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

// Respuesta de Cobranza. estado: APROBADO o RECHAZADO
public record ResultadoPago(UUID transactionId, String estado, String modalidad, BigDecimal monto,
                            List<CuotaResumen> cuotas, String motivo) {

    public record CuotaResumen(int numero, BigDecimal monto, BigDecimal saldoPendiente, String estado) { }
}
