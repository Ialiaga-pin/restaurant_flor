package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.InventarioService;
import cl.mayor.artifact.pos.web.dto.VarianteInventarioVista;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/mod")
public class ModInventarioController {
    private final UsuarioRepository usuarios;
    private final InventarioService servicio;

    public ModInventarioController(UsuarioRepository usuarios, InventarioService servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    private Usuario mod(Authentication auth) {
        return usuarios.findByUsername(auth.getName()).orElseThrow();
    }

    @GetMapping("/inventario")
    public String panel(Model model, Authentication auth) {
        model.addAttribute("inventario", servicio.vista());
        model.addAttribute("usuario", mod(auth));
        return "inventario";
    }

    @GetMapping("/inventario/vista")
    @ResponseBody
    public List<VarianteInventarioVista> vista() {
        return servicio.vista();
    }

    @PostMapping("/inventario/apertura")
    @ResponseBody
    public ResponseEntity<Void> apertura(@RequestParam Map<String, String> params, Authentication auth) {
        Map<Long, Integer> stocks = new HashMap<>();
        for (Map.Entry<String, String> p : params.entrySet()) {
            if (p.getKey().startsWith("stock_") && !p.getValue().isBlank()) {
                stocks.put(Long.valueOf(p.getKey().substring(6)), Integer.valueOf(p.getValue().trim()));
            }
        }
        if (stocks.isEmpty()) throw new IllegalArgumentException("Indica al menos un stock");
        servicio.fijarApertura(stocks, mod(auth));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/inventario/{id}/ajustar")
    @ResponseBody
    public ResponseEntity<Void> ajustar(@PathVariable Long id, @RequestParam int nuevo, Authentication auth) {
        servicio.ajustar(id, nuevo, mod(auth));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/inventario/{id}/disponible")
    @ResponseBody
    public ResponseEntity<Void> disponible(@PathVariable Long id, Authentication auth) {
        servicio.toggleDisponible(id, mod(auth));
        return ResponseEntity.ok().build();
    }
}
