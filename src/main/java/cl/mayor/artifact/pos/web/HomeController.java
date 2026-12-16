package cl.mayor.artifact.pos.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String inicio(Authentication auth) {
        // Por ahora TODOS aterrizan en el grid de mesas.
        // El MOD ve lo mismo pero con poderes extra (Cobrar/Anular cualquier orden).
        // Cuando exista el panel real (M4/M5), el MOD aterrizará ahí.
        return "redirect:/camarero/mesas";
    }
}