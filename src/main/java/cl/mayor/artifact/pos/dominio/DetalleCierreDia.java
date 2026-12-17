package cl.mayor.artifact.pos.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "detalle_cierre_dia")
public class DetalleCierreDia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cierre_dia_id", nullable = false)
    private CierreDia cierre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variante_producto_id", nullable = false)
    private VarianteProducto variante;

    @Column(name = "cantidad_vendida", nullable = false)
    private Integer cantidad;

    @Column(name = "total_recaudado", nullable = false, precision = 12, scale = 2)
    private BigDecimal ingresos;

    public Long getId() { return id; }
    public CierreDia getCierre() { return cierre; }
    public void setCierre(CierreDia cierre) { this.cierre = cierre; }
    public VarianteProducto getVariante() { return variante; }
    public void setVariante(VarianteProducto variante) { this.variante = variante; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public BigDecimal getIngresos() { return ingresos; }
    public void setIngresos(BigDecimal ingresos) { this.ingresos = ingresos; }
}
