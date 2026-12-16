package ec.espe.textiles.cobranza.servicio;

import ec.espe.textiles.cobranza.modelo.Cuota;
import ec.espe.textiles.cobranza.modelo.Pago;
import ec.espe.textiles.cobranza.repositorio.CuotaRepository;
import ec.espe.textiles.cobranza.repositorio.PagoRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

// Guarda el pago y sus cuotas en UNA sola transacción:
// o se guarda todo, o no se guarda nada.
@Component
public class RegistroPago {

    private final PagoRepository pagos;
    private final CuotaRepository cuotas;

    public RegistroPago(PagoRepository pagos, CuotaRepository cuotas) {
        this.pagos = pagos;
        this.cuotas = cuotas;
    }

    @Transactional
    public Pago registrar(UUID transactionId, BigDecimal monto, String modalidad, int numCuotas, boolean aprobado) {
        // La columna transaction_id es UNIQUE: si la misma compra llega dos veces
        // al mismo tiempo, la segunda falla aquí y no se guarda nada de ella.
        Pago pago = pagos.saveAndFlush(new Pago(transactionId, monto, modalidad, numCuotas,
                aprobado ? "APROBADO" : "RECHAZADO"));

        if (aprobado && modalidad.equals("CUOTAS")) {
            // Divide el monto en cuotas iguales; la última absorbe los centavos que sobran.
            // Ejemplo: 85.00 en 3 cuotas = 28.33 + 28.33 + 28.34
            BigDecimal base = monto.divide(BigDecimal.valueOf(numCuotas), 2, RoundingMode.DOWN);
            BigDecimal ultima = monto.subtract(base.multiply(BigDecimal.valueOf(numCuotas - 1)));
            for (int n = 1; n <= numCuotas; n++) {
                cuotas.save(new Cuota(pago.getPagoId(), n, n < numCuotas ? base : ultima));
            }
        }
        return pago;
    }
}
