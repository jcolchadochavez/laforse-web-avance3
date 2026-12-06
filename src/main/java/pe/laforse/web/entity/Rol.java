package pe.laforse.web.entity;

public enum Rol {
    ADMIN("Administrador"),
    PERITO("Perito");

    private final String etiqueta;

    Rol(String etiqueta) { this.etiqueta = etiqueta; }

    public String getEtiqueta() { return etiqueta; }

    public String autoridad() { return "ROLE_" + name(); }
}
