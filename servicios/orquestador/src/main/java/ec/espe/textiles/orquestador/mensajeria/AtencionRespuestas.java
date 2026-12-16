package ec.espe.textiles.orquestador.mensajeria;

import ec.espe.textiles.orquestador.dto.SolicitudSaga;
import ec.espe.textiles.orquestador.servicio.SagaService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

// Lo que hace el orquestador con cada mensaje que recibe, sea de Kafka o de RabbitMQ.
// Los dos brokers llaman a estos mismos métodos: la lógica es idéntica.
@Component
public class AtencionRespuestas {

    private final SagaService saga;

    public AtencionRespuestas(@Lazy SagaService saga) {
        this.saga = saga;
    }

    public void pedidoCreado(String texto) {
        saga.iniciar(Json.leer(texto, SolicitudSaga.class));
    }

    public void respuestaInventario(String texto) {
        Mensajes.RespuestaInventario r = Json.leer(texto, Mensajes.RespuestaInventario.class);
        switch (r.resultado()) {
            case "RESERVADO" -> saga.alReservar(r.transactionId(), true);
            case "RECHAZADO" -> saga.alReservar(r.transactionId(), false);
            case "LIBERADO"  -> saga.alLiberar(r.transactionId());
            default          -> saga.fallo(r.transactionId(), "RESPUESTA_INVENTARIO_DESCONOCIDA");
        }
    }

    public void respuestaCobranza(String texto) {
        Mensajes.RespuestaCobranza r = Json.leer(texto, Mensajes.RespuestaCobranza.class);
        saga.alCobrar(r.transactionId(), "APROBADO".equals(r.estado()));
    }
}
