package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.dominio.Orden;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.MesaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@Controller
@RequestMapping("/camarero")
public class MesasCamareroController {
    private final UsuarioRepository usuarios;
    private final MesaService servicio;

    public MesasCamareroController(UsuarioRepository usuarios, MesaService servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    private Usuario usuarioActual(Authentication auth) {
        return usuarios.findByUsername(auth.getName()).orElseThrow();
    }

    private boolean esMod(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MOD"));
    }

    @GetMapping("/mesas")
    public String grid(Model model, Authentication auth) {
        Usuario u = usuarioActual(auth);
        model.addAttribute("mesas", servicio.vistaMesas(u.getId()));
        model.addAttribute("usuario", u);
        model.addAttribute("esMod", esMod(auth));
        return "mesas";
    }

    @PostMapping("/mesas/{id}/ocupar")
    public ResponseEntity<Map<String, Long>> ocupar(@PathVariable Long id, Authentication auth) {
        Orden orden = servicio.ocupar(id, usuarioActual(auth));
        return ResponseEntity.ok(Map.of("ordenId", orden.getId()));
    }

    @PostMapping("/ordenes/{id}/finalizar")
    public ResponseEntity<Void> finalizar(@PathVariable Long id, Authentication auth) {
        servicio.finalizar(id, usuarioActual(auth), esMod(auth));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/ordenes/{id}/anular")
    public ResponseEntity<Void> anular(@PathVariable Long id, Authentication auth) {
        if (!esMod(auth)) throw new AccessDeniedException("Solo MOD puede anular órdenes");
        servicio.anular(id);
        return ResponseEntity.ok().build();
    }
}
