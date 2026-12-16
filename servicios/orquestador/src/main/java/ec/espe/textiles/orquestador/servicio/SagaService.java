package ec.espe.textiles.orquestador.servicio;

import ec.espe.textiles.orquestador.dto.SolicitudSaga;
import ec.espe.textiles.orquestador.mensajeria.Mensajeria;
import ec.espe.textiles.orquestador.modelo.Transaccion;
import ec.espe.textiles.orquestador.repositorio.TransaccionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.UUID;

// La Saga orquestada (Figura 4 del informe):
//   PENDIENTE --reservar--> RESERVADO --cobrar--> COMPLETADO
//       |                      |
//   sin stock: RECHAZADO    pago rechazado: liberar inventario --> CANCELADO
//   error técnico o tiempo excedido en cualquier paso: FALLIDO
// Cada método mueve la compra un paso y envía la orden siguiente.
@Service
public class SagaService {

    private final TransaccionRepository transacciones;
    private final Mensajeria mensajeria;
    private final String broker;
    private final String corrida;

    public SagaService(TransaccionRepository transacciones, Mensajeria mensajeria,
                       @Value("${saga.broker:http}") String broker,
                       @Value("${saga.corrida:}") String corrida) {
        this.transacciones = transacciones;
        this.mensajeria = mensajeria;
        this.broker = broker;
        this.corrida = corrida;
    }

    // PR1: empieza la compra y pide la reserva (PR2)
    public void iniciar(SolicitudSaga s) {
        if (transacciones.existsById(s.transactionId())) {
            return;                                     // la misma compra no se inicia dos veces
        }
        transacciones.save(new Transaccion(s.transactionId(), s.pedidoId(), s.inicioMs(), broker, corrida,
                s.productoId(), s.cantidad(), s.monto(), s.modalidad(), s.numCuotas()));
        mensajeria.reservarInventario(s.transactionId(), s.productoId(), s.cantidad());
    }

    // Respuesta de Inventario
    public void alReservar(UUID tx, boolean reservado) {
        if (reservado) {
            if (transacciones.avanzar(tx, "PENDIENTE", "RESERVAR_INVENTARIO", "RESERVADO", "PROCESAR_PAGO") == 1) {
                Transaccion t = transacciones.findById(tx).orElseThrow();
                mensajeria.procesarPago(tx, t.getMonto(), t.getModalidad(), t.getNumCuotas());   // PR3
            }
        } else if (transacciones.terminar(tx, "PENDIENTE", "RESERVAR_INVENTARIO", "RECHAZADO", ahora()) == 1) {
            mensajeria.cerrarPedido(tx, "RECHAZADO");
        }
    }

    // Respuesta de Cobranza
    public void alCobrar(UUID tx, boolean aprobado) {
        if (aprobado) {
            if (transacciones.terminar(tx, "RESERVADO", "PROCESAR_PAGO", "COMPLETADO", ahora()) == 1) {
                mensajeria.cerrarPedido(tx, "COMPLETADO");
            }
        } else if (transacciones.avanzar(tx, "RESERVADO", "PROCESAR_PAGO", "RESERVADO", "LIBERAR_INVENTARIO") == 1) {
            mensajeria.liberarInventario(tx);                                                     // PR4
        }
    }

    // Respuesta de Inventario a la compensación
    public void alLiberar(UUID tx) {
        if (transacciones.terminar(tx, "RESERVADO", "LIBERAR_INVENTARIO", "CANCELADO", ahora()) == 1) {
            mensajeria.cerrarPedido(tx, "CANCELADO");
        }
    }

    // Error técnico o tiempo excedido (regla de negocio 5)
    public void fallo(UUID tx, String tipoError) {
        Optional<Transaccion> antes = transacciones.findById(tx);
        if (transacciones.fallar(tx, ahora(), tipoError) == 1) {
            // Si ya había unidades reservadas, se devuelven para no dejarlas retenidas
            if (antes.isPresent() && "RESERVADO".equals(antes.get().getEstado())) {
                mensajeria.liberarInventario(tx);
            }
            mensajeria.cerrarPedido(tx, "FALLIDO");
        }
    }

    public Optional<Transaccion> consultar(UUID tx) {
        return transacciones.findById(tx);
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }
}
