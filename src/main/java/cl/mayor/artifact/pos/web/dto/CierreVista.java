package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;
import java.util.List;

public class CierreVista {
    private final String fecha;
    private final BigDecimal totalVentas;
    private final int totalOrdenes;
    private final List<LineaCierreVista> lineas;

    public CierreVista(String fecha, BigDecimal totalVentas, int totalOrdenes, List<LineaCierreVista> lineas) {
        this.fecha = fecha;
        this.totalVentas = totalVentas;
        this.totalOrdenes = totalOrdenes;
        this.lineas = lineas;
    }

    public String getFecha() { return fecha; }
    public BigDecimal getTotalVentas() { return totalVentas; }
    public int getTotalOrdenes() { return totalOrdenes; }
    public List<LineaCierreVista> getLineas() { return lineas; }
}
