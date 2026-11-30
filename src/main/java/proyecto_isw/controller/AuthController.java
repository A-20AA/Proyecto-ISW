package proyecto_isw.controller;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import proyecto_isw.model.Administrador;
import proyecto_isw.model.Alumno;
import proyecto_isw.model.Departamento;
import proyecto_isw.repository.AdministradorRepository;
import proyecto_isw.repository.AlumnoRepository;
import proyecto_isw.repository.DepartamentoRepository;

@Controller
public class AuthController {

    @Autowired
    private AdministradorRepository administradorRepository;

    @Autowired
    private AlumnoRepository alumnoRepository;

    @Autowired
    private DepartamentoRepository departamentoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Definir la ruta de acceso principal
    @GetMapping("/")
    public String root() {
        return "index";
    }

    // Mostrar la página de inicio de sesión
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // Iniciar sesión 
    @PostMapping("/login")
    public String login(@RequestParam String usuario, @RequestParam String password, HttpSession session, Model model) {

        // Buscar al alumno en la base de datos mediante su nombre de usuario
        Alumno alumno = alumnoRepository.findByUsername(usuario).orElse(null);
        if (alumno != null && passwordEncoder.matches(password, alumno.getPassword())) {
            session.setAttribute("usuario", alumno); 
            session.setAttribute("rol", "ALUMNO");
            return "redirect:/alumno/inicio";
        } 

        // Buscar al administrador en la base de datos mediante su nombre de usuario
        Administrador administrador = administradorRepository.findByUsername(usuario).orElse(null);
        if (administrador != null && passwordEncoder.matches(password, administrador.getPassword())) {
            session.setAttribute("usuario", administrador);
            session.setAttribute("rol", "ADMINISTRADOR");
            return "redirect:/administrador/inicio";
        }

        // Buscar al departamento en la base de datos mediante su nombre de usuario
        Departamento departamento = departamentoRepository.findByUsername(usuario).orElse(null);
        if (departamento != null && passwordEncoder.matches(password, departamento.getPassword())) {
            session.setAttribute("usuario", departamento);
            session.setAttribute("rol", "DEPARTAMENTO");
            return "redirect:/departamento/inicio";
        }

        // Mostrar un mensaje de error si los datos ingresados son incorrectos 
        model.addAttribute("error", "Usuario o contraseña incorrectos");
        return "login";
    }

    // Cerrar sesión
    @PostMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {

        // Destruye la sesión actual y borra los datos del usuario
        session.invalidate(); 

        // Mostrar un mensaje de confirmación al cerrar la sesión correctamente
        redirectAttributes.addFlashAttribute("success", "Has cerrado sesión correctamente.");
        return "redirect:/login";
    }
}
