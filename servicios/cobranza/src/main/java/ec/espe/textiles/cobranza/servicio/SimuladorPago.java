package ec.espe.textiles.cobranza.servicio;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.UUID;

// Pago simulado (regla de negocio 5): no hay pasarela real.
// Cada compra se convierte en un número del 0 al 99 a partir de su identificador;
// si ese número es menor que el porcentaje configurado (10), el pago se rechaza.
// Así se rechaza siempre la misma proporción, con Kafka y con RabbitMQ,
// y la misma compra recibe siempre la misma respuesta aunque llegue repetida.
@Component
public class SimuladorPago {

    private final int porcentajeRechazo;

    public SimuladorPago(@Value("${cobranza.porcentaje-rechazo:10}") int porcentajeRechazo) {
        this.porcentajeRechazo = porcentajeRechazo;
    }

    public boolean aprueba(UUID transactionId) {
        return Math.floorMod(transactionId.hashCode(), 100) >= porcentajeRechazo;
    }
}
