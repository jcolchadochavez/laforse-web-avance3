package pe.laforse.web.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.laforse.web.dto.UsuarioForm;
import pe.laforse.web.entity.Rol;
import pe.laforse.web.entity.Usuario;
import pe.laforse.web.exception.RecursoNoEncontradoException;
import pe.laforse.web.exception.ReglaNegocioException;
import pe.laforse.web.repository.UsuarioRepository;

import java.util.List;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PeritoService peritoService;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, PeritoService peritoService, PasswordEncoder encoder) {
        this.repo = repo;
        this.peritoService = peritoService;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return repo.findAllByOrderByRolAscUsernameAsc();
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long id) {
        return repo.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + id));
    }

    public Usuario registrar(UsuarioForm form) {
        String username = form.getUsername().trim().toLowerCase();
        if (repo.existsByUsernameIgnoreCase(username)) {
            throw new ReglaNegocioException("username", "Ese nombre de usuario ya está registrado");
        }
        Usuario u = new Usuario(username, encoder.encode(form.getPassword()), form.getNombreCompleto().trim(), form.getRol());
        if (form.getRol() == Rol.PERITO) {
            if (form.getPeritoId() == null) {
                throw new ReglaNegocioException("peritoId", "Seleccione el perito al que pertenece la cuenta");
            }
            var perito = peritoService.obtener(form.getPeritoId());
            if (!perito.isActivo()) {
                throw new ReglaNegocioException("peritoId", "El perito seleccionado está inactivo");
            }
            u.setPerito(perito);
        }
        return repo.save(u);
    }

    public Usuario cambiarEstado(Long id, String usuarioActual) {
        Usuario u = obtener(id);
        if (u.getUsername().equalsIgnoreCase(usuarioActual)) {
            throw new ReglaNegocioException(null, "No puede desactivar su propia cuenta");
        }
        u.setActivo(!u.isActivo());
        return u;
    }
}
