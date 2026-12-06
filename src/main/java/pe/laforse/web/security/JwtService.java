package pe.laforse.web.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    private static final String EMISOR = "laforse-web";

    private final SecretKey clave;
    private final Duration vigencia;

    public JwtService(@Value("${laforse.jwt.secreto}") String secretoBase64,
                      @Value("${laforse.jwt.minutos:60}") long minutos) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.vigencia = Duration.ofMinutes(minutos);
    }

    public String generarToken(UserDetails usuario) {
        Instant ahora = Instant.now();
        List<String> roles = usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        return Jwts.builder()
            .issuer(EMISOR)
            .subject(usuario.getUsername())
            .claim("roles", roles)
            .issuedAt(Date.from(ahora))
            .expiration(Date.from(ahora.plus(vigencia)))
            .signWith(clave)
            .compact();
    }

    public String extraerUsuario(String token) {
        return leer(token).getSubject();
    }

    public boolean esValido(String token, UserDetails usuario) {
        try {
            Claims c = leer(token);
            return usuario.getUsername().equalsIgnoreCase(c.getSubject()) && usuario.isEnabled();
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public long segundosDeVigencia() {
        return vigencia.toSeconds();
    }

    private Claims leer(String token) {
        return Jwts.parser().verifyWith(clave).requireIssuer(EMISOR).build()
            .parseSignedClaims(token).getPayload();
    }
}
