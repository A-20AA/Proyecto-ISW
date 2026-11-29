package proyecto_isw.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import proyecto_isw.model.Voto;

public interface VotoRepository extends JpaRepository<Voto, Long> {

    // Busca el voto emitido por un alumno específico en un reporte.
    Optional<Voto> findByAlumnoIdAndReporteId(Long alumnoId, Long reporteId);

    // Obtiene todos los votos emitidos por un alumno.
    List<Voto> findByAlumnoId(Long alumnoId);

    // Obtiene todos los votos asociados a un reporte.
    List<Voto> findByReporteId(Long reporteId);

    // Cuenta el total de votos positivos (true) o negativos (false) de un reporte.
    long countByReporteIdAndPositivo(Long reporteId, boolean positivo);

    // Verifica si un alumno ya ha votado en un reporte específico.
    boolean existsByAlumnoIdAndReporteId(Long alumnoId, Long reporteId);
}
