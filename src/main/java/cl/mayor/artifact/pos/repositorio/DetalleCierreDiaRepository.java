package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.DetalleCierreDia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DetalleCierreDiaRepository extends JpaRepository<DetalleCierreDia, Long> {
    boolean existsByVarianteId(Long varianteId);

    List<DetalleCierreDia> findByCierreIdOrderByIdAsc(Long cierreId);
}
