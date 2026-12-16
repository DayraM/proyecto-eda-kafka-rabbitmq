package ec.espe.textiles.pedidos.controlador;

import ec.espe.textiles.pedidos.dto.CambioEstado;
import ec.espe.textiles.pedidos.dto.SolicitudPedido;
import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.servicio.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

// Responde en http://localhost:8081/pedidos
// Es la puerta de entrada de las compras: aquí llegarán el navegador y JMeter.
@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService servicio;

    public PedidoController(PedidoService servicio) {
        this.servicio = servicio;
    }

    // POST http://localhost:8081/pedidos
    // {"clienteNombre":"Ana","productoId":"COB-02","cantidad":2,"modalidad":"CUOTAS"}
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Pedido registrar(@Valid @RequestBody SolicitudPedido s) {
        return servicio.registrar(s.clienteNombre(), s.productoId(), s.cantidad(), s.modalidad());
    }

    // GET http://localhost:8081/pedidos/{transactionId}
    @GetMapping("/{transactionId}")
    public ResponseEntity<Pedido> consultar(@PathVariable UUID transactionId) {
        return servicio.consultar(transactionId).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    // POST http://localhost:8081/pedidos/{transactionId}/estado   {"estado":"COMPLETADO"}
    // En la Fase 3 esto lo hará el orquestador por el broker.
    @PostMapping("/{transactionId}/estado")
    public ResponseEntity<Pedido> cerrar(@PathVariable UUID transactionId, @Valid @RequestBody CambioEstado c) {
        return servicio.cerrar(transactionId, c.estado()).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    // Producto inexistente o estado no válido: 400 con el motivo
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosIncorrectos(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    // Inventario apagado al pedir el catálogo: 503 (servicio no disponible)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> sinCatalogo(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", e.getMessage()));
    }
}
