package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    Optional<Producto> findByNombre(String nombre);
    Optional<Producto> findByNombreIgnoreCase(String nombre);
    List<Producto> findAllByOrderByNombreAsc();
}
