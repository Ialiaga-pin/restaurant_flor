package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.SolicitudService;
import cl.mayor.artifact.pos.web.dto.SolicitudVista;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/mod/solicitudes")
public class ModSolicitudesController {
    private final UsuarioRepository usuarios;
    private final SolicitudService servicio;

    public ModSolicitudesController(UsuarioRepository usuarios, SolicitudService servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    private Usuario mod(Authentication auth) {
        return usuarios.findByUsername(auth.getName()).orElseThrow();
    }

    @GetMapping("/pendientes")
    public List<SolicitudVista> pendientes() {
        return servicio.pendientes();
    }

    @PostMapping("/{id}/aprobar")
    public ResponseEntity<Void> aprobar(@PathVariable Long id, Authentication auth) {
        servicio.resolver(id, mod(auth), true);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/rechazar")
    public ResponseEntity<Void> rechazar(@PathVariable Long id, Authentication auth) {
        servicio.resolver(id, mod(auth), false);
        return ResponseEntity.ok().build();
    }
}
