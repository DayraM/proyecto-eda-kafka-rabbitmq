package ec.espe.textiles.pedidos.mensajeria;

import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.repositorio.PedidoRepository;
import ec.espe.textiles.pedidos.servicio.OrquestadorCliente;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// Pedidos con RabbitMQ (broker=rabbitmq): publica cada compra nueva y escucha su estado final
@Component
@ConditionalOnProperty(name = "broker", havingValue = "rabbitmq")
public class RabbitPedidos implements OrquestadorCliente {

    private final RabbitTemplate rabbit;
    private final PedidoRepository repositorio;
    private final AtencionMensajes atencion;

    public RabbitPedidos(RabbitTemplate rabbit, PedidoRepository repositorio, AtencionMensajes atencion) {
        this.rabbit = rabbit;
        this.repositorio = repositorio;
        this.atencion = atencion;
    }

    @Override
    public void iniciarSaga(Pedido p, long inicioMs) {
        try {
            rabbit.convertAndSend(Destinos.PEDIDO_CREADO, AtencionMensajes.pedidoCreado(p, inicioMs));
        } catch (AmqpException e) {
            repositorio.cerrar(p.getTransactionId(), "FALLIDO");
        }
    }

    @RabbitListener(queues = Destinos.PEDIDO_ESTADO, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirEstado(String texto) {
        atencion.estadoPedido(texto);
    }
}
