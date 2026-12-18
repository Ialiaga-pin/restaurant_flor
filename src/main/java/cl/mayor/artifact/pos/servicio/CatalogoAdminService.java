package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.Producto;
import cl.mayor.artifact.pos.dominio.VarianteProducto;
import cl.mayor.artifact.pos.repositorio.DetalleOrdenRepository;
import cl.mayor.artifact.pos.repositorio.DetalleCierreDiaRepository;
import cl.mayor.artifact.pos.repositorio.ProductoRepository;
import cl.mayor.artifact.pos.repositorio.SolicitudCambioPrecioRepository;
import cl.mayor.artifact.pos.repositorio.VarianteProductoRepository;
import cl.mayor.artifact.pos.web.dto.ProductoCatalogoVista;
import cl.mayor.artifact.pos.web.dto.VarianteAdminVista;
import cl.mayor.artifact.pos.web.dto.VarianteVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class CatalogoAdminService {
    private static final Logger log = LoggerFactory.getLogger(CatalogoAdminService.class);

    private final ProductoRepository productos;
    private final VarianteProductoRepository variantes;
    private final DetalleOrdenRepository detalles;
    private final DetalleCierreDiaRepository detallesCierre;
    private final SolicitudCambioPrecioRepository solicitudes;
    private final OrdenService ordenService;
    private final NotificadorTiempoReal notificador;

    public CatalogoAdminService(ProductoRepository productos, VarianteProductoRepository variantes,
                                DetalleOrdenRepository detalles, DetalleCierreDiaRepository detallesCierre,
                                SolicitudCambioPrecioRepository solicitudes,
                                OrdenService ordenService, NotificadorTiempoReal notificador) {
        this.productos = productos;
        this.variantes = variantes;
        this.detalles = detalles;
        this.detallesCierre = detallesCierre;
        this.solicitudes = solicitudes;
        this.ordenService = ordenService;
        this.notificador = notificador;
    }

    @Transactional(readOnly = true)
    public List<ProductoCatalogoVista> vista() {
        List<ProductoCatalogoVista> out = new ArrayList<>();
        List<VarianteProducto> todas = variantes.findAllConProducto();
        for (Producto p : productos.findAllByOrderByNombreAsc()) {
            if (Producto.CATEGORIA_ARCHIVO.equals(p.getNombre())) continue;
            List<VarianteAdminVista> vs = new ArrayList<>();
            for (VarianteProducto v : todas) {
                if (!v.getProducto().getId().equals(p.getId())) continue;
                boolean usado = tieneHistorial(v.getId());
                vs.add(new VarianteAdminVista(v.getId(), v.getCodigo(), v.getNombreVariante(), v.getPrecio(),
                        v.getStockActual(), Boolean.TRUE.equals(v.getDisponible()), usado));
            }
            out.add(new ProductoCatalogoVista(p.getId(), p.getNombre(), p.getCategoria(),
                    Boolean.TRUE.equals(p.getActivo()), vs));
        }
        return out;
    }

    @Transactional
    public void crearCategoria(String nombre) {
        String n = limpiar(nombre, "El nombre de la categoría es obligatorio");
        validarLongitud(n, 50, "La categoría admite hasta 50 caracteres");
        if (productos.findByNombreIgnoreCase(n).isPresent()) throw new IllegalStateException("La categoría ya existe");
        Producto p = new Producto();
        p.setNombre(n);
        p.setCategoria(n);
        p.setActivo(true);
        productos.save(p);
        log.info("[CATALOGO] crear categoría={}", n);
        emitir();
    }

    @Transactional
    public void renombrarProducto(Long id, String nombre) {
        String n = limpiar(nombre, "El nombre es obligatorio");
        validarLongitud(n, 50, "La categoría admite hasta 50 caracteres");
        Producto p = productos.findById(id).orElseThrow(() -> new IllegalArgumentException("Producto inexistente"));
        if (Producto.CATEGORIA_ARCHIVO.equals(p.getNombre())) {
            throw new IllegalArgumentException("Los productos archivados no se pueden renombrar");
        }
        productos.findByNombreIgnoreCase(n).ifPresent(x -> {
            if (!x.getId().equals(id)) throw new IllegalStateException("La categoría ya existe");
        });
        p.setNombre(n);
        p.setCategoria(n);
        log.info("[CATALOGO] renombrar producto={}", n);
        emitir();
    }

    @Transactional
    public void quitarCategoria(Long id) {
        Producto p = productos.findById(id).orElseThrow(() -> new IllegalArgumentException("Categoría inexistente"));
        if (Producto.CATEGORIA_ARCHIVO.equals(p.getNombre())) {
            throw new IllegalArgumentException("La categoría interna de historial no se puede quitar");
        }
        List<VarianteProducto> items = variantes.findAllConProducto().stream()
                .filter(v -> v.getProducto().getId().equals(id)).toList();
        List<VarianteProducto> historicas = new ArrayList<>();
        for (VarianteProducto item : items) {
            if (tieneHistorial(item.getId())) {
                item.setDisponible(false);
                historicas.add(item);
            } else {
                variantes.delete(item);
            }
        }
        if (!historicas.isEmpty()) {
            Producto archivo = productos.findByNombre(Producto.CATEGORIA_ARCHIVO).orElseGet(() -> {
                Producto nuevoArchivo = new Producto();
                nuevoArchivo.setNombre(Producto.CATEGORIA_ARCHIVO);
                nuevoArchivo.setCategoria("Interna");
                nuevoArchivo.setActivo(false);
                return productos.save(nuevoArchivo);
            });
            historicas.forEach(item -> item.setProducto(archivo));
            variantes.saveAll(historicas);
        }
        variantes.flush();
        productos.delete(p);
        log.info("[CATALOGO] quitar categoría={} archivados={}", p.getNombre(), historicas.size());
        emitir();
    }

    @Transactional
    public void crearVariante(Long productoId, String nombre, String codigo, BigDecimal precio, int stock) {
        String n = limpiar(nombre, "El nombre de la variante es obligatorio");
        validarLongitud(n, 100, "El nombre del producto admite hasta 100 caracteres");
        validarPrecio(precio);
        if (stock < 0) throw new IllegalArgumentException("El stock no puede ser negativo");
        Producto p = productos.findById(productoId).orElseThrow(() -> new IllegalArgumentException("Producto inexistente"));
        if (variantes.existsByProductoIdAndNombreVarianteIgnoreCase(productoId, n)) {
            throw new IllegalStateException("Ya existe un producto con ese nombre en esta categoría");
        }
        VarianteProducto v = new VarianteProducto();
        v.setProducto(p);
        v.setNombreVariante(n);
        v.setCodigo(validarCodigo(codigo, p.getNombre(), n));
        v.setPrecio(precio);
        v.setStockInicial(stock);
        v.setStockActual(stock);
        v.setDisponible(true);
        variantes.save(v);
        log.info("[CATALOGO] crear variante={} producto={} precio={}", n, p.getNombre(), precio);
        emitir();
    }

    @Transactional
    public void cambiarPrecio(Long id, BigDecimal precio) {
        validarPrecio(precio);
        VarianteProducto v = variante(id);
        v.setPrecio(precio);
        log.info("[CATALOGO] precio variante={} nuevo={}", v.getCodigo(), precio);
        emitir();
    }

    @Transactional
    public void renombrarVariante(Long id, String nombre) {
        VarianteProducto v = variante(id);
        String n = limpiar(nombre, "El nombre es obligatorio");
        validarLongitud(n, 100, "El nombre del producto admite hasta 100 caracteres");
        if (variantes.existsByProductoIdAndNombreVarianteIgnoreCaseAndIdNot(v.getProducto().getId(), n, id)) {
            throw new IllegalStateException("Ya existe un producto con ese nombre en esta categoría");
        }
        v.setNombreVariante(n);
        log.info("[CATALOGO] renombrar variante={}", v.getCodigo());
        emitir();
    }

    @Transactional
    public void quitarVariante(Long id) {
        VarianteProducto v = variante(id);
        boolean usado = tieneHistorial(id);
        if (usado) {
            v.setDisponible(false);
            v.setProducto(categoriaArchivo());
            variantes.save(v);
            log.info("[CATALOGO] archivar variante={} (tiene historial)", v.getCodigo());
        } else {
            variantes.delete(v);
            log.info("[CATALOGO] eliminar variante={}", v.getCodigo());
        }
        emitir();
    }

    private VarianteProducto variante(Long id) {
        return variantes.findById(id).orElseThrow(() -> new IllegalArgumentException("Variante inexistente"));
    }

    private Producto categoriaArchivo() {
        return productos.findByNombre(Producto.CATEGORIA_ARCHIVO).orElseGet(() -> {
            Producto archivo = new Producto();
            archivo.setNombre(Producto.CATEGORIA_ARCHIVO);
            archivo.setCategoria("Interna");
            archivo.setActivo(false);
            return productos.save(archivo);
        });
    }

    private boolean tieneHistorial(Long varianteId) {
        return detalles.existsByVarianteId(varianteId)
                || detallesCierre.existsByVarianteId(varianteId)
                || solicitudes.existePorVariante(varianteId);
    }

    private String limpiar(String valor, String error) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty()) throw new IllegalArgumentException(error);
        return limpio;
    }

    private void validarLongitud(String valor, int maximo, String error) {
        if (valor.length() > maximo) throw new IllegalArgumentException(error);
    }

    private void validarPrecio(BigDecimal precio) {
        if (precio == null || precio.signum() <= 0) throw new IllegalArgumentException("El precio debe ser mayor a 0");
        if (precio.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("El precio máximo permitido es 99.999.999,99");
        }
    }

    private String validarCodigo(String ingresado, String producto, String variante) {
        if (ingresado != null && !ingresado.isBlank()) {
            String codigo = ingresado.trim().toUpperCase(Locale.ROOT);
            if (codigo.length() > 20 || !codigo.matches("[A-Z0-9-]+")) {
                throw new IllegalArgumentException("El código debe tener hasta 20 caracteres: letras, números y guiones");
            }
            if (variantes.existsByCodigo(codigo)) throw new IllegalStateException("El código ya está en uso");
            return codigo;
        }
        String base = (slug(producto) + "-" + slug(variante)).replaceAll("^-|-$", "");
        if (base.isBlank()) base = "PRODUCTO";
        base = base.substring(0, Math.min(18, base.length()));
        String codigo = base;
        int sufijo = 2;
        while (variantes.existsByCodigo(codigo)) {
            String fin = "-" + sufijo++;
            codigo = base.substring(0, Math.min(20 - fin.length(), base.length())) + fin;
        }
        return codigo;
    }

    private String slug(String valor) {
        return valor.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private void emitir() {
        List<VarianteVista> snapshot = ordenService.catalogo();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { notificador.catalogoCambio(snapshot); }
        });
    }
}
