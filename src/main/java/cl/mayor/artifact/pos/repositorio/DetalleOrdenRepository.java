package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.DetalleOrden;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface DetalleOrdenRepository extends JpaRepository<DetalleOrden, Long> {
    List<DetalleOrden> findByOrdenIdOrderByIdAsc(Long ordenId);

    @Query("SELECT COALESCE(SUM(d.subtotal), 0) FROM DetalleOrden d WHERE d.orden.id = :ordenId")
    BigDecimal totalDe(@Param("ordenId") Long ordenId);
}
