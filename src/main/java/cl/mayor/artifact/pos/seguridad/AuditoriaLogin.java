package cl.mayor.artifact.pos.seguridad;

import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class AuditoriaLogin implements ApplicationListener<AuthenticationSuccessEvent> {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaLogin.class);
    private final UsuarioRepository usuarios;

    public AuditoriaLogin(UsuarioRepository usuarios) { this.usuarios = usuarios; }

    @Override
    public void onApplicationEvent(AuthenticationSuccessEvent event) {
        String username = event.getAuthentication().getName();
        usuarios.findByUsername(username).ifPresent(u -> {
            u.setUltimoAcceso(OffsetDateTime.now());
            usuarios.save(u);
        });
        log.info("[AUTH] login exitoso user={}", username);
    }
}