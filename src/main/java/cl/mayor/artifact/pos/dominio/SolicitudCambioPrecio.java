package cl.mayor.artifact.pos.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "solicitudes_cambio_precio")
public class SolicitudCambioPrecio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "detalle_orden_id", nullable = false)
    private DetalleOrden detalle;

    @Column(name = "precio_nuevo", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioNuevo;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "motivo", length = 200)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private SolicitudEstado estado = SolicitudEstado.PENDIENTE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitada_por_usuario_id")
    private Usuario solicitadaPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resuelta_por_usuario_id")
    private Usuario resueltaPor;

    @Column(name = "fecha_solicitud", nullable = false)
    private OffsetDateTime fechaSolicitud;

    @Column(name = "fecha_resolucion")
    private OffsetDateTime fechaResolucion;

    @PrePersist
    void prePersist() {
        if (fechaSolicitud == null) fechaSolicitud = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public DetalleOrden getDetalle() { return detalle; }
    public void setDetalle(DetalleOrden detalle) { this.detalle = detalle; }
    public BigDecimal getPrecioNuevo() { return precioNuevo; }
    public void setPrecioNuevo(BigDecimal precioNuevo) { this.precioNuevo = precioNuevo; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public SolicitudEstado getEstado() { return estado; }
    public void setEstado(SolicitudEstado estado) { this.estado = estado; }
    public Usuario getSolicitadaPor() { return solicitadaPor; }
    public void setSolicitadaPor(Usuario solicitadaPor) { this.solicitadaPor = solicitadaPor; }
    public Usuario getResueltaPor() { return resueltaPor; }
    public void setResueltaPor(Usuario resueltaPor) { this.resueltaPor = resueltaPor; }
    public OffsetDateTime getFechaSolicitud() { return fechaSolicitud; }
    public OffsetDateTime getFechaResolucion() { return fechaResolucion; }
    public void setFechaResolucion(OffsetDateTime fechaResolucion) { this.fechaResolucion = fechaResolucion; }
}
