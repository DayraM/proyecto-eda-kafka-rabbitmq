package ec.espe.textiles.orquestador.mensajeria;

import ec.espe.textiles.orquestador.servicio.SagaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.UUID;

// Versión Kafka de la mensajería del orquestador (broker=kafka).
// Publica cada orden en su tema, con el identificador de la compra como clave:
// así todos los mensajes de una misma compra van a la misma partición y en orden.
@Component
@ConditionalOnProperty(name = "broker", havingValue = "kafka")
public class KafkaMensajeria implements Mensajeria {

    private static final Logger log = LoggerFactory.getLogger(KafkaMensajeria.class);

    private final KafkaTemplate<String, String> kafka;
    private final SagaService saga;
    private final AtencionRespuestas atencion;

    public KafkaMensajeria(KafkaTemplate<String, String> kafka, @Lazy SagaService saga, AtencionRespuestas atencion) {
        this.kafka = kafka;
        this.saga = saga;
        this.atencion = atencion;
    }

    private void publicar(String destino, UUID tx, Object mensaje, boolean fallaLaSaga) {
        kafka.send(destino, tx.toString(), Json.escribir(mensaje)).whenComplete((ok, error) -> {
            if (error != null) {
                log.warn("Kafka no aceptó el mensaje {} de {}: {}", destino, tx, error.getMessage());
                if (fallaLaSaga) saga.fallo(tx, "ERROR_BROKER");
            }
        });
    }

    @Override
    public void reservarInventario(UUID tx, String productoId, int cantidad) {
        publicar(Destinos.INVENTARIO_RESERVAR, tx, new Mensajes.OrdenReserva(tx, productoId, cantidad), true);
    }

    @Override
    public void procesarPago(UUID tx, BigDecimal monto, String modalidad, int numCuotas) {
        publicar(Destinos.COBRANZA_COBRAR, tx, new Mensajes.OrdenCobro(tx, monto, modalidad, numCuotas), true);
    }

    @Override
    public void liberarInventario(UUID tx) {
        publicar(Destinos.INVENTARIO_LIBERAR, tx, new Mensajes.OrdenLiberar(tx), true);
    }

    @Override
    public void cerrarPedido(UUID tx, String estadoFinal) {
        publicar(Destinos.PEDIDO_ESTADO, tx, new Mensajes.EstadoPedido(tx, estadoFinal), false);
    }

    @KafkaListener(topics = Destinos.PEDIDO_CREADO, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirPedido(String texto) {
        atencion.pedidoCreado(texto);
    }

    @KafkaListener(topics = Destinos.INVENTARIO_RESPUESTA, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirInventario(String texto) {
        atencion.respuestaInventario(texto);
    }

    @KafkaListener(topics = Destinos.COBRANZA_RESPUESTA, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirCobranza(String texto) {
        atencion.respuestaCobranza(texto);
    }
}
