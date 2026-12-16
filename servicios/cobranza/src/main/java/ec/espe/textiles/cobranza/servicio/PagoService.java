package ec.espe.textiles.cobranza.servicio;

import ec.espe.textiles.cobranza.dto.ResultadoPago;
import ec.espe.textiles.cobranza.modelo.Pago;
import ec.espe.textiles.cobranza.repositorio.CuotaRepository;
import ec.espe.textiles.cobranza.repositorio.PagoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Reglas de Cobranza (PR3 cobrar al contado o registrar el plan de cuotas).
// Más adelante, los mensajes del broker llamarán a este mismo método.
@Service
public class PagoService {

    private final PagoRepository pagos;
    private final CuotaRepository cuotas;
    private final RegistroPago registro;
    private final SimuladorPago simulador;

    public PagoService(PagoRepository pagos, CuotaRepository cuotas, RegistroPago registro, SimuladorPago simulador) {
        this.pagos = pagos;
        this.cuotas = cuotas;
        this.registro = registro;
        this.simulador = simulador;
    }

    public ResultadoPago procesar(UUID transactionId, BigDecimal monto, String modalidad, int numCuotas) {
        // Regla de negocio 4: contado = 1 pago; cuotas = 2 (sábanas) o 3 (cobertores)
        if (modalidad.equals("CONTADO") && numCuotas != 1) {
            throw new IllegalArgumentException("al contado se paga en 1 sola cuota");
        }
        if (modalidad.equals("CUOTAS") && numCuotas < 2) {
            throw new IllegalArgumentException("a cuotas se paga en 2 o 3 cuotas");
        }

        // Idempotencia: si esta compra ya se cobró, se devuelve el mismo resultado sin cobrar otra vez
        Optional<ResultadoPago> previo = consultar(transactionId);
        if (previo.isPresent()) {
            return conMotivo(previo.get(), "ya procesado");
        }

        boolean aprobado = simulador.aprueba(transactionId);
        try {
            registro.registrar(transactionId, monto, modalidad, numCuotas, aprobado);
        } catch (DataIntegrityViolationException e) {
            // La misma compra llegó dos veces a la vez: la otra ya la cobró
            return conMotivo(consultar(transactionId).orElseThrow(), "ya procesado");
        }
        ResultadoPago r = consultar(transactionId).orElseThrow();
        return aprobado ? r : conMotivo(r, "pago rechazado por la entidad (simulado)");
    }

    public Optional<ResultadoPago> consultar(UUID transactionId) {
        return pagos.findByTransactionId(transactionId).map(this::aResultado);
    }

    private ResultadoPago aResultado(Pago p) {
        List<ResultadoPago.CuotaResumen> lista = cuotas.findByPagoIdOrderByNumero(p.getPagoId()).stream()
                .map(c -> new ResultadoPago.CuotaResumen(c.getNumero(), c.getMonto(), c.getSaldoPendiente(), c.getEstado()))
                .toList();
        return new ResultadoPago(p.getTransactionId(), p.getEstado(), p.getModalidad(), p.getMonto(), lista, null);
    }

    private ResultadoPago conMotivo(ResultadoPago r, String motivo) {
        return new ResultadoPago(r.transactionId(), r.estado(), r.modalidad(), r.monto(), r.cuotas(), motivo);
    }
}
