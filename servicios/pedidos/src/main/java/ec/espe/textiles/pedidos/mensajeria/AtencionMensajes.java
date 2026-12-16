package ec.espe.textiles.pedidos.mensajeria;

import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.servicio.PedidoService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.UUID;

// Mensajes de Pedidos, iguales en Kafka y en RabbitMQ
@Component
public class AtencionMensajes {

    // Lo que Pedidos envía para iniciar la Saga (mismos campos que SolicitudSaga del orquestador)
    public record PedidoCreado(UUID transactionId, UUID pedidoId, String productoId, int cantidad,
                        BigDecimal monto, String modalidad, int numCuotas, long inicioMs) { }
    // Estado final que informa el orquestador
    public record EstadoPedido(UUID transactionId, String estado) { }

    private final PedidoService pedidos;

    public AtencionMensajes(@Lazy PedidoService pedidos) {
        this.pedidos = pedidos;
    }

    public static String pedidoCreado(Pedido p, long inicioMs) {
        return Json.escribir(new PedidoCreado(p.getTransactionId(), p.getPedidoId(), p.getProductoId(),
                p.getCantidad(), p.getMontoTotal(), p.getModalidad(), p.getNumCuotas(), inicioMs));
    }

    public void estadoPedido(String texto) {
        EstadoPedido e = Json.leer(texto, EstadoPedido.class);
        pedidos.cerrar(e.transactionId(), e.estado());
    }
}
