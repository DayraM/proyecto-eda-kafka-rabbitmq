package ec.espe.textiles.pedidos.mensajeria;

import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.repositorio.PedidoRepository;
import ec.espe.textiles.pedidos.servicio.OrquestadorCliente;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

// Pedidos con Kafka (broker=kafka): publica cada compra nueva y escucha su estado final
@Component
@ConditionalOnProperty(name = "broker", havingValue = "kafka")
public class KafkaPedidos implements OrquestadorCliente {

    private final KafkaTemplate<String, String> kafka;
    private final PedidoRepository repositorio;
    private final AtencionMensajes atencion;

    public KafkaPedidos(KafkaTemplate<String, String> kafka, PedidoRepository repositorio, AtencionMensajes atencion) {
        this.kafka = kafka;
        this.repositorio = repositorio;
        this.atencion = atencion;
    }

    @Override
    public void iniciarSaga(Pedido p, long inicioMs) {
        kafka.send(Destinos.PEDIDO_CREADO, p.getTransactionId().toString(), AtencionMensajes.pedidoCreado(p, inicioMs))
             .whenComplete((ok, error) -> {
                 if (error != null) repositorio.cerrar(p.getTransactionId(), "FALLIDO");
             });
    }

    @KafkaListener(topics = Destinos.PEDIDO_ESTADO, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirEstado(String texto) {
        atencion.estadoPedido(texto);
    }
}
