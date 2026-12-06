package pe.laforse.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.laforse.web.entity.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    List<Usuario> findAllByOrderByRolAscUsernameAsc();
}
