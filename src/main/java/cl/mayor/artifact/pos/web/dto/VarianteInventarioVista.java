package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;

public class VarianteInventarioVista {
    private final Long id;
    private final String codigo;
    private final String nombre;
    private final String producto;
    private final BigDecimal precio;
    private final int stockInicial;
    private final int stockActual;
    private final boolean disponible;

    public VarianteInventarioVista(Long id, String codigo, String nombre, String producto,
                                   BigDecimal precio, int stockInicial, int stockActual, boolean disponible) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.producto = producto;
        this.precio = precio;
        this.stockInicial = stockInicial;
        this.stockActual = stockActual;
        this.disponible = disponible;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getProducto() { return producto; }
    public BigDecimal getPrecio() { return precio; }
    public int getStockInicial() { return stockInicial; }
    public int getStockActual() { return stockActual; }
    public boolean isDisponible() { return disponible; }
}
