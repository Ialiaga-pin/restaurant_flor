package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.Mesa;
import cl.mayor.artifact.pos.dominio.MesaEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.OffsetDateTime;
import java.util.List;

public interface MesaRepository extends JpaRepository<Mesa, Long> {
    List<Mesa> findAllByOrderByNumeroAsc();

    boolean existsByCamareroAsignado_IdAndEstadoNot(Long usuarioId, MesaEstado estado);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE mesas SET estado='LIBRE', locked_by_usuario_id=NULL, locked_desde=NULL WHERE locked_by_usuario_id=:uid", nativeQuery = true)
    int liberarAsignacionesUsuario(@Param("uid") Long usuarioId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE mesas SET estado='OCUPADA', locked_by_usuario_id=:uid, locked_desde=:desde WHERE id=:id AND estado='LIBRE'", nativeQuery = true)
    int marcarOcupada(@Param("id") Long id, @Param("uid") Long uid, @Param("desde") OffsetDateTime desde);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE mesas SET estado='LIBRE', locked_by_usuario_id=NULL, locked_desde=NULL WHERE id=:id", nativeQuery = true)
    int liberar(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE mesas SET estado='LIBRE', locked_by_usuario_id=NULL, locked_desde=NULL " +
            "WHERE estado <> 'LIBRE'", nativeQuery = true)
    int liberarTodas();

}
