package proyecto_isw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import proyecto_isw.model.enums.CategoriaReporte;
import proyecto_isw.model.enums.EstadoReporte;
import proyecto_isw.model.enums.VisibilidadReporte;

@Entity
@Table(name = "reportes")
@NoArgsConstructor
@Getter
@Setter
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CategoriaReporte categoria;

    @Column(nullable = false)
    private String ubicacion;

    @Column
    private String rutaFotoPublicacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VisibilidadReporte visibilidad;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReporte estado;

    // Alumno que creó el reporte.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alumno_id", nullable = false)
    private Alumno alumno;

    // Departamento responsable; 
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departamento_id")
    private Departamento departamento;

    // Comentarios asociados al reporte.
    @OneToMany(mappedBy = "reporte")
    private List<Comentario> comentarios = new ArrayList<>();

    // Lista de votos asociados al reporte.
    @OneToMany(mappedBy = "reporte")
    private List<Voto> votos = new ArrayList<>();

    // Notificaciones asociadas al reporte.
    @OneToMany(mappedBy = "reporte")
    private List<Notificacion> notificaciones = new ArrayList<>();

    // Datos temporales utilizados para mostrar las tarjetas.
    @Transient
    private long votosPositivos;

    @Transient
    private long votosNegativos;

    @Transient
    private long cantidadComentarios;

    @Transient
    private Integer votoDelAlumno;

    // Asigna fecha y estado inicial antes de guardar el registro.
    @PrePersist
    public void inicializarReporte() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
        if (estado == null) {
            estado = EstadoReporte.PENDIENTE;
        }
    }

    // Devuelve la fecha de creación en formato dd/MM/yyyy HH:mm.
    public String getFechaCreacionFormateada() {
        if (fechaCreacion == null) {
            return "";
        }
        return fechaCreacion.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}
