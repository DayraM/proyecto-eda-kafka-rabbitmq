package ec.espe.textiles.pedidos.servicio;

import ec.espe.textiles.pedidos.dto.ProductoCatalogo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

// Copia en memoria del catálogo de Inventario (precios y cuotas).
// Cada servicio usa solo su propio esquema, así que Pedidos no lee la tabla de
// Inventario: le pide el catálogo por HTTP UNA vez y lo guarda. Los precios no
// cambian durante una corrida, por eso no hace falta consultarlos en cada compra
// (lo que agregaría tiempo a la latencia que se mide).
@Component
public class Catalogo {

    private static final Logger log = LoggerFactory.getLogger(Catalogo.class);

    private final RestClient inventario;
    private volatile Map<String, ProductoCatalogo> productos = Map.of();

    public Catalogo(@Value("${inventario.url}") String inventarioUrl) {
        this.inventario = RestClient.create(inventarioUrl);
    }

    // Al arrancar intenta cargar el catálogo. Si Inventario todavía no está
    // encendido, no pasa nada: se cargará con la primera compra.
    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        try {
            cargar();
        } catch (IllegalStateException e) {
            log.warn("Catálogo no cargado al arrancar ({}); se cargará con la primera compra", e.getMessage());
        }
    }

    public Optional<ProductoCatalogo> buscar(String productoId) {
        if (productos.isEmpty()) {
            cargar();
        }
        return Optional.ofNullable(productos.get(productoId));
    }

    public synchronized void cargar() {
        if (!productos.isEmpty()) return;
        try {
            ProductoCatalogo[] lista = inventario.get().uri("/productos").retrieve().body(ProductoCatalogo[].class);
            productos = Arrays.stream(lista).collect(Collectors.toMap(ProductoCatalogo::productoId, Function.identity()));
            log.info("Catálogo cargado desde Inventario: {} productos", productos.size());
        } catch (RestClientException e) {
            throw new IllegalStateException("Inventario no responde en este momento");
        }
    }
}
