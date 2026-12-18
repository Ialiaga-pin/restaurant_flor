package cl.mayor.artifact.pos.web;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.servicio.CatalogoAdminService;
import cl.mayor.artifact.pos.web.dto.ProductoCatalogoVista;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/mod/catalogo")
public class ModCatalogoController {
    private final UsuarioRepository usuarios;
    private final CatalogoAdminService servicio;

    public ModCatalogoController(UsuarioRepository usuarios, CatalogoAdminService servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    @GetMapping
    public String panel(Model model, Authentication auth) {
        model.addAttribute("usuario", usuarios.findByUsername(auth.getName()).orElseThrow());
        return "catalogo-mod";
    }

    @GetMapping("/vista")
    @ResponseBody
    public List<ProductoCatalogoVista> vista() { return servicio.vista(); }

    @PostMapping("/categorias/crear")
    @ResponseBody
    public ResponseEntity<Void> crearCategoria(@RequestParam String nombre) {
        servicio.crearCategoria(nombre);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/categorias/{id}/renombrar")
    @ResponseBody
    public ResponseEntity<Void> renombrarProducto(@PathVariable Long id, @RequestParam String nombre) {
        servicio.renombrarProducto(id, nombre);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/categorias/{id}/quitar")
    @ResponseBody
    public ResponseEntity<Void> quitarCategoria(@PathVariable Long id) {
        servicio.quitarCategoria(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/variantes/crear")
    @ResponseBody
    public ResponseEntity<Void> crearVariante(@RequestParam Long productoId, @RequestParam String nombre,
                                              @RequestParam(required = false) String codigo,
                                              @RequestParam BigDecimal precio,
                                              @RequestParam(defaultValue = "0") int stock) {
        servicio.crearVariante(productoId, nombre, codigo, precio, stock);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/variantes/{id}/precio")
    @ResponseBody
    public ResponseEntity<Void> precio(@PathVariable Long id, @RequestParam BigDecimal precio) {
        servicio.cambiarPrecio(id, precio);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/variantes/{id}/renombrar")
    @ResponseBody
    public ResponseEntity<Void> renombrarVariante(@PathVariable Long id, @RequestParam String nombre) {
        servicio.renombrarVariante(id, nombre);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/variantes/{id}/quitar")
    @ResponseBody
    public ResponseEntity<Void> quitar(@PathVariable Long id) {
        servicio.quitarVariante(id);
        return ResponseEntity.ok().build();
    }
}
