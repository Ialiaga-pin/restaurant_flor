package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.dominio.MesaEstado;
import cl.mayor.artifact.pos.dominio.OrdenEstado;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.repositorio.OrdenRepository;
import cl.mayor.artifact.pos.repositorio.CierreDiaRepository;
import cl.mayor.artifact.pos.repositorio.SolicitudCambioPrecioRepository;
import cl.mayor.artifact.pos.repositorio.MesaRepository;
import cl.mayor.artifact.pos.web.dto.UsuarioVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class UsuarioAdminService {
    private static final Logger log = LoggerFactory.getLogger(UsuarioAdminService.class);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd-MM HH:mm")
            .withZone(ZoneId.of("America/Santiago"));
    private static final int MAX_BCRYPT_BYTES = 72;

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final OrdenRepository ordenes;
    private final CierreDiaRepository cierres;
    private final SolicitudCambioPrecioRepository solicitudes;
    private final MesaRepository mesas;

    public UsuarioAdminService(UsuarioRepository repo, PasswordEncoder encoder, OrdenRepository ordenes,
                               CierreDiaRepository cierres, SolicitudCambioPrecioRepository solicitudes,
                               MesaRepository mesas) {
        this.repo = repo;
        this.encoder = encoder;
        this.ordenes = ordenes;
        this.cierres = cierres;
        this.solicitudes = solicitudes;
        this.mesas = mesas;
    }

    @Transactional(readOnly = true)
    public List<UsuarioVista> vista() {
        List<UsuarioVista> out = new ArrayList<>();
        for (Usuario usuario : repo.findAllByOrderByUsernameAsc()) {
            String hash = usuario.getPasswordHash();
            String huella = hash == null ? "?" : hash.substring(0, Math.min(12, hash.length())) + "…";
            out.add(new UsuarioVista(usuario.getId(), usuario.getUsername(), usuario.getRol(),
                    Boolean.TRUE.equals(usuario.getActivo()),
                    usuario.getUltimoAcceso() != null ? FORMATO.format(usuario.getUltimoAcceso()) : "nunca",
                    huella));
        }
        return out;
    }

    @Transactional
    public void crear(String username, String password, String rol) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("El usuario es obligatorio");
        }
        String normalizado = username.trim().toLowerCase(Locale.ROOT);
        if (normalizado.length() < 3) {
            throw new IllegalArgumentException("El usuario debe tener al menos 3 caracteres");
        }
        if (normalizado.length() > 50) {
            throw new IllegalArgumentException("El usuario no puede superar 50 caracteres");
        }
        if (repo.findByUsernameIgnoreCase(normalizado).isPresent()) {
            throw new IllegalStateException("El usuario ya existe");
        }
        validarClave(password);
        if (!"CAMARERO".equals(rol) && !"MOD".equals(rol)) {
            throw new IllegalArgumentException("Rol inválido");
        }

        Usuario nuevo = new Usuario();
        nuevo.setUsername(normalizado);
        nuevo.setPasswordHash(encoder.encode(password));
        nuevo.setRol(rol);
        nuevo.setActivo(true);
        nuevo.setCambioCredencialesPendiente(true);
        nuevo.setFechaCreacion(OffsetDateTime.now());
        repo.save(nuevo);
        log.info("[USUARIOS] crear user={} rol={}", normalizado, rol);
    }

    @Transactional
    public void reset(Long id, String password) {
        validarClave(password);
        Usuario usuario = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario inexistente"));
        usuario.setPasswordHash(encoder.encode(password));
        usuario.setCambioCredencialesPendiente(true);
        repo.save(usuario);
        log.info("[USUARIOS] reset clave user={}", usuario.getUsername());
    }

    @Transactional
    public void renombrar(Long id, String nuevo, Long modId) {
        if (nuevo == null || nuevo.isBlank()) {
            throw new IllegalArgumentException("El usuario es obligatorio");
        }
        String normalizado = nuevo.trim().toLowerCase(Locale.ROOT);
        if (normalizado.length() < 3) {
            throw new IllegalArgumentException("El usuario debe tener al menos 3 caracteres");
        }
        if (normalizado.length() > 50) {
            throw new IllegalArgumentException("El usuario no puede superar 50 caracteres");
        }
        Usuario actual = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario inexistente"));
        if (actual.getId().equals(modId)) {
            throw new IllegalStateException("No puedes renombrar la cuenta MOD que estás usando");
        }
        repo.findByUsernameIgnoreCase(normalizado).ifPresent(existente -> {
            if (!existente.getId().equals(id)) {
                throw new IllegalStateException("El usuario ya existe");
            }
        });
        String anterior = actual.getUsername();
        actual.setUsername(normalizado);
        repo.save(actual);
        log.info("[USUARIOS] renombrar {} -> {}", anterior, normalizado);
    }

    @Transactional
    public void toggle(Long id, Long modId) {
        Usuario usuario = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario inexistente"));
        if (usuario.getId().equals(modId)) {
            throw new IllegalStateException("No puedes desactivarte a ti mismo");
        }
        usuario.setActivo(!Boolean.TRUE.equals(usuario.getActivo()));
        repo.save(usuario);
        log.info("[USUARIOS] toggle user={} activo={}", usuario.getUsername(), usuario.getActivo());
    }

    @Transactional
    public boolean eliminar(Long id, Long modId) {
        Usuario usuario = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario inexistente"));
        if (mesas.existsByCamareroAsignado_IdAndEstadoNot(id, MesaEstado.LIBRE)
                || ordenes.existsByCamarero_IdAndEstado(id, OrdenEstado.ABIERTA)) {
            throw new IllegalStateException(
                    "No se puede eliminar esta cuenta mientras tenga una mesa u orden activa. Libera la mesa y vuelve a intentarlo.");
        }
        ordenes.quitarCamareroHistorico(id);
        cierres.quitarModHistorico(id);
        solicitudes.quitarSolicitanteHistorico(id);
        solicitudes.quitarResolutorHistorico(id);
        mesas.liberarAsignacionesUsuario(id);
        repo.delete(usuario);
        log.info("[USUARIOS] eliminar user={} id={}", usuario.getUsername(), id);
        return usuario.getId().equals(modId);
    }

    private void validarClave(String password) {
        if (password == null || password.codePointCount(0, password.length()) < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
        }
        boolean mayuscula = password.codePoints().anyMatch(Character::isUpperCase);
        boolean numero = password.codePoints().anyMatch(Character::isDigit);
        boolean especial = password.codePoints().anyMatch(cp -> !Character.isLetterOrDigit(cp));
        if (!mayuscula || !numero || !especial) {
            throw new IllegalArgumentException(
                    "La contraseña debe incluir al menos una mayúscula, un número y un carácter especial");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
            throw new IllegalArgumentException("La contraseña no puede superar 72 bytes UTF-8");
        }
    }
}
