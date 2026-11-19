package proyecto_isw.repository;

import proyecto_isw.model.Alumno;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlumnoRepository extends JpaRepository<Alumno, Long> {
    Alumno findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByBoleta(String boleta);
}
