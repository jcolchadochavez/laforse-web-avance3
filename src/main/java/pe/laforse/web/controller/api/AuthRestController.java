package pe.laforse.web.controller.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.laforse.web.dto.LoginRequest;
import pe.laforse.web.dto.TokenResponse;
import pe.laforse.web.security.JwtService;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

    private final AuthenticationManager authManager;
    private final JwtService jwtService;

    public AuthRestController(AuthenticationManager authManager, JwtService jwtService) {
        this.authManager = authManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest login) {
        try {
            var auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(login.username().trim(), login.password()));
            UserDetails usuario = (UserDetails) auth.getPrincipal();
            String rol = usuario.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
            return ResponseEntity.ok(new TokenResponse(jwtService.generarToken(usuario), "Bearer",
                jwtService.segundosDeVigencia(), usuario.getUsername(), rol));
        } catch (AuthenticationException e) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("fecha", LocalDateTime.now().toString());
            body.put("estado", 401);
            body.put("error", "Usuario o contraseña incorrectos");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
    }
}
