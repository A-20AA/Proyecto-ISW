package proyecto_isw.controller;

import proyecto_isw.model.Alumno;
import proyecto_isw.repository.AlumnoRepository;
import proyecto_isw.service.FileUploadService;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/alumno")
public class AlumnoController {

    @Autowired
    private AlumnoRepository alumnoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private FileUploadService fileUploadService;

    // Método GET que devuelve la página de registro de Alumnos
    @GetMapping("/registro")
    public String mostrarRegistroAlumnos() {
        return "alumno-registro";
    }

    //Método POST para registrar un Alumno
    @PostMapping("/registro")
    public String registrarAlumno(
        @RequestParam String nombre,
        @RequestParam String apellidos,
        @RequestParam String boleta,
        @RequestParam String carrera,
        @RequestParam String username,
        @RequestParam String password,
        @RequestParam String correo,
        @RequestParam String telefono,
        @RequestParam(required = false) MultipartFile archivoCredencial,  
        RedirectAttributes redirectAttributes) {

        // Verificar si el nombre de usuario ya está registrado
        if (alumnoRepository.existsByUsername(username)) {
            redirectAttributes.addFlashAttribute("error", "El nombre de usuario ya está registrado");
            return "redirect:/alumno/registro";
        }

        // Verificar si la boleta ya está registrada
        if (alumnoRepository.existsByBoleta(boleta)) {
            redirectAttributes.addFlashAttribute("error", "La boleta ya está registrada");
            return "redirect:/alumno/registro";
        }

        // Crea un nuevo objeto Alumno con los datos
        Alumno alumno = new Alumno();
        alumno.setNombre(nombre);
        alumno.setApellidos(apellidos);
        alumno.setBoleta(boleta);
        alumno.setCarrera(carrera);
        alumno.setUsername(username);
        alumno.setPassword(passwordEncoder.encode(password));
        alumno.setCorreo(correo);
        alumno.setTelefono(telefono);
        
        try {
            if (archivoCredencial != null && !archivoCredencial.isEmpty()) {
                String nombreArchivo = "credencial_" + username;
                String rutaArchivoCredencial = fileUploadService.guardarArchivo(archivoCredencial, "alumnos", username, nombreArchivo);
                alumno.setRutaArchivoCredencial(rutaArchivoCredencial);
            }
        } catch (IOException | InvalidPathException e) {
            redirectAttributes.addFlashAttribute("error", "Error al guardar los documentos: " + e.getMessage());
            return "redirect:/alumno/registro";
        }

        // Guarda el nuevo alumno en la base de datos
        alumnoRepository.save(alumno);

        // Enviar un mensaje de éxito al completar el registro
        redirectAttributes.addFlashAttribute("success", "¡Tu cuenta ha sido registrada correctamente!");

        // Redirigir a la página de inicio de sesión
        return "redirect:/login";
    }

    // Método GET que devuelve la página principal del Alumno
    @GetMapping("/inicio")
    public String inicioAlumnos(HttpSession session, Model model) {

        // Recuperamos el usuario y rol de la sesión
        Object usuario = session.getAttribute("usuario");
        String rol = (String) session.getAttribute("rol");

        // Verificamos si la sesión está activa y si el usuario es un alumno
        if (usuario == null || !"ALUMNO".equals(rol)) {
            return "redirect:/login"; 
        }

        // Convierte el objeto usuario a Alumno
        Alumno alumno = (Alumno) usuario;

        // Agregamos el alumno al modelo para mostrar información en la vista
        model.addAttribute("alumno", alumno);
 
        // Retornar la página principal del Alumno
        return "alumno-inicio"; 
    }
}
