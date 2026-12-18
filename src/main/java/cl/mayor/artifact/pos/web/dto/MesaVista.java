package cl.mayor.artifact.pos.web.dto;

/** Datos planos para la plantilla: sin entidades, sin proxies, sin lazy. */
public class MesaVista {

    private final Long id;
    private final Integer numero;
    private final String estado;        // "LIBRE" | "OCUPADA" | "PENDIENTE_PAGO"
    private final String atiende;       // username de quien la tiene, o null
    private final Long ordenAbiertaId;  // id de la orden ABIERTA, o null
    private final boolean mia;          // la tiene el usuario actual
    private final Long minutosAbierta;
    private final Long inicioEpochMillis;

    public MesaVista(Long id, Integer numero, String estado,
                     String atiende, Long ordenAbiertaId, boolean mia, Long minutosAbierta,
                     Long inicioEpochMillis) {
        this.id = id;
        this.numero = numero;
        this.estado = estado;
        this.atiende = atiende;
        this.ordenAbiertaId = ordenAbiertaId;
        this.mia = mia;
        this.minutosAbierta = minutosAbierta;
        this.inicioEpochMillis = inicioEpochMillis;
    }

    public Long getId() { return id; }
    public Integer getNumero() { return numero; }
    public String getEstado() { return estado; }
    public String getAtiende() { return atiende; }
    public Long getOrdenAbiertaId() { return ordenAbiertaId; }
    public boolean isMia() { return mia; }
    public Long getMinutosAbierta() { return minutosAbierta; }
    public Long getInicioEpochMillis() { return inicioEpochMillis; }
}
