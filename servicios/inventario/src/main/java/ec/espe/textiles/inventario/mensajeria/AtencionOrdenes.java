package ec.espe.textiles.inventario.mensajeria;

import ec.espe.textiles.inventario.servicio.ReservaService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import java.util.UUID;

// Lo que hace Inventario con cada orden que recibe por el broker (Kafka o RabbitMQ).
// Llama a las mismas reglas que ya se probaron (ReservaService) y arma la respuesta.
@Component
public class AtencionOrdenes {

    public record OrdenReserva(UUID transactionId, String productoId, int cantidad) { }
    public record OrdenLiberar(UUID transactionId) { }
    // resultado: RESERVADO, RECHAZADO o LIBERADO
    public record RespuestaInventario(UUID transactionId, String resultado) { }

    private final ReservaService reservas;

    public AtencionOrdenes(ReservaService reservas) {
        this.reservas = reservas;
    }

    // Devuelve el texto de la respuesta que se envía al orquestador
    public String reservar(String texto) {
        OrdenReserva o = Json.leer(texto, OrdenReserva.class);
        String resultado;
        try {
            resultado = reservas.reservar(o.transactionId(), o.productoId(), o.cantidad()).estado();
        } catch (DataIntegrityViolationException e) {
            resultado = "RESERVADO";   // la misma compra llegó dos veces a la vez: la otra ya reservó
        }
        return Json.escribir(new RespuestaInventario(o.transactionId(), resultado));
    }

    public String liberar(String texto) {
        OrdenLiberar o = Json.leer(texto, OrdenLiberar.class);
        reservas.liberar(o.transactionId());
        return Json.escribir(new RespuestaInventario(o.transactionId(), "LIBERADO"));
    }
}
