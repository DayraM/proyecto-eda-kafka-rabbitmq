package ec.espe.textiles.pedidos.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// Una fila de pedidos.pedido: el cuaderno de pedidos de la empresa
@Entity
@Table(name = "pedido", schema = "pedidos")
public class Pedido {

    @Id
    private UUID pedidoId;
    private UUID transactionId;     // identifica la compra en todos los servicios
    private String clienteNombre;
    private String productoId;
    private Integer cantidad;       // 1 a 5 unidades (regla de negocio 3)
    private BigDecimal montoTotal;
    private String modalidad;       // CONTADO o CUOTAS
    private Integer numCuotas;      // contado: 1; sábanas: 2; cobertores: 3
    private String estado;          // PENDIENTE, COMPLETADO, RECHAZADO, CANCELADO o FALLIDO

    @Column(updatable = false)
    private LocalDateTime creadoEn; // hora en que se registró

    protected Pedido() { }          // lo exige JPA

    public Pedido(String clienteNombre, String productoId, int cantidad, BigDecimal montoTotal,
                  String modalidad, int numCuotas) {
        this.pedidoId = UUID.randomUUID();
        this.transactionId = UUID.randomUUID();
        this.clienteNombre = clienteNombre;
        this.productoId = productoId;
        this.cantidad = cantidad;
        this.montoTotal = montoTotal;
        this.modalidad = modalidad;
        this.numCuotas = numCuotas;
        this.estado = "PENDIENTE";
        this.creadoEn = LocalDateTime.now();
    }

    public UUID getPedidoId() { return pedidoId; }
    public UUID getTransactionId() { return transactionId; }
    public String getClienteNombre() { return clienteNombre; }
    public String getProductoId() { return productoId; }
    public Integer getCantidad() { return cantidad; }
    public BigDecimal getMontoTotal() { return montoTotal; }
    public String getModalidad() { return modalidad; }
    public Integer getNumCuotas() { return numCuotas; }
    public String getEstado() { return estado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
