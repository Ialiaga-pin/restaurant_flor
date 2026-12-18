package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.DetalleOrden;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.time.OffsetDateTime;
import jakarta.persistence.LockModeType;

public interface DetalleOrdenRepository extends JpaRepository<DetalleOrden, Long> {
    boolean existsByVarianteId(Long varianteId);

    List<DetalleOrden> findByOrdenIdOrderByIdAsc(Long ordenId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DetalleOrden d WHERE d.id = :id")
    Optional<DetalleOrden> findByIdForUpdate(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DetalleOrden> findByOrdenIdAndVarianteId(Long ordenId, Long varianteId);

    @Query("SELECT COALESCE(SUM(d.subtotal), 0) FROM DetalleOrden d WHERE d.orden.id = :ordenId")
    BigDecimal totalDe(@Param("ordenId") Long ordenId);

    @Query("SELECT d.variante.codigo, d.variante.nombreVariante, SUM(d.cantidad), SUM(d.subtotal) " +
            "FROM DetalleOrden d WHERE d.orden.estado = cl.mayor.artifact.pos.dominio.OrdenEstado.FINALIZADA " +
            "AND d.orden.fechaCreacion >= :desde AND d.orden.fechaCreacion < :hasta " +
            "GROUP BY d.variante.codigo, d.variante.nombreVariante ORDER BY d.variante.codigo")
    List<Object[]> agregadoDelDia(@Param("desde") OffsetDateTime desde, @Param("hasta") OffsetDateTime hasta);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "DELETE FROM detalle_orden WHERE orden_id IN (SELECT id FROM ordenes " +
            "WHERE fecha_creacion < :hasta AND estado IN ('FINALIZADA','ANULADA'))", nativeQuery = true)
    int purgarDetalles(@Param("hasta") OffsetDateTime hasta);
}
