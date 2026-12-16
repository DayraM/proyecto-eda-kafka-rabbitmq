package ec.espe.textiles.inventario.controlador;

import ec.espe.textiles.inventario.dto.ResultadoReserva;
import ec.espe.textiles.inventario.dto.SolicitudReserva;
import ec.espe.textiles.inventario.servicio.ReservaService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

// Entrada HTTP para probar la reserva desde Postman o el navegador.
// En la Fase 3, el orquestador enviará estas mismas órdenes por el broker.
@RestController
@RequestMapping("/reservas")
public class ReservaController {

    private final ReservaService servicio;

    public ReservaController(ReservaService servicio) {
        this.servicio = servicio;
    }

    // POST http://localhost:8082/reservas
    // {"transactionId":"...","productoId":"COB-02","cantidad":2}
    @PostMapping
    public ResponseEntity<ResultadoReserva> reservar(@Valid @RequestBody SolicitudReserva s) {
        try {
            return ResponseEntity.ok(servicio.reservar(s.transactionId(), s.productoId(), s.cantidad()));
        } catch (DataIntegrityViolationException e) {
            // La misma compra llegó dos veces a la vez: la primera ya reservó
            return ResponseEntity.ok(new ResultadoReserva(s.transactionId(), s.productoId(), "RESERVADO", "ya procesada"));
        }
    }

    // POST http://localhost:8082/reservas/{transactionId}/liberar
    @PostMapping("/{transactionId}/liberar")
    public ResultadoReserva liberar(@PathVariable UUID transactionId) {
        return servicio.liberar(transactionId);
    }
}
