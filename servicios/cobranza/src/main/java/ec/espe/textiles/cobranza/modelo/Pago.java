package ec.espe.textiles.cobranza.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// Una fila de cobranza.pago: el cobro de una compra (uno solo por compra)
@Entity
@Table(name = "pago", schema = "cobranza")
public class Pago {

    @Id
    private UUID pagoId;
    private UUID transactionId;     // la compra a la que pertenece (UNIQUE en la base)
    private BigDecimal monto;
    private String modalidad;       // CONTADO o CUOTAS
    private Integer numCuotas;      // contado: 1; sábanas: 2; cobertores: 3
    private String estado;          // APROBADO o RECHAZADO

    @Column(insertable = false, updatable = false)
    private LocalDateTime creadoEn; // la pone la base de datos

    protected Pago() { }            // lo exige JPA

    public Pago(UUID transactionId, BigDecimal monto, String modalidad, int numCuotas, String estado) {
        this.pagoId = UUID.randomUUID();
        this.transactionId = transactionId;
        this.monto = monto;
        this.modalidad = modalidad;
        this.numCuotas = numCuotas;
        this.estado = estado;
    }

    public UUID getPagoId() { return pagoId; }
    public UUID getTransactionId() { return transactionId; }
    public BigDecimal getMonto() { return monto; }
    public String getModalidad() { return modalidad; }
    public Integer getNumCuotas() { return numCuotas; }
    public String getEstado() { return estado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
