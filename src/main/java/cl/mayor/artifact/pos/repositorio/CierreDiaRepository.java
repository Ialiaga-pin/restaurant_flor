package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.CierreDia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Optional;

public interface CierreDiaRepository extends JpaRepository<CierreDia, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CierreDia c SET c.cerradoPor = null WHERE c.cerradoPor.id = :usuarioId")
    int quitarModHistorico(@Param("usuarioId") Long usuarioId);

    boolean existsByFecha(LocalDate fecha);
    Optional<CierreDia> findByFecha(LocalDate fecha);
}
