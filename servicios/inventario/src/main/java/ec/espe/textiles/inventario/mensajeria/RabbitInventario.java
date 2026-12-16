package ec.espe.textiles.inventario.mensajeria;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// Inventario con RabbitMQ (broker=rabbitmq): lee las órdenes de sus colas
// y publica la respuesta en la cola del orquestador.
@Component
@ConditionalOnProperty(name = "broker", havingValue = "rabbitmq")
public class RabbitInventario {

    private final RabbitTemplate rabbit;
    private final AtencionOrdenes atencion;

    public RabbitInventario(RabbitTemplate rabbit, AtencionOrdenes atencion) {
        this.rabbit = rabbit;
        this.atencion = atencion;
    }

    @RabbitListener(queues = Destinos.INVENTARIO_RESERVAR, concurrency = "${mensajeria.consumidores:3}")
    void alReservar(String texto) {
        rabbit.convertAndSend(Destinos.INVENTARIO_RESPUESTA, atencion.reservar(texto));
    }

    @RabbitListener(queues = Destinos.INVENTARIO_LIBERAR, concurrency = "${mensajeria.consumidores:3}")
    void alLiberar(String texto) {
        rabbit.convertAndSend(Destinos.INVENTARIO_RESPUESTA, atencion.liberar(texto));
    }
}
