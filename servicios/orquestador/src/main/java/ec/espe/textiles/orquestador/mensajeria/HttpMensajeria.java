package ec.espe.textiles.orquestador.mensajeria;

import ec.espe.textiles.orquestador.servicio.SagaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Versión HTTP de la mensajería: llama a los servicios por sus direcciones REST.
// Cada orden se envía en segundo plano (como haría un broker) y la respuesta se
// entrega a la Saga cuando llega. Se usa para verificar el prototipo antes de los brokers.
@Component
@ConditionalOnProperty(name = "saga.broker", havingValue = "http", matchIfMissing = true)
public class HttpMensajeria implements Mensajeria {

    private static final Logger log = LoggerFactory.getLogger(HttpMensajeria.class);

    private final RestClient pedidos, inventario, cobranza;
    private final SagaService saga;
    private final ExecutorService enviar = Executors.newVirtualThreadPerTaskExecutor();

    public HttpMensajeria(@Value("${pedidos.url}") String pedidosUrl,
                          @Value("${inventario.url}") String inventarioUrl,
                          @Value("${cobranza.url}") String cobranzaUrl,
                          @Lazy SagaService saga) {
        this.pedidos = RestClient.create(pedidosUrl);
        this.inventario = RestClient.create(inventarioUrl);
        this.cobranza = RestClient.create(cobranzaUrl);
        this.saga = saga;
    }

    @Override
    public void reservarInventario(UUID tx, String productoId, int cantidad) {
        enviar.submit(() -> {
            try {
                Map<?, ?> r = inventario.post().uri("/reservas").contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("transactionId", tx, "productoId", productoId, "cantidad", cantidad))
                        .retrieve().body(Map.class);
                saga.alReservar(tx, "RESERVADO".equals(r.get("estado")));
            } catch (Exception e) {
                saga.fallo(tx, "ERROR_INVENTARIO");
            }
        });
    }

    @Override
    public void procesarPago(UUID tx, BigDecimal monto, String modalidad, int numCuotas) {
        enviar.submit(() -> {
            try {
                Map<?, ?> r = cobranza.post().uri("/pagos").contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("transactionId", tx, "monto", monto, "modalidad", modalidad, "numCuotas", numCuotas))
                        .retrieve().body(Map.class);
                saga.alCobrar(tx, "APROBADO".equals(r.get("estado")));
            } catch (Exception e) {
                saga.fallo(tx, "ERROR_COBRANZA");
            }
        });
    }

    @Override
    public void liberarInventario(UUID tx) {
        enviar.submit(() -> {
            try {
                inventario.post().uri("/reservas/{tx}/liberar", tx).retrieve().toBodilessEntity();
                saga.alLiberar(tx);
            } catch (Exception e) {
                saga.fallo(tx, "ERROR_COMPENSACION");
            }
        });
    }

    @Override
    public void cerrarPedido(UUID tx, String estadoFinal) {
        enviar.submit(() -> {
            try {
                pedidos.post().uri("/pedidos/{tx}/estado", tx).contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("estado", estadoFinal)).retrieve().toBodilessEntity();
            } catch (Exception e) {
                // La compra ya terminó en la Saga; solo queda registrado el aviso fallido
                log.warn("No se pudo avisar a Pedidos el estado {} de {}: {}", estadoFinal, tx, e.getMessage());
            }
        });
    }
}
