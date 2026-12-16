package ec.espe.textiles.orquestador.controlador;

import ec.espe.textiles.orquestador.dto.SolicitudSaga;
import ec.espe.textiles.orquestador.modelo.Transaccion;
import ec.espe.textiles.orquestador.servicio.SagaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

// Responde en http://localhost:8080/sagas
@RestController
@RequestMapping("/sagas")
public class SagaController {

    private final SagaService saga;

    public SagaController(SagaService saga) {
        this.saga = saga;
    }

    // Pedidos llama aquí al registrar una compra. Responde enseguida (202 = aceptada)
    // y la Saga sigue sola en segundo plano.
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void iniciar(@Valid @RequestBody SolicitudSaga s) {
        saga.iniciar(s);
    }

    // GET http://localhost:8080/sagas/{transactionId}: estado, paso y latencia de la compra
    @GetMapping("/{transactionId}")
    public ResponseEntity<Transaccion> consultar(@PathVariable UUID transactionId) {
        return saga.consultar(transactionId).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
