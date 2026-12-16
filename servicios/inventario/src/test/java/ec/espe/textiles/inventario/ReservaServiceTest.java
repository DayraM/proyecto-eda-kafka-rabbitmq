package ec.espe.textiles.inventario;

import ec.espe.textiles.inventario.dto.ResultadoReserva;
import ec.espe.textiles.inventario.servicio.ReservaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Pruebas de la reserva (T20). Usan la base de datos de Docker (puerto 5433):
// antes de correrlas, el contenedor tf-postgres debe estar encendido.
// Trabajan con el COB-02 y al final dejan su stock como estaba.
@SpringBootTest
class ReservaServiceTest {

    private static final String PRODUCTO = "COB-02";

    @Autowired ReservaService servicio;
    @Autowired JdbcTemplate jdbc;

    private int stockOriginal;
    private final List<UUID> compras = new CopyOnWriteArrayList<>();

    @BeforeEach
    void preparar() {
        stockOriginal = stock();
        ponerStock(100);
    }

    @AfterEach
    void limpiar() {
        for (UUID tx : compras) {
            jdbc.update("DELETE FROM inventario.reserva WHERE transaction_id = ?", tx);
        }
        ponerStock(stockOriginal);
    }

    @Test
    @DisplayName("Reservar 2 unidades descuenta 2 del stock")
    void reservaDescuentaStock() {
        ResultadoReserva r = servicio.reservar(nuevaCompra(), PRODUCTO, 2);
        assertEquals("RESERVADO", r.estado());
        assertEquals(98, stock());
    }

    @Test
    @DisplayName("Sin stock suficiente se rechaza y el stock no cambia")
    void sinStockRechaza() {
        ponerStock(1);
        ResultadoReserva r = servicio.reservar(nuevaCompra(), PRODUCTO, 2);
        assertEquals("RECHAZADO", r.estado());
        assertEquals(1, stock());
    }

    @Test
    @DisplayName("La misma compra recibida dos veces descuenta una sola vez (idempotencia)")
    void mismaCompraDosVeces() {
        UUID tx = nuevaCompra();
        servicio.reservar(tx, PRODUCTO, 2);
        ResultadoReserva repetida = servicio.reservar(tx, PRODUCTO, 2);
        assertEquals("RESERVADO", repetida.estado());
        assertEquals(98, stock());
    }

    @Test
    @DisplayName("Liberar devuelve el stock una sola vez (compensación)")
    void liberarDevuelveUnaSolaVez() {
        UUID tx = nuevaCompra();
        servicio.reservar(tx, PRODUCTO, 2);
        servicio.liberar(tx);
        servicio.liberar(tx);
        assertEquals(100, stock());
    }

    @Test
    @DisplayName("60 compradores a la vez: 200 compras sobre 100 unidades venden exactamente 100")
    void sinSobreventaConConcurrencia() throws Exception {
        int hilos = 60, intentos = 200;
        int antes = unidadesReservadas();
        AtomicInteger reservadas = new AtomicInteger();
        AtomicInteger rechazadas = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch salida = new CountDownLatch(1);   // todos arrancan juntos

        List<Future<?>> tareas = new java.util.ArrayList<>();
        for (int i = 0; i < intentos; i++) {
            UUID tx = nuevaCompra();
            tareas.add(pool.submit(() -> {
                salida.await();
                String estado = servicio.reservar(tx, PRODUCTO, 1).estado();
                if (estado.equals("RESERVADO")) reservadas.incrementAndGet();
                else rechazadas.incrementAndGet();
                return null;
            }));
        }
        salida.countDown();
        for (Future<?> t : tareas) t.get(60, TimeUnit.SECONDS);
        pool.shutdown();

        int enReserva = unidadesReservadas() - antes;

        assertEquals(100, reservadas.get(), "compras reservadas");
        assertEquals(100, rechazadas.get(), "compras rechazadas");
        assertEquals(0, stock(), "stock final");
        assertEquals(100, enReserva, "unidades en reservas");
    }

    // --- ayudas ---
    private UUID nuevaCompra() {
        UUID tx = UUID.randomUUID();
        compras.add(tx);
        return tx;
    }

    private int stock() {
        return jdbc.queryForObject("SELECT stock_actual FROM inventario.producto WHERE producto_id = ?", Integer.class, PRODUCTO);
    }

    private int unidadesReservadas() {
        return jdbc.queryForObject(
                "SELECT COALESCE(SUM(cantidad), 0) FROM inventario.reserva WHERE producto_id = ? AND estado = 'RESERVADA'",
                Integer.class, PRODUCTO);
    }

    private void ponerStock(int unidades) {
        jdbc.update("UPDATE inventario.producto SET stock_actual = ? WHERE producto_id = ?", unidades, PRODUCTO);
    }
}
