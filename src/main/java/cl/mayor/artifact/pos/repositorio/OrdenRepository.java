package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.Orden;
import cl.mayor.artifact.pos.dominio.OrdenEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.List;

public interface OrdenRepository extends JpaRepository<Orden, Long> {
    boolean existsByCamarero_IdAndEstado(Long usuarioId, OrdenEstado estado);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Orden o SET o.camarero = null WHERE o.camarero.id = :usuarioId")
    int quitarCamareroHistorico(@Param("usuarioId") Long usuarioId);

    @EntityGraph(attributePaths = "camarero")
    Optional<Orden> findByMesaIdAndEstado(Long mesaId, OrdenEstado estado);
    List<Orden> findByEstado(OrdenEstado estado);

    long countByEstado(OrdenEstado estado);

    long countByEstadoAndFechaCreacionGreaterThanEqualAndFechaCreacionLessThan(
            OrdenEstado estado, OffsetDateTime desde, OffsetDateTime hasta);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "DELETE FROM ordenes WHERE fecha_creacion < :hasta " +
            "AND estado IN ('FINALIZADA','ANULADA')", nativeQuery = true)
    int purgarOrdenes(@Param("hasta") OffsetDateTime hasta);
}
