package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;

public class VarianteVista {
    private final Long id;
    private final String codigo;
    private final String nombre;
    private final String producto;
    private final BigDecimal precio;
    private final int stock;
    private final boolean disponible;

    public VarianteVista(Long id, String codigo, String nombre, String producto, BigDecimal precio, int stock, boolean disponible) {
        this.id = id; this.codigo = codigo; this.nombre = nombre; this.producto = producto;
        this.precio = precio; this.stock = stock; this.disponible = disponible;
    }
    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getProducto() { return producto; }
    public BigDecimal getPrecio() { return precio; }
    public int getStock() { return stock; }
    public boolean isDisponible() { return disponible; }
}
