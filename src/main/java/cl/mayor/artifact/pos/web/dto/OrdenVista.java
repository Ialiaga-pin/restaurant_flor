package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;
import java.util.List;

public class OrdenVista {
    private final Long id;
    private final int mesaNumero;
    private final String estado;
    private final BigDecimal total;
    private final List<LineaVista> lineas;

    public OrdenVista(Long id, int mesaNumero, String estado, BigDecimal total, List<LineaVista> lineas) {
        this.id = id; this.mesaNumero = mesaNumero; this.estado = estado; this.total = total; this.lineas = lineas;
    }
    public Long getId() { return id; }
    public int getMesaNumero() { return mesaNumero; }
    public String getEstado() { return estado; }
    public BigDecimal getTotal() { return total; }
    public List<LineaVista> getLineas() { return lineas; }
}
