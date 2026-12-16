package ec.espe.textiles.orquestador.mensajeria;

import java.math.BigDecimal;
import java.util.UUID;

// Contenido de cada mensaje (contrato de eventos, docs/02-prototipo/arquitectura.md)
public final class Mensajes {
    public record OrdenReserva(UUID transactionId, String productoId, int cantidad) { }
    public record OrdenLiberar(UUID transactionId) { }
    public record OrdenCobro(UUID transactionId, BigDecimal monto, String modalidad, int numCuotas) { }
    public record EstadoPedido(UUID transactionId, String estado) { }
    // resultado: RESERVADO, RECHAZADO o LIBERADO
    public record RespuestaInventario(UUID transactionId, String resultado) { }
    // estado: APROBADO o RECHAZADO
    public record RespuestaCobranza(UUID transactionId, String estado) { }

    private Mensajes() { }
}
