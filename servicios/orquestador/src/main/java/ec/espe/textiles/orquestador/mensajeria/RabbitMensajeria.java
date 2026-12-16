package ec.espe.textiles.orquestador.mensajeria;

import ec.espe.textiles.orquestador.servicio.SagaService;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.UUID;

// Versión RabbitMQ de la mensajería del orquestador (broker=rabbitmq).
// Publica cada orden en su cola (por el intercambio por defecto, con el nombre
// de la cola como clave) y escucha las respuestas en sus colas.
@Component
@ConditionalOnProperty(name = "broker", havingValue = "rabbitmq")
public class RabbitMensajeria implements Mensajeria {

    private final RabbitTemplate rabbit;
    private final SagaService saga;
    private final AtencionRespuestas atencion;

    public RabbitMensajeria(RabbitTemplate rabbit, @Lazy SagaService saga, AtencionRespuestas atencion) {
        this.rabbit = rabbit;
        this.saga = saga;
        this.atencion = atencion;
    }

    private void publicar(String destino, UUID tx, Object mensaje, boolean fallaLaSaga) {
        try {
            rabbit.convertAndSend(destino, Json.escribir(mensaje));
        } catch (AmqpException e) {
            if (fallaLaSaga) saga.fallo(tx, "ERROR_BROKER");
        }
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

    @RabbitListener(queues = Destinos.PEDIDO_CREADO, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirPedido(String texto) {
        atencion.pedidoCreado(texto);
    }

    @RabbitListener(queues = Destinos.INVENTARIO_RESPUESTA, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirInventario(String texto) {
        atencion.respuestaInventario(texto);
    }

    @RabbitListener(queues = Destinos.COBRANZA_RESPUESTA, concurrency = "${mensajeria.consumidores:3}")
    void alRecibirCobranza(String texto) {
        atencion.respuestaCobranza(texto);
    }
}
