package ec.espe.textiles.orquestador;

import ec.espe.textiles.orquestador.dto.SolicitudSaga;
import ec.espe.textiles.orquestador.mensajeria.Mensajeria;
import ec.espe.textiles.orquestador.modelo.Transaccion;
import ec.espe.textiles.orquestador.servicio.SagaService;
import ec.espe.textiles.orquestador.servicio.Vigilante;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Pruebas de la Saga (T23). Usan la base de datos de Docker (puerto 5433).
// La mensajería se reemplaza por una de prueba: así se comprueba qué orden envía
// el orquestador en cada paso sin necesitar los otros servicios encendidos.
@SpringBootTest
class SagaServiceTest {

    @Autowired SagaService saga;
    @Autowired Vigilante vigilante;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean Mensajeria mensajeria;

    private final List<UUID> compras = new CopyOnWriteArrayList<>();

    @AfterEach
    void limpiar() {
        for (UUID tx : compras) jdbc.update("DELETE FROM saga.transaccion WHERE transaction_id = ?", tx);
    }

    @Test
    @DisplayName("Iniciar: la compra queda PENDIENTE y se pide la reserva")
    void iniciar() {
        UUID tx = nuevaCompra();
        assertEquals("PENDIENTE", t(tx).getEstado());
        verify(mensajeria).reservarInventario(tx, "COB-02", 2);
    }

    @Test
    @DisplayName("Camino feliz: reserva y pago aprobado terminan en COMPLETADO con su latencia")
    void caminoFeliz() {
        UUID tx = nuevaCompra();
        saga.alReservar(tx, true);
        verify(mensajeria).procesarPago(eq(tx), argThat(m -> m.compareTo(new BigDecimal("170.00")) == 0), eq("CUOTAS"), eq(3));
        saga.alCobrar(tx, true);
        Transaccion fin = t(tx);
        assertEquals("COMPLETADO", fin.getEstado());
        assertNotNull(fin.getFinMs());
        assertTrue(fin.getLatenciaMs() >= 0);
        verify(mensajeria).cerrarPedido(tx, "COMPLETADO");
    }

    @Test
    @DisplayName("Sin stock: la compra termina RECHAZADO y no se cobra")
    void sinStock() {
        UUID tx = nuevaCompra();
        saga.alReservar(tx, false);
        assertEquals("RECHAZADO", t(tx).getEstado());
        verify(mensajeria, never()).procesarPago(any(), any(), any(), anyInt());
        verify(mensajeria).cerrarPedido(tx, "RECHAZADO");
    }

    @Test
    @DisplayName("Pago rechazado: se devuelve el stock (compensación) y termina CANCELADO")
    void compensacion() {
        UUID tx = nuevaCompra();
        saga.alReservar(tx, true);
        saga.alCobrar(tx, false);
        verify(mensajeria).liberarInventario(tx);
        assertEquals("LIBERAR_INVENTARIO", t(tx).getPasoActual());
        saga.alLiberar(tx);
        assertEquals("CANCELADO", t(tx).getEstado());
        verify(mensajeria).cerrarPedido(tx, "CANCELADO");
    }

    @Test
    @DisplayName("Una respuesta repetida no hace avanzar dos veces la Saga")
    void respuestaRepetida() {
        UUID tx = nuevaCompra();
        saga.alReservar(tx, true);
        saga.alReservar(tx, true);
        saga.alCobrar(tx, true);
        saga.alCobrar(tx, true);
        verify(mensajeria, times(1)).procesarPago(eq(tx), any(), any(), anyInt());
        verify(mensajeria, times(1)).cerrarPedido(tx, "COMPLETADO");
    }

    @Test
    @DisplayName("La misma compra iniciada dos veces se procesa una sola vez")
    void inicioRepetido() {
        UUID tx = nuevaCompra();
        saga.iniciar(solicitud(tx, System.currentTimeMillis()));
        verify(mensajeria, times(1)).reservarInventario(eq(tx), any(), anyInt());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM saga.transaccion WHERE transaction_id = ?", Integer.class, tx));
    }

    @Test
    @DisplayName("Una compra que supera el tiempo máximo termina FALLIDO y se devuelve su reserva")
    void tiempoExcedido() {
        UUID tx = nuevaCompra();
        saga.alReservar(tx, true);                                          // quedó esperando el pago
        jdbc.update("UPDATE saga.transaccion SET inicio_ms = inicio_ms - 60000 WHERE transaction_id = ?", tx); // como si hubiera empezado hace 1 minuto
        vigilante.revisar();
        Transaccion fin = t(tx);
        assertEquals("FALLIDO", fin.getEstado());
        assertEquals("TIEMPO_EXCEDIDO", fin.getTipoError());
        verify(mensajeria).liberarInventario(tx);
        verify(mensajeria).cerrarPedido(tx, "FALLIDO");
    }

    // --- ayudas: una compra de 2 cobertores de 2 plazas a cuotas (170.00 en 3 cuotas) ---
    private UUID nuevaCompra() {
        UUID tx = UUID.randomUUID();
        compras.add(tx);
        saga.iniciar(solicitud(tx, System.currentTimeMillis()));
        return tx;
    }

    private SolicitudSaga solicitud(UUID tx, long inicioMs) {
        return new SolicitudSaga(tx, UUID.randomUUID(), "COB-02", 2, new BigDecimal("170.00"), "CUOTAS", 3, inicioMs);
    }

    private Transaccion t(UUID tx) {
        return saga.consultar(tx).orElseThrow();
    }
}
