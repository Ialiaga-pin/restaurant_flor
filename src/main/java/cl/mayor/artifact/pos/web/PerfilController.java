package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.servicio.PerfilService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/perfil")
public class PerfilController {
    private final PerfilService servicio;

    public PerfilController(PerfilService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String ver(Model model, Authentication auth) {
        Usuario usuario = servicio.actual(auth.getName());
        model.addAttribute("usuario", usuario);
        model.addAttribute("obligatorio", Boolean.TRUE.equals(usuario.getCambioCredencialesPendiente()));
        return "perfil";
    }

    @PostMapping("/cambiar")
    public String cambiar(@RequestParam String username,
                          @RequestParam String claveActual,
                          @RequestParam String claveNueva,
                          @RequestParam String confirmarClave,
                          Authentication auth,
                          HttpServletRequest request,
                          HttpServletResponse response,
                          RedirectAttributes flash) {
        try {
            Usuario actualizado = servicio.cambiarCredenciales(auth.getName(), username, claveActual,
                    claveNueva, confirmarClave);
            UsernamePasswordAuthenticationToken nuevaAutenticacion = new UsernamePasswordAuthenticationToken(
                    User.withUsername(actualizado.getUsername())
                            .password(actualizado.getPasswordHash())
                            .authorities(auth.getAuthorities())
                            .build(),
                    null,
                    auth.getAuthorities());
            nuevaAutenticacion.setDetails(auth.getDetails());
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(nuevaAutenticacion);
            SecurityContextHolder.setContext(contexto);
            request.changeSessionId();
            new HttpSessionSecurityContextRepository().saveContext(contexto, request, response);
            flash.addFlashAttribute("exito", "Usuario y contraseña actualizados.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }
}
