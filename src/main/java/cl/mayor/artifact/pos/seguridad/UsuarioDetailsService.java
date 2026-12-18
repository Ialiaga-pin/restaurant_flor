package cl.mayor.artifact.pos.seguridad;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository repo;

    public UsuarioDetailsService(UsuarioRepository repo) {
        this.repo = repo;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario u = repo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario inexistente"));

        if (!Boolean.TRUE.equals(u.getActivo())) {
            throw new UsernameNotFoundException("Usuario inexistente");
        }

        return User.withUsername(u.getUsername())
                .password(u.getPasswordHash())          // hash BCrypt tal cual viene de la BD
                .authorities("ROLE_" + u.getRol())      // MOD -> ROLE_MOD (convención hasRole)
                .build();
    }
}
