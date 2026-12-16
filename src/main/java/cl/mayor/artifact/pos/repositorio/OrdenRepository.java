package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.Orden;
import cl.mayor.artifact.pos.dominio.OrdenEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;
import java.util.List;

public interface OrdenRepository extends JpaRepository<Orden, Long> {
    @EntityGraph(attributePaths = "camarero")
    Optional<Orden> findByMesaIdAndEstado(Long mesaId, OrdenEstado estado);
    List<Orden> findByEstado(OrdenEstado estado);
}
