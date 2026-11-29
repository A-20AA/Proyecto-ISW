package proyecto_isw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "votos",
    // Evita que un mismo alumno vote más de una vez en el mismo reporte.
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_voto_alumno_reporte",
            columnNames = {"alumno_id", "reporte_id"}
        )
    }
)
@NoArgsConstructor
@Getter
@Setter
public class Voto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // true representa voto positivo y false voto negativo.
    @Column(nullable = false)
    private boolean positivo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // Alumno que emitió el voto.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alumno_id", nullable = false)
    private Alumno alumno;

    // Reporte al que pertenece el voto.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporte_id", nullable = false)
    private Reporte reporte;

    // Asigna la fecha y hora actual antes de guardar el voto.
    @PrePersist
    public void inicializarFecha() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }
}
