package proyecto_isw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyecto_isw.model.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    // Obtiene las notificaciones de un alumno ordenadas de la más reciente a la más antigua.
    @Query("""
        SELECT n FROM Notificacion n
        LEFT JOIN FETCH n.reporte
        WHERE n.alumno.id = :alumnoId
        ORDER BY n.fechaCreacion DESC
    """)
    List<Notificacion> obtenerPorAlumnoId(@Param("alumnoId") Long alumnoId);

    // Obtiene todas las notificaciones asociadas a un reporte.
    List<Notificacion> findByReporteId(Long reporteId);

    // Cuenta las notificaciones no leídas de un alumno.
    long countByAlumnoIdAndLeidaFalse(Long alumnoId);

    // Marca todas las notificaciones de un alumno como leídas.
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("""
        UPDATE Notificacion n
        SET n.leida = true
        WHERE n.alumno.id = :alumnoId AND n.leida = false
    """)
    void marcarTodasComoLeidas(@Param("alumnoId") Long alumnoId);
}
