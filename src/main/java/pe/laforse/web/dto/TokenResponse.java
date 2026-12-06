package pe.laforse.web.dto;

public record TokenResponse(String token, String tipo, long expiraEnSegundos, String usuario, String rol) { }
