package ec.espe.textiles.inventario.servicio;

import ec.espe.textiles.inventario.dto.ResultadoReserva;
import ec.espe.textiles.inventario.modelo.Reserva;
import ec.espe.textiles.inventario.repositorio.ProductoRepository;
import ec.espe.textiles.inventario.repositorio.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

// Reglas del Inventario (PR2 reservar y PR4 compensar).
// Más adelante, los mensajes del broker llamarán a estos mismos métodos.
@Service
public class ReservaService {

    private final ProductoRepository productos;
    private final ReservaRepository reservas;

    public ReservaService(ProductoRepository productos, ReservaRepository reservas) {
        this.productos = productos;
        this.reservas = reservas;
    }

    // Reserva unidades para una compra. Todo ocurre en una sola transacción:
    // si algo falla, el descuento se deshace solo.
    @Transactional
    public ResultadoReserva reservar(UUID transactionId, String productoId, int cantidad) {
        // Idempotencia: si esta compra ya tiene reserva, no se descuenta otra vez
        var existente = reservas.findByTransactionId(transactionId);
        if (existente.isPresent()) {
            Reserva r = existente.get();
            String estado = r.getEstado().equals("RESERVADA") ? "RESERVADO" : "LIBERADO";
            return new ResultadoReserva(transactionId, r.getProductoId(), estado, "ya procesada");
        }

        if (!productos.existsById(productoId)) {
            return new ResultadoReserva(transactionId, productoId, "RECHAZADO", "producto no existe");
        }

        // Revisa y descuenta a la vez (ver ProductoRepository.descontarStock)
        int filas = productos.descontarStock(productoId, cantidad);
        if (filas == 0) {
            return new ResultadoReserva(transactionId, productoId, "RECHAZADO", "stock insuficiente");
        }

        // La columna transaction_id es UNIQUE: si llegara la misma compra dos veces
        // al mismo tiempo, la segunda falla aquí y su descuento se deshace.
        reservas.saveAndFlush(new Reserva(transactionId, productoId, cantidad));
        return new ResultadoReserva(transactionId, productoId, "RESERVADO", null);
    }

    // Compensación: devuelve las unidades si el cobro fue rechazado.
    // Si se llama dos veces, la segunda no hace nada.
    @Transactional
    public ResultadoReserva liberar(UUID transactionId) {
        var reserva = reservas.findByTransactionId(transactionId);
        if (reserva.isEmpty()) {
            return new ResultadoReserva(transactionId, null, "LIBERADO", "no había reserva");
        }
        Reserva r = reserva.get();
        if (reservas.marcarLiberada(transactionId) == 1) {
            productos.devolverStock(r.getProductoId(), r.getCantidad());
            return new ResultadoReserva(transactionId, r.getProductoId(), "LIBERADO", null);
        }
        return new ResultadoReserva(transactionId, r.getProductoId(), "LIBERADO", "ya liberada");
    }
}
