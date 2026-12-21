package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.UsuarioAdminService;
import cl.mayor.artifact.pos.web.dto.UsuarioVista;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;

@Controller
@RequestMapping("/mod/usuarios")
public class ModUsuariosController {
    private final UsuarioRepository usuarios;
    private final UsuarioAdminService servicio;

    public ModUsuariosController(UsuarioRepository usuarios, UsuarioAdminService servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    private Usuario mod(Authentication auth) {
        return usuarios.findByUsername(auth.getName()).orElseThrow();
    }

    @GetMapping({"", "/"})
    public String panel(Model model, Authentication auth) {
        model.addAttribute("usuarios", servicio.vista());
        model.addAttribute("usuario", mod(auth));
        return "usuarios";
    }

    @GetMapping("/vista")
    @ResponseBody
    public List<UsuarioVista> vista() {
        return servicio.vista();
    }

    @PostMapping("/crear")
    @ResponseBody
    public ResponseEntity<Void> crear(@RequestParam String username,
                                      @RequestParam String password,
                                      @RequestParam String rol) {
        servicio.crear(username, password, rol);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/reset")
    @ResponseBody
    public ResponseEntity<Void> reset(@PathVariable Long id, @RequestParam String password) {
        servicio.reset(id, password);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/renombrar")
    @ResponseBody
    public ResponseEntity<Void> renombrar(@PathVariable Long id, @RequestParam String username,
                                          Authentication auth) {
        servicio.renombrar(id, username, mod(auth).getId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/toggle")
    @ResponseBody
    public ResponseEntity<Void> toggle(@PathVariable Long id, Authentication auth) {
        servicio.toggle(id, mod(auth).getId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/eliminar")
    @ResponseBody
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
        boolean eliminaSesionActual = servicio.eliminar(id, mod(auth).getId());
        if (eliminaSesionActual) {
            if (request.getSession(false) != null) request.getSession(false).invalidate();
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(request.getContextPath() + "/login")).build();
        }
        return ResponseEntity.ok().build();
    }
}
