package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.*;
import cl.mayor.artifact.pos.repositorio.*;
import cl.mayor.artifact.pos.web.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrdenService {
    private final OrdenRepository ordenes;
    private final VarianteProductoRepository variantes;
    private final DetalleOrdenRepository detalles;

    public OrdenService(OrdenRepository ordenes, VarianteProductoRepository variantes, DetalleOrdenRepository detalles) {
        this.ordenes = ordenes; this.variantes = variantes; this.detalles = detalles;
    }

    @Transactional(readOnly = true)
    public List<VarianteVista> catalogo() {
        List<VarianteVista> out = new ArrayList<>();
        for (VarianteProducto v : variantes.findAllConProducto()) {
            out.add(new VarianteVista(v.getId(), v.getCodigo(), v.getNombreVariante(), v.getProducto().getNombre(),
                    v.getPrecio(), v.getStockActual(), Boolean.TRUE.equals(v.getDisponible())));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public OrdenVista vistaOrden(Long ordenId) {
        Orden o = ordenes.findById(ordenId).orElseThrow();
        List<LineaVista> lineas = new ArrayList<>();
        for (DetalleOrden d : detalles.findByOrdenIdOrderByIdAsc(ordenId)) {
            lineas.add(new LineaVista(d.getId(), d.getVariante().getNombreVariante(), d.getCantidad(),
                    d.getPrecioUnitario(), d.getSubtotal()));
        }
        return new OrdenVista(o.getId(), o.getMesa().getNumero(), o.getEstado().name(), o.getTotal(), lineas);
    }

    @Transactional
    public void agregarItem(Long ordenId, Long varianteId, int cantidad, Usuario usuario, boolean esMod) {
        if (cantidad < 1) throw new IllegalArgumentException("Cantidad debe ser >= 1");
        Orden o = ordenes.findById(ordenId).orElseThrow();
        if (o.getEstado() != OrdenEstado.ABIERTA) throw new IllegalStateException("La orden ya está cerrada");
        if (!esMod && !o.getCamarero().getId().equals(usuario.getId()))
            throw new IllegalStateException("No puedes modificar una orden ajena");

        int filas = variantes.descontarStock(varianteId, cantidad);
        if (filas == 0) throw new IllegalStateException("Stock insuficiente o producto no disponible");

        VarianteProducto v = variantes.findById(varianteId).orElseThrow();
        DetalleOrden d = new DetalleOrden();
        d.setOrden(o);
        d.setVariante(v);
        d.setCantidad(cantidad);
        d.setPrecioUnitario(v.getPrecio());
        d.setSubtotal(v.getPrecio().multiply(BigDecimal.valueOf(cantidad)));
        detalles.save(d);
        o.setTotal(detalles.totalDe(ordenId));
    }
}
