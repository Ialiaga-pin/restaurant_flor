package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.CierreService;
import cl.mayor.artifact.pos.web.dto.CierreVista;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;

@Controller
@RequestMapping("/mod")
public class ModCierreController {
    private final UsuarioRepository usuarios;
    private final CierreService servicio;

    public ModCierreController(UsuarioRepository usuarios, CierreService servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    private Usuario mod(Authentication auth) {
        return usuarios.findByUsername(auth.getName()).orElseThrow();
    }

    @GetMapping("/cierre")
    public String vista(Model model, Authentication auth) {
        model.addAttribute("cierre", servicio.resumenHoy());
        model.addAttribute("usuario", mod(auth));
        return "cierre";
    }

    @PostMapping("/cierre/ejecutar")
    @ResponseBody
    public ResponseEntity<CierreVista> ejecutar(Authentication auth) {
        return ResponseEntity.ok(servicio.cerrarDia(mod(auth)));
    }

    @PostMapping("/cierre/correo-prueba")
    @ResponseBody
    public ResponseEntity<Void> correoPrueba() {
        if (!servicio.enviarCorreoPrueba()) {
            throw new IllegalStateException("No se pudo enviar el correo. Revisa las variables SMTP y el registro de la aplicación.");
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/cierre/csv")
    public ResponseEntity<byte[]> csv() {
        byte[] body = servicio.csvHoy();
        String nombre = "cierre_" + LocalDate.now(ZoneId.of("America/Santiago")) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(body);
    }
}
