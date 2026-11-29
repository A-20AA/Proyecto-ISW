package proyecto_isw.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import proyecto_isw.model.Departamento;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {
    Optional<Departamento> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByNombre(String nombre);
}
