package pe.laforse.web.dto;

import jakarta.validation.constraints.*;
import pe.laforse.web.entity.Rol;

public class UsuarioForm {

    @NotBlank(message = "Ingrese el nombre de usuario")
    @Pattern(regexp = "^[a-zA-Z0-9._-]{4,40}$", message = "De 4 a 40 caracteres: letras, números, punto, guion o guion bajo")
    private String username;

    @NotBlank(message = "Ingrese los nombres y apellidos")
    @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
    private String nombreCompleto;

    @NotBlank(message = "Ingrese una contraseña")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$", message = "Mínimo 8 caracteres, con al menos una letra y un número")
    private String password;

    @NotNull(message = "Seleccione el rol")
    private Rol rol;

    private Long peritoId;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public Long getPeritoId() { return peritoId; }
    public void setPeritoId(Long peritoId) { this.peritoId = peritoId; }
}
