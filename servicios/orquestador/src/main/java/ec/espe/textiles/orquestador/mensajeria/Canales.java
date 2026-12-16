package ec.espe.textiles.orquestador.mensajeria;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

// Crea en el broker los canales que este servicio escucha, si todavía no existen.
// Kafka: temas con el mismo número de particiones que consumidores (mensajeria.particiones).
// RabbitMQ: colas durables (sobreviven a un reinicio del broker).
public class Canales {

    @Configuration
    @ConditionalOnProperty(name = "broker", havingValue = "kafka")
    public static class EnKafka {
        @Bean
        KafkaAdmin.NewTopics temas(@Value("${mensajeria.particiones:3}") int particiones) {
            return new KafkaAdmin.NewTopics(
                TopicBuilder.name(Destinos.PEDIDO_CREADO).partitions(particiones).replicas(1).build(),
                TopicBuilder.name(Destinos.INVENTARIO_RESPUESTA).partitions(particiones).replicas(1).build(),
                TopicBuilder.name(Destinos.COBRANZA_RESPUESTA).partitions(particiones).replicas(1).build(),
                TopicBuilder.name(Destinos.INVENTARIO_RESERVAR).partitions(particiones).replicas(1).build(),
                TopicBuilder.name(Destinos.INVENTARIO_LIBERAR).partitions(particiones).replicas(1).build(),
                TopicBuilder.name(Destinos.COBRANZA_COBRAR).partitions(particiones).replicas(1).build(),
                TopicBuilder.name(Destinos.PEDIDO_ESTADO).partitions(particiones).replicas(1).build());
        }
    }

    @Configuration
    @ConditionalOnProperty(name = "broker", havingValue = "rabbitmq")
    public static class EnRabbit {
        @Bean
        Declarables colas() {
            return new Declarables(
                new Queue(Destinos.PEDIDO_CREADO, true),
                new Queue(Destinos.INVENTARIO_RESPUESTA, true),
                new Queue(Destinos.COBRANZA_RESPUESTA, true),
                new Queue(Destinos.INVENTARIO_RESERVAR, true),
                new Queue(Destinos.INVENTARIO_LIBERAR, true),
                new Queue(Destinos.COBRANZA_COBRAR, true),
                new Queue(Destinos.PEDIDO_ESTADO, true));
        }
    }
}
