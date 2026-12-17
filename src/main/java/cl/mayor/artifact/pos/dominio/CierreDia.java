package cl.mayor.artifact.pos.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "cierres_dia")
public class CierreDia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false, unique = true)
    private LocalDate fecha;

    @Column(name = "total_ventas", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalVentas;

    @Column(name = "cantidad_ordenes", nullable = false)
    private Integer totalOrdenes;

    @Column(name = "cantidad_ordenes_anuladas", nullable = false)
    private Integer ordenesAnuladas;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mod_cerro_id", nullable = false)
    private Usuario cerradoPor;

    @Column(name = "fecha_cierre", nullable = false)
    private OffsetDateTime fechaCreacion;

    @PrePersist
    void prePersist() {
        if (fechaCreacion == null) fechaCreacion = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public BigDecimal getTotalVentas() { return totalVentas; }
    public void setTotalVentas(BigDecimal totalVentas) { this.totalVentas = totalVentas; }
    public Integer getTotalOrdenes() { return totalOrdenes; }
    public void setTotalOrdenes(Integer totalOrdenes) { this.totalOrdenes = totalOrdenes; }
    public Integer getOrdenesAnuladas() { return ordenesAnuladas; }
    public void setOrdenesAnuladas(Integer ordenesAnuladas) { this.ordenesAnuladas = ordenesAnuladas; }
    public Usuario getCerradoPor() { return cerradoPor; }
    public void setCerradoPor(Usuario cerradoPor) { this.cerradoPor = cerradoPor; }
}
