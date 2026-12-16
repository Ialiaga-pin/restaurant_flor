package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.OrdenService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/camarero")
public class OrdenCamareroController {
    private final UsuarioRepository usuarios;
    private final OrdenService servicio;

    public OrdenCamareroController(UsuarioRepository usuarios, OrdenService servicio) {
        this.usuarios = usuarios; this.servicio = servicio;
    }

    private Usuario actual(Authentication a) { return usuarios.findByUsername(a.getName()).orElseThrow(); }
    private boolean esMod(Authentication a) {
        return a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_MOD"));
    }

    @GetMapping("/ordenes/{id}")
    public String ver(@PathVariable Long id, Model model, Authentication auth) {
        model.addAttribute("orden", servicio.vistaOrden(id));
        model.addAttribute("catalogo", servicio.catalogo());
        model.addAttribute("usuario", actual(auth));
        model.addAttribute("esMod", esMod(auth));
        return "orden";
    }

    @PostMapping("/ordenes/{id}/items")
    public ResponseEntity<Void> agregar(@PathVariable Long id, @RequestParam Long varianteId,
                                        @RequestParam int cantidad, Authentication auth) {
        servicio.agregarItem(id, varianteId, cantidad, actual(auth), esMod(auth));
        return ResponseEntity.ok().build();
    }
}
