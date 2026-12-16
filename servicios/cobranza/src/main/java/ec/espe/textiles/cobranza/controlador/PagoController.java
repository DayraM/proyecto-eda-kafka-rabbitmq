package ec.espe.textiles.cobranza.controlador;

import ec.espe.textiles.cobranza.dto.ResultadoPago;
import ec.espe.textiles.cobranza.dto.SolicitudPago;
import ec.espe.textiles.cobranza.servicio.PagoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

// Entrada HTTP para probar el cobro desde PowerShell o el navegador.
// En la Fase 3, el orquestador enviará estas mismas órdenes por el broker.
@RestController
@RequestMapping("/pagos")
public class PagoController {

    private final PagoService servicio;

    public PagoController(PagoService servicio) {
        this.servicio = servicio;
    }

    // POST http://localhost:8083/pagos
    // {"transactionId":"...","monto":85.00,"modalidad":"CUOTAS","numCuotas":3}
    @PostMapping
    public ResultadoPago cobrar(@Valid @RequestBody SolicitudPago s) {
        return servicio.procesar(s.transactionId(), s.monto(), s.modalidad(), s.numCuotas());
    }

    // GET http://localhost:8083/pagos/{transactionId}  (el pago con sus cuotas)
    @GetMapping("/{transactionId}")
    public ResponseEntity<ResultadoPago> consultar(@PathVariable UUID transactionId) {
        return servicio.consultar(transactionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Datos incoherentes (por ejemplo, contado en 3 cuotas): responde 400 con el motivo
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosIncorrectos(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
