package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.DetalleOrden;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface DetalleOrdenRepository extends JpaRepository<DetalleOrden, Long> {
    List<DetalleOrden> findByOrdenIdOrderByIdAsc(Long ordenId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DetalleOrden> findByOrdenIdAndVarianteId(Long ordenId, Long varianteId);

    @Query("SELECT COALESCE(SUM(d.subtotal), 0) FROM DetalleOrden d WHERE d.orden.id = :ordenId")
    BigDecimal totalDe(@Param("ordenId") Long ordenId);
}
