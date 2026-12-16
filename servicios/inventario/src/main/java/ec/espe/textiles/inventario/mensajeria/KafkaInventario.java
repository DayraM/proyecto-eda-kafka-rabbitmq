package ec.espe.textiles.inventario.mensajeria;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

// Inventario con Kafka (broker=kafka): lee las órdenes y publica la respuesta
// con la misma clave (el identificador de la compra).
@Component
@ConditionalOnProperty(name = "broker", havingValue = "kafka")
public class KafkaInventario {

    private final KafkaTemplate<String, String> kafka;
    private final AtencionOrdenes atencion;

    public KafkaInventario(KafkaTemplate<String, String> kafka, AtencionOrdenes atencion) {
        this.kafka = kafka;
        this.atencion = atencion;
    }

    @KafkaListener(topics = Destinos.INVENTARIO_RESERVAR, concurrency = "${mensajeria.consumidores:3}")
    void alReservar(String texto, @Header(KafkaHeaders.RECEIVED_KEY) String clave) {
        kafka.send(Destinos.INVENTARIO_RESPUESTA, clave, atencion.reservar(texto));
    }

    @KafkaListener(topics = Destinos.INVENTARIO_LIBERAR, concurrency = "${mensajeria.consumidores:3}")
    void alLiberar(String texto, @Header(KafkaHeaders.RECEIVED_KEY) String clave) {
        kafka.send(Destinos.INVENTARIO_RESPUESTA, clave, atencion.liberar(texto));
    }
}
