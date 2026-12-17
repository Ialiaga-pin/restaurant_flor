package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;

public class LineaCierreVista {
    private final String codigo;
    private final String nombre;
    private final int cantidad;
    private final BigDecimal ingresos;

    public LineaCierreVista(String codigo, String nombre, int cantidad, BigDecimal ingresos) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.cantidad = cantidad;
        this.ingresos = ingresos;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getIngresos() { return ingresos; }
}
