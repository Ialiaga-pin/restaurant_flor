package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.MesaService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MOD"));
    }

    @GetMapping("/mesas")
    public String grid(Model model, Authentication auth) {
        Usuario u = usuarioActual(auth);
        model.addAttribute("mesas", servicio.vistaMesas(u.getId()));  // datos planos
        model.addAttribute("usuario", u);
        model.addAttribute("esMod", esMod(auth));
        return "mesas";
    }

    @PostMapping("/mesas/{id}/ocupar")
    public String ocupar(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        try {
            servicio.ocupar(id, usuarioActual(auth));
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/camarero/mesas";
    }

    @PostMapping("/ordenes/{id}/finalizar")
    public String finalizar(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        try {
            servicio.finalizar(id, usuarioActual(auth), esMod(auth));
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/camarero/mesas";
    }

    @PostMapping("/ordenes/{id}/anular")
    public String anular(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!esMod(auth)) {
            ra.addFlashAttribute("error", "Solo MOD puede anular órdenes");
            return "redirect:/camarero/mesas";
        }
        try {
            servicio.anular(id);
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/camarero/mesas";
    }
}