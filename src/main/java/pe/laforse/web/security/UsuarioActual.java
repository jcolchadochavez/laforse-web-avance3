package pe.laforse.web.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.laforse.web.repository.UsuarioRepository;

@Component
public class UsuarioActual {

    private static final long SIN_PERITO = -1L;

    private final UsuarioRepository usuarios;

    public UsuarioActual(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public boolean esAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @Transactional(readOnly = true)
    public Long peritoRestringido(Authentication auth) {
        if (esAdmin(auth)) return null;
        return usuarios.findByUsernameIgnoreCase(auth.getName())
            .map(u -> u.getPerito() == null ? SIN_PERITO : u.getPerito().getId())
            .orElse(SIN_PERITO);
    }
}
