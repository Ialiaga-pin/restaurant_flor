package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.OrdenService;
import cl.mayor.artifact.pos.servicio.SolicitudService;
import cl.mayor.artifact.pos.web.dto.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Controller
@RequestMapping("/camarero")
public class OrdenCamareroController {
    private final UsuarioRepository usuarios;
    private final OrdenService servicio;
    private final SolicitudService solicitudService;

    public OrdenCamareroController(UsuarioRepository usuarios, OrdenService servicio, SolicitudService solicitudService) {
        this.usuarios = usuarios;
        this.servicio = servicio;
        this.solicitudService = solicitudService;
    }

    private Usuario actual(Authentication auth) {
        return usuarios.findByUsername(auth.getName()).orElseThrow();
    }

    private boolean esMod(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MOD"));
    }

    @GetMapping("/ordenes/{id}")
    public String ver(@PathVariable Long id, Model model, Authentication auth) {
        model.addAttribute("orden", servicio.vistaOrden(id));
        model.addAttribute("catalogo", servicio.catalogo());
        model.addAttribute("usuario", actual(auth));
        model.addAttribute("esMod", esMod(auth));
        return "orden";
    }

    @GetMapping("/ordenes/{id}/vista")
    @ResponseBody
    public OrdenVista vista(@PathVariable Long id) { return servicio.vistaOrden(id); }

    @GetMapping("/catalogo")
    @ResponseBody
    public List<VarianteVista> catalogo() { return servicio.catalogo(); }

    @PostMapping("/ordenes/{id}/items")
    @ResponseBody
    public ResponseEntity<ResultadoOrden> agregar(@PathVariable Long id, @RequestParam Long varianteId,
                                                  @RequestParam int cantidad, Authentication auth) {
        return ResponseEntity.ok(servicio.agregarItem(id, varianteId, cantidad, actual(auth), esMod(auth)));
    }

    @PostMapping("/ordenes/{id}/items/{detalleId}/mas")
    @ResponseBody
    public ResponseEntity<ResultadoOrden> mas(@PathVariable Long id, @PathVariable Long detalleId, Authentication auth) {
        return ResponseEntity.ok(servicio.mas(id, detalleId, actual(auth), esMod(auth)));
    }

    @PostMapping("/ordenes/{id}/items/{detalleId}/menos")
    @ResponseBody
    public ResponseEntity<ResultadoOrden> menos(@PathVariable Long id, @PathVariable Long detalleId, Authentication auth) {
        return ResponseEntity.ok(servicio.menos(id, detalleId, actual(auth), esMod(auth)));
    }

    @PostMapping("/ordenes/{id}/items/{detalleId}/quitar")
    @ResponseBody
    public ResponseEntity<ResultadoOrden> quitar(@PathVariable Long id, @PathVariable Long detalleId, Authentication auth) {
        return ResponseEntity.ok(servicio.quitar(id, detalleId, actual(auth), esMod(auth)));
    }

    @PostMapping("/ordenes/{id}/solicitudes")
    @ResponseBody
    public ResponseEntity<Void> pedirPrecio(@PathVariable Long id, @RequestParam Long detalleId,
                                            @RequestParam int cantidad,
                                            @RequestParam java.math.BigDecimal precioNuevo,
                                            @RequestParam(required = false) String motivo,
                                            Authentication auth) {
        solicitudService.crear(id, detalleId, cantidad, precioNuevo, motivo, actual(auth), esMod(auth));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/ordenes/{id}/items/{detalleId}/precio")
    @ResponseBody
    public ResponseEntity<Void> cambiarPrecio(@PathVariable Long id, @PathVariable Long detalleId,
                                              @RequestParam java.math.BigDecimal precioNuevo,
                                              Authentication auth) {
        if (!esMod(auth)) throw new AccessDeniedException("Solo MOD cambia precios directamente");
        solicitudService.cambiarDirecto(id, detalleId, precioNuevo, actual(auth));
        return ResponseEntity.ok().build();
    }
}
