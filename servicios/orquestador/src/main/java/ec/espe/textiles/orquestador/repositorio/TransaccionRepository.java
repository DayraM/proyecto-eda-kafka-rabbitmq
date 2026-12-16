package ec.espe.textiles.orquestador.repositorio;

import ec.espe.textiles.orquestador.modelo.Transaccion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

// Cada cambio de paso solo ocurre si la compra está en el estado y paso esperados.
// Devuelven 1 si se hizo el cambio y 0 si no: así una respuesta repetida o tardía
// no hace avanzar dos veces la Saga (idempotencia, regla de negocio 2).
public interface TransaccionRepository extends JpaRepository<Transaccion, UUID> {

    @Transactional
    @Modifying
    @Query(value = """
            UPDATE saga.transaccion
               SET estado = :aEstado, paso_actual = :aPaso
             WHERE transaction_id = :tx AND estado = :deEstado AND paso_actual = :dePaso AND fin_ms IS NULL
            """, nativeQuery = true)
    int avanzar(@Param("tx") UUID tx, @Param("deEstado") String deEstado, @Param("dePaso") String dePaso,
                @Param("aEstado") String aEstado, @Param("aPaso") String aPaso);

    @Transactional
    @Modifying
    @Query(value = """
            UPDATE saga.transaccion
               SET estado = :aEstado, paso_actual = 'FIN', fin_ms = :finMs
             WHERE transaction_id = :tx AND estado = :deEstado AND paso_actual = :dePaso AND fin_ms IS NULL
            """, nativeQuery = true)
    int terminar(@Param("tx") UUID tx, @Param("deEstado") String deEstado, @Param("dePaso") String dePaso,
                 @Param("aEstado") String aEstado, @Param("finMs") long finMs);

    // Error técnico: cierra la compra como FALLIDO desde cualquier paso, si aún no terminó
    @Transactional
    @Modifying
    @Query(value = """
            UPDATE saga.transaccion
               SET estado = 'FALLIDO', paso_actual = 'FIN', fin_ms = :finMs, tipo_error = :tipoError
             WHERE transaction_id = :tx AND fin_ms IS NULL
            """, nativeQuery = true)
    int fallar(@Param("tx") UUID tx, @Param("finMs") long finMs, @Param("tipoError") String tipoError);

    // Compras sin terminar que empezaron antes del límite (para la regla del tiempo máximo)
    @Query(value = "SELECT transaction_id FROM saga.transaccion WHERE fin_ms IS NULL AND inicio_ms < :limiteMs",
           nativeQuery = true)
    List<UUID> vencidas(@Param("limiteMs") long limiteMs);
}
