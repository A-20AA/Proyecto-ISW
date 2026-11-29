package proyecto_isw.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import proyecto_isw.model.Administrador;

public interface AdministradorRepository extends JpaRepository<Administrador, Long> {
    Optional<Administrador> findByUsername(String username);
    boolean existsByUsername(String username);
}
