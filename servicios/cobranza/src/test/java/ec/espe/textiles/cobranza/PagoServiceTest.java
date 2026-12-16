package ec.espe.textiles.cobranza;

import ec.espe.textiles.cobranza.dto.ResultadoPago;
import ec.espe.textiles.cobranza.servicio.PagoService;
import ec.espe.textiles.cobranza.servicio.SimuladorPago;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

// Pruebas del cobro (T21). Usan la base de datos de Docker (puerto 5433):
// antes de correrlas, el contenedor tf-postgres debe estar encendido.
// Al final borran los pagos y cuotas que crearon.
@SpringBootTest
class PagoServiceTest {

    @Autowired PagoService servicio;
    @Autowired SimuladorPago simulador;
    @Autowired JdbcTemplate jdbc;

    private final List<UUID> compras = new CopyOnWriteArrayList<>();

    @AfterEach
    void limpiar() {
        for (UUID tx : compras) {
            jdbc.update("DELETE FROM cobranza.cuota WHERE pago_id IN (SELECT pago_id FROM cobranza.pago WHERE transaction_id = ?)", tx);
            jdbc.update("DELETE FROM cobranza.pago WHERE transaction_id = ?", tx);
        }
    }

    @Test
    @DisplayName("Pago al contado aprobado: un solo pago y ninguna cuota")
    void contadoAprobado() {
        ResultadoPago r = servicio.procesar(compraAprobada(), new BigDecimal("60.00"), "CONTADO", 1);
        assertEquals("APROBADO", r.estado());
        assertTrue(r.cuotas().isEmpty());
    }

    @Test
    @DisplayName("Cobertor a cuotas: 85.00 en 3 cuotas de 28.33 + 28.33 + 28.34, todas pendientes")
    void cuotasCobertor() {
        ResultadoPago r = servicio.procesar(compraAprobada(), new BigDecimal("85.00"), "CUOTAS", 3);
        assertEquals("APROBADO", r.estado());
        assertEquals(3, r.cuotas().size());
        assertEquals(0, new BigDecimal("28.33").compareTo(r.cuotas().get(0).monto()));
        assertEquals(0, new BigDecimal("28.34").compareTo(r.cuotas().get(2).monto()));
        BigDecimal suma = r.cuotas().stream().map(ResultadoPago.CuotaResumen::saldoPendiente).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("85.00").compareTo(suma), "el saldo pendiente suma el total");
        assertTrue(r.cuotas().stream().allMatch(c -> c.estado().equals("PENDIENTE")));
    }

    @Test
    @DisplayName("Sábana a cuotas: 35.00 en 2 cuotas de 17.50")
    void cuotasSabana() {
        ResultadoPago r = servicio.procesar(compraAprobada(), new BigDecimal("35.00"), "CUOTAS", 2);
        assertEquals(2, r.cuotas().size());
        assertEquals(0, new BigDecimal("17.50").compareTo(r.cuotas().get(1).monto()));
    }

    @Test
    @DisplayName("Pago rechazado: queda registrado como RECHAZADO y sin cuotas")
    void pagoRechazado() {
        ResultadoPago r = servicio.procesar(compraRechazada(), new BigDecimal("85.00"), "CUOTAS", 3);
        assertEquals("RECHAZADO", r.estado());
        assertTrue(r.cuotas().isEmpty());
    }

    @Test
    @DisplayName("La misma compra cobrada dos veces genera un solo pago (idempotencia)")
    void mismaCompraDosVeces() {
        UUID tx = compraAprobada();
        servicio.procesar(tx, new BigDecimal("85.00"), "CUOTAS", 3);
        ResultadoPago repetido = servicio.procesar(tx, new BigDecimal("85.00"), "CUOTAS", 3);
        assertEquals("ya procesado", repetido.motivo());
        assertEquals(1, pagosDe(tx));
        assertEquals(3, cuotasDe(tx), "no se duplican las cuotas");
    }

    @Test
    @DisplayName("60 envíos simultáneos de la misma compra generan un solo pago y 3 cuotas")
    void mismaCompraEnParalelo() throws Exception {
        UUID tx = compraAprobada();
        ExecutorService pool = Executors.newFixedThreadPool(60);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<ResultadoPago>> tareas = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            tareas.add(pool.submit(() -> {
                salida.await();
                return servicio.procesar(tx, new BigDecimal("85.00"), "CUOTAS", 3);
            }));
        }
        salida.countDown();
        for (Future<ResultadoPago> t : tareas) assertEquals("APROBADO", t.get(60, TimeUnit.SECONDS).estado());
        pool.shutdown();
        assertEquals(1, pagosDe(tx));
        assertEquals(3, cuotasDe(tx));
    }

    @Test
    @DisplayName("El simulador rechaza alrededor del 10 % de 10 000 compras")
    void proporcionDeRechazos() {
        int rechazados = 0;
        for (int i = 0; i < 10_000; i++) if (!simulador.aprueba(UUID.randomUUID())) rechazados++;
        assertTrue(rechazados > 900 && rechazados < 1100, "rechazados: " + rechazados);
    }

    @Test
    @DisplayName("Datos incoherentes (contado en 3 cuotas) se rechazan sin guardar nada")
    void datosIncoherentes() {
        UUID tx = compraAprobada();
        assertThrows(IllegalArgumentException.class,
                () -> servicio.procesar(tx, new BigDecimal("60.00"), "CONTADO", 3));
        assertEquals(0, pagosDe(tx));
    }

    // --- ayudas: generan compras que el simulador aprueba o rechaza ---
    private UUID compraAprobada() {
        UUID tx;
        do { tx = UUID.randomUUID(); } while (!simulador.aprueba(tx));
        compras.add(tx);
        return tx;
    }

    private UUID compraRechazada() {
        UUID tx;
        do { tx = UUID.randomUUID(); } while (simulador.aprueba(tx));
        compras.add(tx);
        return tx;
    }

    private int pagosDe(UUID tx) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM cobranza.pago WHERE transaction_id = ?", Integer.class, tx);
    }

    private int cuotasDe(UUID tx) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM cobranza.cuota c JOIN cobranza.pago p ON p.pago_id = c.pago_id WHERE p.transaction_id = ?", Integer.class, tx);
    }
}
