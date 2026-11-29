package proyecto_isw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import proyecto_isw.model.Comentario;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    // Obtiene los comentarios con su autor en orden cronológico.
    @Query("""
        SELECT c FROM Comentario c
        LEFT JOIN FETCH c.alumno
        LEFT JOIN FETCH c.administrador
        LEFT JOIN FETCH c.departamento
        WHERE c.reporte.id = :reporteId
        ORDER BY c.fecha ASC
    """)
    List<Comentario> findByReporteIdOrderByFechaAsc(@Param("reporteId") Long reporteId);

    // Obtiene todos los comentarios escritos por un alumno.
    List<Comentario> findByAlumnoId(Long alumnoId);

    // Cuenta el total de comentarios asociados a un reporte.
    long countByReporteId(Long reporteId);
}
