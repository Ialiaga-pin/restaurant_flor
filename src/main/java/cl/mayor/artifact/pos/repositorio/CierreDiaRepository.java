package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.CierreDia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface CierreDiaRepository extends JpaRepository<CierreDia, Long> {
    boolean existsByFecha(LocalDate fecha);
    Optional<CierreDia> findByFecha(LocalDate fecha);
}
