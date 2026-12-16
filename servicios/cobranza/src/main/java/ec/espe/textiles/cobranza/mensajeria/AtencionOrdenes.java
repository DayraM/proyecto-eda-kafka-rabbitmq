package ec.espe.textiles.cobranza.mensajeria;

import ec.espe.textiles.cobranza.servicio.PagoService;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.UUID;

// Lo que hace Cobranza con cada orden de cobro que recibe por el broker (Kafka o RabbitMQ).
// Llama a las mismas reglas que ya se probaron (PagoService) y arma la respuesta.
@Component
public class AtencionOrdenes {

    public record OrdenCobro(UUID transactionId, BigDecimal monto, String modalidad, int numCuotas) { }
    // estado: APROBADO o RECHAZADO
    public record RespuestaCobranza(UUID transactionId, String estado) { }

    private final PagoService pagos;

    public AtencionOrdenes(PagoService pagos) {
        this.pagos = pagos;
    }

    public String cobrar(String texto) {
        OrdenCobro o = Json.leer(texto, OrdenCobro.class);
        String estado;
        try {
            estado = pagos.procesar(o.transactionId(), o.monto(), o.modalidad(), o.numCuotas()).estado();
        } catch (IllegalArgumentException e) {
            estado = "RECHAZADO";   // datos incoherentes: no se cobra
        }
        return Json.escribir(new RespuestaCobranza(o.transactionId(), estado));
    }
}
