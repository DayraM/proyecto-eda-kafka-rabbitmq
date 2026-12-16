package ec.espe.textiles.cobranza.mensajeria;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

// Cobranza con Kafka (broker=kafka)
@Component
@ConditionalOnProperty(name = "broker", havingValue = "kafka")
public class KafkaCobranza {

    private final KafkaTemplate<String, String> kafka;
    private final AtencionOrdenes atencion;

    public KafkaCobranza(KafkaTemplate<String, String> kafka, AtencionOrdenes atencion) {
        this.kafka = kafka;
        this.atencion = atencion;
    }

    @KafkaListener(topics = Destinos.COBRANZA_COBRAR, concurrency = "${mensajeria.consumidores:3}")
    void alCobrar(String texto, @Header(KafkaHeaders.RECEIVED_KEY) String clave) {
        kafka.send(Destinos.COBRANZA_RESPUESTA, clave, atencion.cobrar(texto));
    }
}
