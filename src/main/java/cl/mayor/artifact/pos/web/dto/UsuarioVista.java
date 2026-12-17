package cl.mayor.artifact.pos.web.dto;

public class UsuarioVista {
    private final Long id;
    private final String username;
    private final String rol;
    private final boolean activo;
    private final String ultimoAcceso;
    private final String huella;

    public UsuarioVista(Long id, String username, String rol, boolean activo, String ultimoAcceso, String huella) {
        this.id = id;
        this.username = username;
        this.rol = rol;
        this.activo = activo;
        this.ultimoAcceso = ultimoAcceso;
        this.huella = huella;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public String getUltimoAcceso() { return ultimoAcceso; }
    public String getHuella() { return huella; }
}
