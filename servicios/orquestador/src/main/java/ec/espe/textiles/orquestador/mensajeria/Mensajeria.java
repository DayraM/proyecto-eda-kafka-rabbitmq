package ec.espe.textiles.orquestador.mensajeria;

import java.math.BigDecimal;
import java.util.UUID;

// Las órdenes que el orquestador envía a los demás servicios.
// Hoy se envían por HTTP (HttpMensajeria); en la Fase 3 se agregan otras dos
// versiones, una con Kafka y otra con RabbitMQ, sin cambiar la lógica de la Saga.
// Las respuestas vuelven al orquestador por SagaService.alReservar, alCobrar y alLiberar.
public interface Mensajeria {

    void reservarInventario(UUID transactionId, String productoId, int cantidad);

    void procesarPago(UUID transactionId, BigDecimal monto, String modalidad, int numCuotas);

    void liberarInventario(UUID transactionId);

    void cerrarPedido(UUID transactionId, String estadoFinal);
}
