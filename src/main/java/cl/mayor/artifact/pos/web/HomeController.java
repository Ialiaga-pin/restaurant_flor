package cl.mayor.artifact.pos.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String inicio(Authentication auth) {
        boolean esMod = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MOD"));
        return esMod ? "redirect:/mod/panel" : "redirect:/camarero/mesas";
    }
}