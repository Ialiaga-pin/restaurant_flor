package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PanelModController {
    private final UsuarioRepository usuarios;

    public PanelModController(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/mod/panel")
    public String panel(Model model, Authentication auth) {
        model.addAttribute("usuario", usuarios.findByUsername(auth.getName()).orElseThrow());
        return "panel-mod";
    }
}
