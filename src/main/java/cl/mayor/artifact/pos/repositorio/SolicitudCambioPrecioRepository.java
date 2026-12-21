package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.SolicitudCambioPrecio;
import cl.mayor.artifact.pos.dominio.SolicitudEstado;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface SolicitudCambioPrecioRepository extends JpaRepository<SolicitudCambioPrecio, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE SolicitudCambioPrecio s SET s.solicitadaPor = null WHERE s.solicitadaPor.id = :usuarioId")
    int quitarSolicitanteHistorico(@Param("usuarioId") Long usuarioId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE SolicitudCambioPrecio s SET s.resueltaPor = null WHERE s.resueltaPor.id = :usuarioId")
    int quitarResolutorHistorico(@Param("usuarioId") Long usuarioId);

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM SolicitudCambioPrecio s WHERE s.detalle.variante.id = :id")
    boolean existePorVariante(@Param("id") Long id);

    List<SolicitudCambioPrecio> findByEstadoOrderByFechaSolicitudAsc(SolicitudEstado estado);
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END " +
            "FROM SolicitudCambioPrecio s WHERE s.detalle.id = :detalleId AND s.estado = :estado")
    boolean existePorDetalleYEstado(@Param("detalleId") Long detalleId,
                                    @Param("estado") SolicitudEstado estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SolicitudCambioPrecio s WHERE s.id = :id")
    Optional<SolicitudCambioPrecio> findByIdForUpdate(@Param("id") Long id);
}
