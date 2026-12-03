package ec.espe.textiles.inventario.modelo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;

// Representa una fila de la tabla inventario.producto
@Entity
@Table(name = "producto", schema = "inventario")
public class Producto {

    @Id
    private String productoId;      // SAB-01, COB-02, ...
    private String nombre;          // Sábana o Cobertor
    private String medida;          // 1½ plazas, 2 plazas, ...
    private BigDecimal precioContado;
    private BigDecimal precioCuotas;
    private Integer numCuotas;      // 2 sábanas, 3 cobertores
    private Integer stockInicial;
    private Integer stockActual;    // nunca negativo

    @Version
    private Integer version;        // control de concurrencia (se usa al reservar)

    public String getProductoId() { return productoId; }
    public String getNombre() { return nombre; }
    public String getMedida() { return medida; }
    public BigDecimal getPrecioContado() { return precioContado; }
    public BigDecimal getPrecioCuotas() { return precioCuotas; }
    public Integer getNumCuotas() { return numCuotas; }
    public Integer getStockInicial() { return stockInicial; }
    public Integer getStockActual() { return stockActual; }
    public Integer getVersion() { return version; }
}