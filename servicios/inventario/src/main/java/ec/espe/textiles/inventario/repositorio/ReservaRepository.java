package ec.espe.textiles.inventario.repositorio;

import ec.espe.textiles.inventario.modelo.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface ReservaRepository extends JpaRepository<Reserva, UUID> {

    Optional<Reserva> findByTransactionId(UUID transactionId);

    // Pasa la reserva a LIBERADA solo si todavía estaba RESERVADA.
    // Devuelve 1 la primera vez y 0 si ya estaba liberada: así la devolución
    // del stock ocurre una sola vez aunque el mensaje llegue repetido.
    @Modifying
    @Query(value = """
            UPDATE inventario.reserva
               SET estado = 'LIBERADA'
             WHERE transaction_id = :transactionId
               AND estado = 'RESERVADA'
            """, nativeQuery = true)
    int marcarLiberada(@Param("transactionId") UUID transactionId);
}
