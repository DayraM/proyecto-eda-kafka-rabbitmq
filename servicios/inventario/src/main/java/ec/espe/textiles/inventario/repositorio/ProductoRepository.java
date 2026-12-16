package ec.espe.textiles.inventario.repositorio;

import ec.espe.textiles.inventario.modelo.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Spring escribe solo el código para leer y guardar productos
public interface ProductoRepository extends JpaRepository<Producto, String> {

    // Control de concurrencia: revisa y descuenta en UNA sola instrucción.
    // PostgreSQL bloquea la fila mientras la cambia; si otra compra llega al mismo
    // tiempo, espera su turno y vuelve a revisar "stock_actual >= cantidad"
    // con el valor ya actualizado. Devuelve 1 si descontó y 0 si no alcanzaba.
    @Modifying
    @Query(value = """
            UPDATE inventario.producto
               SET stock_actual = stock_actual - :cantidad,
                   version = version + 1
             WHERE producto_id = :productoId
               AND stock_actual >= :cantidad
            """, nativeQuery = true)
    int descontarStock(@Param("productoId") String productoId, @Param("cantidad") int cantidad);

    // Compensación: devuelve las unidades de una reserva liberada
    @Modifying
    @Query(value = """
            UPDATE inventario.producto
               SET stock_actual = stock_actual + :cantidad,
                   version = version + 1
             WHERE producto_id = :productoId
            """, nativeQuery = true)
    int devolverStock(@Param("productoId") String productoId, @Param("cantidad") int cantidad);
}
