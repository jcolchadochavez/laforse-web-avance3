package pe.laforse.web.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.time.LocalDateTime;

final class RespuestasJson {

    private RespuestasJson() { }

    static AuthenticationEntryPoint noAutenticado() {
        return (request, response, ex) -> {
            Object detalle = request.getAttribute("jwtError");
            escribir(response, HttpServletResponse.SC_UNAUTHORIZED,
                detalle != null ? detalle.toString() : "Debe enviar un token válido en la cabecera Authorization: Bearer <token>");
        };
    }

    static AccessDeniedHandler accesoDenegado() {
        return (request, response, ex) ->
            escribir(response, HttpServletResponse.SC_FORBIDDEN, "Su rol no tiene permiso para esta operación");
    }

    private static void escribir(HttpServletResponse response, int estado, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
            {"fecha":"%s","estado":%d,"error":"%s"}""".formatted(LocalDateTime.now(), estado, mensaje.replace("\"", "'")));
    }
}
