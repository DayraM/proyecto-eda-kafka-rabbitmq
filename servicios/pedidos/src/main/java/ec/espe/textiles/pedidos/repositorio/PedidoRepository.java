package ec.espe.textiles.pedidos.repositorio;

import ec.espe.textiles.pedidos.modelo.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    Optional<Pedido> findByTransactionId(UUID transactionId);

    // Cierra el pedido solo si todavía está PENDIENTE.
    // Devuelve 1 la primera vez y 0 si ya tenía un estado final:
    // así un mensaje repetido o tardío no cambia un pedido ya cerrado.
    @Transactional
    @Modifying
    @Query(value = """
            UPDATE pedidos.pedido
               SET estado = :estado
             WHERE transaction_id = :transactionId
               AND estado = 'PENDIENTE'
            """, nativeQuery = true)
    int cerrar(@Param("transactionId") UUID transactionId, @Param("estado") String estado);
}
