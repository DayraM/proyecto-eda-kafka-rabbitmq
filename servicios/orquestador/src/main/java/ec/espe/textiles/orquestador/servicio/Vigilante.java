package ec.espe.textiles.orquestador.servicio;

import ec.espe.textiles.orquestador.repositorio.TransaccionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.UUID;

// Revisa cada segundo si alguna compra superó el tiempo máximo sin terminar
// y la marca FALLIDO (regla de negocio 5). Así toda compra termina en un estado final.
@Configuration
@EnableScheduling
public class Vigilante {

    private final TransaccionRepository transacciones;
    private final SagaService saga;
    private final long tiempoMaximoMs;

    public Vigilante(TransaccionRepository transacciones, SagaService saga,
                     @Value("${saga.tiempo-maximo-ms:30000}") long tiempoMaximoMs) {
        this.transacciones = transacciones;
        this.saga = saga;
        this.tiempoMaximoMs = tiempoMaximoMs;
    }

    @Scheduled(fixedDelay = 1000)
    public void revisar() {
        long limite = System.currentTimeMillis() - tiempoMaximoMs;
        for (UUID tx : transacciones.vencidas(limite)) {
            saga.fallo(tx, "TIEMPO_EXCEDIDO");
        }
    }
}
