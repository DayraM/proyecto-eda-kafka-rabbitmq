package ec.espe.textiles.pedidos.servicio;

import ec.espe.textiles.pedidos.dto.ProductoCatalogo;
import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.repositorio.PedidoRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// Reglas de Pedidos (PR1 registrar una compra).
@Service
public class PedidoService {

    private static final Set<String> ESTADOS_FINALES = Set.of("COMPLETADO", "RECHAZADO", "CANCELADO", "FALLIDO");

    private final PedidoRepository pedidos;
    private final Catalogo catalogo;
    private final OrquestadorCliente orquestador;

    public PedidoService(PedidoRepository pedidos, Catalogo catalogo, OrquestadorCliente orquestador) {
        this.pedidos = pedidos;
        this.catalogo = catalogo;
        this.orquestador = orquestador;
    }

    // Registra la compra en estado PENDIENTE con su monto calculado y avisa al orquestador
    public Pedido registrar(String clienteNombre, String productoId, int cantidad, String modalidad) {
        long inicioMs = System.currentTimeMillis();   // desde aquí se mide la latencia de la compra
        ProductoCatalogo p = catalogo.buscar(productoId)
                .orElseThrow(() -> new IllegalArgumentException("el producto " + productoId + " no existe"));

        // Regla de negocio 4: al contado se paga el precio al contado en 1 pago;
        // a cuotas, el precio a cuotas en 2 (sábanas) o 3 (cobertores) cuotas
        boolean contado = modalidad.equals("CONTADO");
        BigDecimal precio = contado ? p.precioContado() : p.precioCuotas();
        BigDecimal monto = precio.multiply(BigDecimal.valueOf(cantidad));
        int numCuotas = contado ? 1 : p.numCuotas();

        Pedido pedido = pedidos.save(new Pedido(clienteNombre, productoId, cantidad, monto, modalidad, numCuotas));
        orquestador.iniciarSaga(pedido, inicioMs);
        return pedido;
    }

    // Cierra el pedido con el estado final que decide la Saga.
    // Si ya estaba cerrado, no se cambia (un mensaje repetido no lo pisa).
    public Optional<Pedido> cerrar(UUID transactionId, String estado) {
        if (!ESTADOS_FINALES.contains(estado)) {
            throw new IllegalArgumentException("estado final no válido: " + estado);
        }
        pedidos.cerrar(transactionId, estado);
        return pedidos.findByTransactionId(transactionId);
    }

    public Optional<Pedido> consultar(UUID transactionId) {
        return pedidos.findByTransactionId(transactionId);
    }
}
