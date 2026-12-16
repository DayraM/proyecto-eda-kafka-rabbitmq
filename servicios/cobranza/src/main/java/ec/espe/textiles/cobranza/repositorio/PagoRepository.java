package ec.espe.textiles.cobranza.repositorio;

import ec.espe.textiles.cobranza.modelo.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PagoRepository extends JpaRepository<Pago, UUID> {

    Optional<Pago> findByTransactionId(UUID transactionId);
}
