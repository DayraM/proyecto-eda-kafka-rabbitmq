package ec.espe.textiles.cobranza.mensajeria;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// Cobranza con RabbitMQ (broker=rabbitmq)
@Component
@ConditionalOnProperty(name = "broker", havingValue = "rabbitmq")
public class RabbitCobranza {

    private final RabbitTemplate rabbit;
    private final AtencionOrdenes atencion;

    public RabbitCobranza(RabbitTemplate rabbit, AtencionOrdenes atencion) {
        this.rabbit = rabbit;
        this.atencion = atencion;
    }

    @RabbitListener(queues = Destinos.COBRANZA_COBRAR, concurrency = "${mensajeria.consumidores:3}")
    void alCobrar(String texto) {
        rabbit.convertAndSend(Destinos.COBRANZA_RESPUESTA, atencion.cobrar(texto));
    }
}
