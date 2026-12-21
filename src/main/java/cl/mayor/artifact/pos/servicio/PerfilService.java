package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class PerfilService {
    private static final int MAX_BCRYPT_BYTES = 72;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public PerfilService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public Usuario actual(String username) {
        return usuarios.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la cuenta"));
    }

    @Transactional
    public Usuario cambiarCredenciales(String usernameActual, String usuarioNuevo, String claveActual,
                                       String claveNueva, String confirmarClave) {
        Usuario usuario = usuarios.findByUsernameIgnoreCase(usernameActual)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la cuenta"));
        if (claveActual == null || !encoder.matches(claveActual, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta");
        }
        if (usuarioNuevo == null || usuarioNuevo.isBlank()) {
            throw new IllegalArgumentException("El nuevo usuario es obligatorio");
        }
        String normalizado = usuarioNuevo.trim().toLowerCase(Locale.ROOT);
        if (normalizado.length() < 3 || normalizado.length() > 50) {
            throw new IllegalArgumentException("El usuario debe tener entre 3 y 50 caracteres");
        }
        usuarios.findByUsernameIgnoreCase(normalizado).ifPresent(existente -> {
            if (!existente.getId().equals(usuario.getId())) {
                throw new IllegalStateException("Ese nombre de usuario ya está en uso");
            }
        });
        validarClave(claveNueva);
        if (!claveNueva.equals(confirmarClave)) {
            throw new IllegalArgumentException("Las contraseñas nuevas no coinciden");
        }
        if (encoder.matches(claveNueva, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("Elige una contraseña distinta a la actual");
        }

        usuario.setUsername(normalizado);
        usuario.setPasswordHash(encoder.encode(claveNueva));
        usuario.setCambioCredencialesPendiente(false);
        return usuarios.save(usuario);
    }

    private void validarClave(String clave) {
        if (clave == null || clave.codePointCount(0, clave.length()) < 8) {
            throw new IllegalArgumentException("La contraseña nueva debe tener al menos 8 caracteres");
        }
        boolean mayuscula = clave.codePoints().anyMatch(Character::isUpperCase);
        boolean numero = clave.codePoints().anyMatch(Character::isDigit);
        boolean especial = clave.codePoints().anyMatch(cp -> !Character.isLetterOrDigit(cp));
        if (!mayuscula || !numero || !especial) {
            throw new IllegalArgumentException(
                    "La contraseña debe incluir al menos una mayúscula, un número y un carácter especial");
        }
        if (clave.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
            throw new IllegalArgumentException("La contraseña nueva no puede superar 72 bytes UTF-8");
        }
    }
}
