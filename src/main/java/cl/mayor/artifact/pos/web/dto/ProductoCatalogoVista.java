package cl.mayor.artifact.pos.web.dto;

import java.util.List;

public class ProductoCatalogoVista {
    private final Long id;
    private final String nombre;
    private final String categoria;
    private final boolean activo;
    private final List<VarianteAdminVista> variantes;

    public ProductoCatalogoVista(Long id, String nombre, String categoria, boolean activo,
                                 List<VarianteAdminVista> variantes) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.activo = activo;
        this.variantes = List.copyOf(variantes);
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public boolean isActivo() { return activo; }
    public List<VarianteAdminVista> getVariantes() { return variantes; }
}
