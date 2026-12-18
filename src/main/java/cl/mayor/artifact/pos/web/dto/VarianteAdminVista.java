package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;

public class VarianteAdminVista {
    private final Long id;
    private final String codigo;
    private final String nombre;
    private final BigDecimal precio;
    private final int stockActual;
    private final boolean disponible;
    private final boolean usado;

    public VarianteAdminVista(Long id, String codigo, String nombre, BigDecimal precio,
                              int stockActual, boolean disponible, boolean usado) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.precio = precio;
        this.stockActual = stockActual;
        this.disponible = disponible;
        this.usado = usado;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public BigDecimal getPrecio() { return precio; }
    public int getStockActual() { return stockActual; }
    public boolean isDisponible() { return disponible; }
    public boolean isUsado() { return usado; }
}
