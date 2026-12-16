package ec.espe.textiles.pedidos.servicio;

import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.repositorio.PedidoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Versión HTTP del aviso al orquestador (broker=http).
// El aviso va en segundo plano: el comprador recibe su respuesta enseguida
// ("pedido recibido") y la compra sigue sola. Si el orquestador no responde,
// el pedido se cierra como FALLIDO para que ninguna compra quede a medias.
@Component
@ConditionalOnProperty(name = "broker", havingValue = "http", matchIfMissing = true)
public class OrquestadorClienteHttp implements OrquestadorCliente {

    private static final Logger log = LoggerFactory.getLogger(OrquestadorCliente.class);

    private final RestClient orquestador;
    private final PedidoRepository pedidos;
    private final ExecutorService enviar = Executors.newVirtualThreadPerTaskExecutor();

    public OrquestadorClienteHttp(@Value("${orquestador.url}") String url, PedidoRepository pedidos) {
        this.orquestador = RestClient.create(url);
        this.pedidos = pedidos;
    }

    @Override
    public void iniciarSaga(Pedido p, long inicioMs) {
        enviar.submit(() -> {
            try {
                orquestador.post().uri("/sagas").contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("transactionId", p.getTransactionId(), "pedidoId", p.getPedidoId(),
                                "productoId", p.getProductoId(), "cantidad", p.getCantidad(),
                                "monto", p.getMontoTotal(), "modalidad", p.getModalidad(),
                                "numCuotas", p.getNumCuotas(), "inicioMs", inicioMs))
                        .retrieve().toBodilessEntity();
            } catch (Exception e) {
                log.warn("El orquestador no respondió; el pedido {} queda FALLIDO: {}", p.getTransactionId(), e.getMessage());
                pedidos.cerrar(p.getTransactionId(), "FALLIDO");
            }
        });
    }
}
