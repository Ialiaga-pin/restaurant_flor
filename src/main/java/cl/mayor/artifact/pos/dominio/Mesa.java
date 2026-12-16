package cl.mayor.artifact.pos.dominio;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity
@Table(name = "mesas")
public class Mesa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", nullable = false, unique = true)
    private Integer numero;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private MesaEstado estado = MesaEstado.LIBRE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "locked_by_usuario_id")
    private Usuario camareroAsignado;

    @Column(name = "locked_desde")
    private OffsetDateTime lockedDesde;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public MesaEstado getEstado() { return estado; }
    public void setEstado(MesaEstado estado) { this.estado = estado; }
    public Usuario getCamareroAsignado() { return camareroAsignado; }
    public void setCamareroAsignado(Usuario camareroAsignado) { this.camareroAsignado = camareroAsignado; }
    public Usuario getLockedBy() { return camareroAsignado; }
    public void setLockedBy(Usuario lockedBy) { this.camareroAsignado = lockedBy; }
    public OffsetDateTime getLockedDesde() { return lockedDesde; }
    public void setLockedDesde(OffsetDateTime lockedDesde) { this.lockedDesde = lockedDesde; }
}
