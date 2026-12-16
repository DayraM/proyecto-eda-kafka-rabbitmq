package ec.espe.textiles.cobranza.repositorio;

import ec.espe.textiles.cobranza.modelo.Cuota;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CuotaRepository extends JpaRepository<Cuota, UUID> {

    List<Cuota> findByPagoIdOrderByNumero(UUID pagoId);
}
