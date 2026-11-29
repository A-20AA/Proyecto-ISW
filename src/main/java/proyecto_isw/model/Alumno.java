package proyecto_isw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity  
@Table(name = "alumnos")
@NoArgsConstructor
@Getter 
@Setter
public class Alumno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellidos;

    @Column(nullable = false, unique = true)
    private String boleta;

    @Column(nullable = false)
    private String carrera;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true)
    private String correo;

    @Column
    private String telefono;

    @Column
    private String rutaArchivoCredencial;

    @Column
    private String rutaFotoPerfil;

    // Reportes creados por el alumno.
    @OneToMany(mappedBy = "alumno")
    private List<Reporte> reportes = new ArrayList<>();

    // Comentarios realizados por el alumno.
    @OneToMany(mappedBy = "alumno")
    private List<Comentario> comentarios = new ArrayList<>();

    // Votos emitidos por el alumno.
    @OneToMany(mappedBy = "alumno")
    private List<Voto> votos = new ArrayList<>();

    // Avisos de actividad en los reportes del alumno.
    @OneToMany(mappedBy = "alumno")
    private List<Notificacion> notificaciones = new ArrayList<>();
}
