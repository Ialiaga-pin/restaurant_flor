package cl.mayor.artifact.pos.web.dto;

import java.math.BigDecimal;

public class SolicitudVista {
    private final Long id;
    private final Long ordenId;
    private final int mesaNumero;
    private final String lineaNombre;
    private final BigDecimal precioActual;
    private final BigDecimal precioNuevo;
    private final int cantidad;
    private final String motivo;
    private final String solicitante;
    private final String estado;

    public SolicitudVista(Long id, Long ordenId, int mesaNumero, String lineaNombre,
                          BigDecimal precioActual, BigDecimal precioNuevo, int cantidad,
                          String motivo, String solicitante, String estado) {
        this.id = id;
        this.ordenId = ordenId;
        this.mesaNumero = mesaNumero;
        this.lineaNombre = lineaNombre;
        this.precioActual = precioActual;
        this.precioNuevo = precioNuevo;
        this.cantidad = cantidad;
        this.motivo = motivo;
        this.solicitante = solicitante;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Long getOrdenId() { return ordenId; }
    public int getMesaNumero() { return mesaNumero; }
    public String getLineaNombre() { return lineaNombre; }
    public BigDecimal getPrecioActual() { return precioActual; }
    public BigDecimal getPrecioNuevo() { return precioNuevo; }
    public int getCantidad() { return cantidad; }
    public String getMotivo() { return motivo; }
    public String getSolicitante() { return solicitante; }
    public String getEstado() { return estado; }
}
