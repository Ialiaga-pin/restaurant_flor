package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;

public class LineaVista {
    private final Long id;
    private final String nombre;
    private final int cantidad;
    private final BigDecimal precioUnitario;
    private final BigDecimal subtotal;

    public LineaVista(Long id, String nombre, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
        this.id = id; this.nombre = nombre; this.cantidad = cantidad;
        this.precioUnitario = precioUnitario; this.subtotal = subtotal;
    }
    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public BigDecimal getSubtotal() { return subtotal; }
}
