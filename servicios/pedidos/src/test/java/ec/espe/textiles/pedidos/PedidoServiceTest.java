package ec.espe.textiles.pedidos;

import ec.espe.textiles.pedidos.dto.ProductoCatalogo;
import ec.espe.textiles.pedidos.modelo.Pedido;
import ec.espe.textiles.pedidos.servicio.Catalogo;
import ec.espe.textiles.pedidos.servicio.OrquestadorCliente;
import ec.espe.textiles.pedidos.servicio.PedidoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

// Pruebas de Pedidos (T22). Usan la base de datos de Docker (puerto 5433).
// El catálogo se reemplaza por uno de prueba con los precios reales de la Tabla 12,
// para no depender de que Inventario esté encendido.
@SpringBootTest
class PedidoServiceTest {

    @Autowired PedidoService servicio;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean Catalogo catalogo;
    @MockitoBean OrquestadorCliente orquestador;   // las pruebas de Pedidos no inician la Saga

    private final List<UUID> compras = new CopyOnWriteArrayList<>();

    @BeforeEach
    void catalogoDePrueba() {
        Map<String, ProductoCatalogo> productos = Map.of(
                "SAB-01", new ProductoCatalogo("SAB-01", "Sábana", "1½ plazas", new BigDecimal("20.00"), new BigDecimal("30.00"), 2),
                "COB-02", new ProductoCatalogo("COB-02", "Cobertor", "2 plazas", new BigDecimal("60.00"), new BigDecimal("85.00"), 3));
        when(catalogo.buscar(anyString())).thenAnswer(i -> Optional.ofNullable(productos.get(i.<String>getArgument(0))));
    }

    @AfterEach
    void limpiar() {
        for (UUID tx : compras) jdbc.update("DELETE FROM pedidos.pedido WHERE transaction_id = ?", tx);
    }

    @Test
    @DisplayName("Cobertor de 2 plazas a cuotas, 2 unidades: 170.00 en 3 cuotas, PENDIENTE")
    void cobertorACuotas() {
        Pedido p = registrar("COB-02", 2, "CUOTAS");
        assertEquals(0, new BigDecimal("170.00").compareTo(p.getMontoTotal()));
        assertEquals(3, p.getNumCuotas());
        assertEquals("PENDIENTE", p.getEstado());
    }

    @Test
    @DisplayName("Sábana de 1½ plazas al contado, 3 unidades: 60.00 en 1 pago")
    void sabanaAlContado() {
        Pedido p = registrar("SAB-01", 3, "CONTADO");
        assertEquals(0, new BigDecimal("60.00").compareTo(p.getMontoTotal()));
        assertEquals(1, p.getNumCuotas());
    }

    @Test
    @DisplayName("Sábana a cuotas: se paga en 2 cuotas")
    void sabanaACuotas() {
        Pedido p = registrar("SAB-01", 1, "CUOTAS");
        assertEquals(0, new BigDecimal("30.00").compareTo(p.getMontoTotal()));
        assertEquals(2, p.getNumCuotas());
    }

    @Test
    @DisplayName("Un producto que no existe se rechaza sin guardar nada")
    void productoInexistente() {
        int antes = total();
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar("Ana", "XXX-99", 1, "CONTADO"));
        assertEquals(antes, total());
    }

    @Test
    @DisplayName("Un pedido cerrado no cambia de estado aunque llegue otro aviso")
    void estadoFinalNoSePisa() {
        Pedido p = registrar("COB-02", 1, "CONTADO");
        assertEquals("COMPLETADO", servicio.cerrar(p.getTransactionId(), "COMPLETADO").orElseThrow().getEstado());
        assertEquals("COMPLETADO", servicio.cerrar(p.getTransactionId(), "CANCELADO").orElseThrow().getEstado());
    }

    @Test
    @DisplayName("Un estado que no es final se rechaza")
    void estadoNoValido() {
        Pedido p = registrar("COB-02", 1, "CONTADO");
        assertThrows(IllegalArgumentException.class, () -> servicio.cerrar(p.getTransactionId(), "RESERVADO"));
        assertEquals("PENDIENTE", servicio.consultar(p.getTransactionId()).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("60 compradores registran 200 pedidos a la vez: 200 pedidos con identificadores distintos")
    void pedidosConcurrentes() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(60);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Pedido>> tareas = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            tareas.add(pool.submit(() -> {
                salida.await();
                return servicio.registrar("Cliente", "COB-02", 1, "CONTADO");
            }));
        }
        salida.countDown();
        Set<UUID> ids = new HashSet<>();
        for (Future<Pedido> t : tareas) {
            UUID tx = t.get(60, TimeUnit.SECONDS).getTransactionId();
            compras.add(tx);
            ids.add(tx);
        }
        pool.shutdown();
        assertEquals(200, ids.size());
        int guardados = 0;
        for (UUID tx : ids) guardados += jdbc.queryForObject("SELECT COUNT(*) FROM pedidos.pedido WHERE transaction_id = ?", Integer.class, tx);
        assertEquals(200, guardados);
    }

    // --- ayudas ---
    private Pedido registrar(String producto, int cantidad, String modalidad) {
        Pedido p = servicio.registrar("Cliente de prueba", producto, cantidad, modalidad);
        compras.add(p.getTransactionId());
        return p;
    }

    private int total() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM pedidos.pedido", Integer.class);
    }
}
