package ec.espe.textiles.inventario.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

// Representa una fila de la tabla inventario.reserva:
// las unidades que se separaron para una compra (una sola reserva por compra)
@Entity
@Table(name = "reserva", schema = "inventario")
public class Reserva {

    @Id
    private UUID reservaId;
    private UUID transactionId;     // la compra a la que pertenece
    private String productoId;
    private Integer cantidad;
    private String estado;          // RESERVADA o LIBERADA

    @Column(insertable = false, updatable = false)
    private LocalDateTime creadoEn; // la pone la base de datos

    protected Reserva() { }         // lo exige JPA

    public Reserva(UUID transactionId, String productoId, int cantidad) {
        this.reservaId = UUID.randomUUID();
        this.transactionId = transactionId;
        this.productoId = productoId;
        this.cantidad = cantidad;
        this.estado = "RESERVADA";
    }

    public UUID getReservaId() { return reservaId; }
    public UUID getTransactionId() { return transactionId; }
    public String getProductoId() { return productoId; }
    public Integer getCantidad() { return cantidad; }
    public String getEstado() { return estado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
