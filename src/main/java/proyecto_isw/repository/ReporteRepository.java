package proyecto_isw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import proyecto_isw.model.Reporte;
import proyecto_isw.model.enums.CategoriaReporte;
import proyecto_isw.model.enums.EstadoReporte;
import proyecto_isw.model.enums.VisibilidadReporte;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    // Obtiene todos los reportes creados por un alumno.
    List<Reporte> findByAlumnoId(Long alumnoId);

    // Obtiene los reportes del alumno con sus relaciones principales.
    @Query("""
        SELECT r FROM Reporte r
        JOIN FETCH r.alumno
        LEFT JOIN FETCH r.departamento
        WHERE r.alumno.id = :alumnoId
        ORDER BY r.fechaCreacion DESC
    """)
    List<Reporte> obtenerReportesAlumno(@Param("alumnoId") Long alumnoId);

    // Obtiene el feed público.
    @Query("""
        SELECT r FROM Reporte r
        JOIN FETCH r.alumno
        LEFT JOIN FETCH r.departamento
        WHERE r.visibilidad = :visibilidad
        AND r.estado <> :rechazado
        ORDER BY r.fechaCreacion DESC
    """)
    List<Reporte> obtenerReportesPublicos(
        @Param("visibilidad") VisibilidadReporte visibilidad,
        @Param("rechazado") EstadoReporte rechazado
    );

    // Obtiene un reporte con sus relaciones.
    @Query("""
        SELECT r FROM Reporte r
        JOIN FETCH r.alumno
        LEFT JOIN FETCH r.departamento
        WHERE r.id = :id
    """)
    Optional<Reporte> obtenerReportePorId(@Param("id") Long id);

    // Filtra y obtiene los reportes que coinciden con un estado específico.
    List<Reporte> findByEstado(EstadoReporte estado);

    // Cuenta el total de reportes según su estado.
    long countByEstado(EstadoReporte estado);

    // Cuenta el total de reportes por categoría.
    long countByCategoria(CategoriaReporte categoria);

    // Cuenta el total de reportes según su nivel de visibilidad.
    long countByVisibilidad(VisibilidadReporte visibilidad);
}
