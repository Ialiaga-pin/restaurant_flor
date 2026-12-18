package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsername(String username);
    Optional<Usuario> findByUsernameIgnoreCase(String username);
    List<Usuario> findAllByOrderByUsernameAsc();
}
