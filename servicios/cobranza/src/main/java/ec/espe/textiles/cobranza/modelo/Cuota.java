package ec.espe.textiles.cobranza.modelo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

// Una fila de cobranza.cuota: cada pago mensual de una venta a cuotas
@Entity
@Table(name = "cuota", schema = "cobranza")
public class Cuota {

    @Id
    private UUID cuotaId;
    private UUID pagoId;
    private Integer numero;             // 1, 2 o 3
    private BigDecimal monto;
    private BigDecimal saldoPendiente;  // lo que falta pagar de esta cuota
    private String estado;              // PENDIENTE o PAGADA

    protected Cuota() { }

    public Cuota(UUID pagoId, int numero, BigDecimal monto) {
        this.cuotaId = UUID.randomUUID();
        this.pagoId = pagoId;
        this.numero = numero;
        this.monto = monto;
        this.saldoPendiente = monto;    // al crearse no se ha pagado nada
        this.estado = "PENDIENTE";
    }

    public UUID getCuotaId() { return cuotaId; }
    public UUID getPagoId() { return pagoId; }
    public Integer getNumero() { return numero; }
    public BigDecimal getMonto() { return monto; }
    public BigDecimal getSaldoPendiente() { return saldoPendiente; }
    public String getEstado() { return estado; }
}
