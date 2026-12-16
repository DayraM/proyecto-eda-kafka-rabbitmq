package ec.espe.textiles.orquestador.modelo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

// Una fila de saga.transaccion: el estado de cada compra y sus horas de inicio y fin.
// De inicio_ms y fin_ms sale la latencia que se mide en el experimento.
@Entity
@Table(name = "transaccion", schema = "saga")
public class Transaccion {

    @Id
    private UUID transactionId;
    private UUID pedidoId;
    private String estado;          // PENDIENTE, RESERVADO, COMPLETADO, RECHAZADO, CANCELADO o FALLIDO
    private String pasoActual;      // RESERVAR_INVENTARIO, PROCESAR_PAGO, LIBERAR_INVENTARIO o FIN
    private Long inicioMs;          // cuando Pedidos registró la compra (milisegundos)
    private Long finMs;             // cuando la compra terminó; vacío mientras sigue en curso
    private String broker;          // http, kafka o rabbitmq
    private String corrida;         // R01 ... R18
    private String tipoError;       // solo si termina FALLIDO

    // Datos de la compra que la Saga necesita entre un paso y otro
    private String productoId;
    private Integer cantidad;
    private BigDecimal monto;
    private String modalidad;
    private Integer numCuotas;

    protected Transaccion() { }

    public Transaccion(UUID transactionId, UUID pedidoId, long inicioMs, String broker, String corrida,
                       String productoId, int cantidad, BigDecimal monto, String modalidad, int numCuotas) {
        this.transactionId = transactionId;
        this.pedidoId = pedidoId;
        this.estado = "PENDIENTE";
        this.pasoActual = "RESERVAR_INVENTARIO";
        this.inicioMs = inicioMs;
        this.broker = broker;
        this.corrida = (corrida == null || corrida.isBlank()) ? null : corrida;
        this.productoId = productoId;
        this.cantidad = cantidad;
        this.monto = monto;
        this.modalidad = modalidad;
        this.numCuotas = numCuotas;
    }

    // Latencia de extremo a extremo; vacía mientras la compra sigue en curso
    public Long getLatenciaMs() { return finMs == null ? null : finMs - inicioMs; }

    public UUID getTransactionId() { return transactionId; }
    public UUID getPedidoId() { return pedidoId; }
    public String getEstado() { return estado; }
    public String getPasoActual() { return pasoActual; }
    public Long getInicioMs() { return inicioMs; }
    public Long getFinMs() { return finMs; }
    public String getBroker() { return broker; }
    public String getCorrida() { return corrida; }
    public String getTipoError() { return tipoError; }
    public String getProductoId() { return productoId; }
    public Integer getCantidad() { return cantidad; }
    public BigDecimal getMonto() { return monto; }
    public String getModalidad() { return modalidad; }
    public Integer getNumCuotas() { return numCuotas; }
}
