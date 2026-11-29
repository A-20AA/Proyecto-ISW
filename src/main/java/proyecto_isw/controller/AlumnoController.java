package proyecto_isw.controller;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import proyecto_isw.model.Alumno;
import proyecto_isw.model.Comentario;
import proyecto_isw.model.Notificacion;
import proyecto_isw.model.Reporte;
import proyecto_isw.model.Voto;
import proyecto_isw.model.enums.CategoriaReporte;
import proyecto_isw.model.enums.EstadoReporte;
import proyecto_isw.model.enums.VisibilidadReporte;
import proyecto_isw.repository.AlumnoRepository;
import proyecto_isw.repository.ComentarioRepository;
import proyecto_isw.repository.NotificacionRepository;
import proyecto_isw.repository.ReporteRepository;
import proyecto_isw.repository.VotoRepository;
import proyecto_isw.service.FileUploadService;

@Controller
@RequestMapping("/alumno")
public class AlumnoController {

    @Autowired
    private AlumnoRepository alumnoRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private ReporteRepository reporteRepository;

    @Autowired
    private VotoRepository votoRepository;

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

        // Verificar si el correo ya está registrado
        if (alumnoRepository.existsByCorreo(correo)) {
            redirectAttributes.addFlashAttribute("error", "El correo ya está registrado");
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

    // Método GET para mostrar la página principal del alumno
    @GetMapping("/inicio")
    public String inicioAlumnos(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CategoriaReporte categoria,
            HttpSession session, 
            Model model) {
        
        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Obtener los reportes públicos (no rechazados) del más reciente al más antiguo
        List<Reporte> reportes = reporteRepository
            .obtenerReportesPublicos(VisibilidadReporte.PUBLICO, EstadoReporte.RECHAZADO);

        // Filtrar por categoría si se seleccionó una
        if (categoria != null) {
            reportes = reportes.stream().filter(r -> r.getCategoria() == categoria).toList();
        }

        // Filtrar por texto de búsqueda en título, descripción o ubicación
        String terminoBusqueda = (q != null) ? q.trim() : "";
        if (!terminoBusqueda.isEmpty()) {
            String filtroLower = terminoBusqueda.toLowerCase();
            reportes = reportes.stream()
                .filter(r -> (r.getTitulo() != null && r.getTitulo().toLowerCase().contains(filtroLower))
                || (r.getDescripcion() != null && r.getDescripcion().toLowerCase().contains(filtroLower))
                || (r.getUbicacion() != null && r.getUbicacion().toLowerCase().contains(filtroLower)))
                .toList();
        }

        // Obtener los totales de interacción y el voto actual del alumno en cada reporte
        obtenerMetricasReportes(reportes, alumno.getId());

        // Obtener las notificaciones del alumno y el total de no leídas
        List<Notificacion> notificaciones = notificacionRepository.obtenerPorAlumnoId(alumno.getId());
        long noLeidas = notificacionRepository.countByAlumnoIdAndLeidaFalse(alumno.getId());

        // Preparar los datos que se mostrarán en la vista 
        model.addAttribute("alumno", alumno);
        model.addAttribute("reportes", reportes);
        model.addAttribute("categorias", CategoriaReporte.values());
        model.addAttribute("busqueda", terminoBusqueda);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("notificaciones", notificaciones);
        model.addAttribute("noLeidas", noLeidas);
        
        // Mostrar la vista de inicio del alumno
        return "alumno-inicio";
    }

    // Método GET para mostrar el formulario de edición del perfil
    @GetMapping("/editar-perfil")
    public String editarPerfil(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Enviar los datos del alumno a la vista
        model.addAttribute("alumno", alumno);

        // Mostrar la vista de edición de perfil
        return "alumno-editarPerfil";
    }

    // Método POST para actualizar la foto de perfil del alumno 
    @PostMapping("/editar-perfil/foto")
    public String actualizarFotoPerfil(
            @RequestParam(required = false) MultipartFile fotoAlumno,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Validar que se haya seleccionado un archivo de imagen
        if (fotoAlumno == null || fotoAlumno.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Debes seleccionar una foto de perfil.");
            return "redirect:/alumno/editar-perfil";
        }

        // Guardar la nueva foto de perfil y actualizar la ruta en el alumno
        try {
            String nombreArchivo = "foto_perfil_" + alumno.getUsername();
            String rutaFotoPerfil = fileUploadService.guardarArchivo(fotoAlumno, "alumnos", alumno.getUsername(), nombreArchivo);
            alumno.setRutaFotoPerfil(rutaFotoPerfil);
        } catch (IOException | InvalidPathException e) {
            redirectAttributes.addFlashAttribute("error", "Error al guardar la imagen: " + e.getMessage());
            return "redirect:/alumno/editar-perfil";
        }

        // Guardar los cambios del alumno en la base de datos
        alumnoRepository.save(alumno);

        // Actualizar los datos almacenados en la sesión
        session.setAttribute("usuario", alumno);

        // Enviar mensaje de confirmación y redirigir al perfil
        redirectAttributes.addFlashAttribute("success", "Foto de perfil actualizada correctamente.");
        return "redirect:/alumno/editar-perfil";
    }

    // Método POST para actualizar los datos del alumno
    @PostMapping("/editar-perfil/datos")
    public String actualizarDatos(
            @RequestParam String nombre,
            @RequestParam String apellidos,
            @RequestParam String carrera,
            @RequestParam(required = false) String password,
            @RequestParam String correo,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) MultipartFile archivoCredencial,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Validar que el correo no pertenezca a otro alumno
        if (alumnoRepository.existsByCorreoAndIdNot(correo.trim(), alumno.getId())) {
            redirectAttributes.addFlashAttribute("error", "El correo electrónico ya está registrado.");
            return "redirect:/alumno/editar-perfil";
        }

        // Actualizar los datos personales y académicos del alumno
        alumno.setNombre(nombre.trim());
        alumno.setApellidos(apellidos.trim());
        alumno.setCarrera(carrera.trim());

        // Actualizar contraseña únicamente si se proporciona una nueva
        if (password != null && !password.trim().isEmpty()) {
            alumno.setPassword(passwordEncoder.encode(password));
        }

        // Actualizar los datos de contacto del alumno
        alumno.setCorreo(correo.trim());
        alumno.setTelefono(telefono != null ? telefono.trim() : null);

        // Actualizar credencial si se proporciona un nuevo archivo
        if (archivoCredencial != null && !archivoCredencial.isEmpty()) {
            try {
                String nombreArchivo = "credencial_" + alumno.getUsername();
                String rutaArchivo = fileUploadService.guardarArchivo(archivoCredencial, "alumnos", alumno.getUsername(), nombreArchivo);
                alumno.setRutaArchivoCredencial(rutaArchivo);
            } catch (IOException | InvalidPathException e) {
                redirectAttributes.addFlashAttribute("error", "Error al guardar la credencial: " + e.getMessage());
                return "redirect:/alumno/editar-perfil";
            }
        }

        // Guardar los cambios del alumno en la base de datos
        alumnoRepository.save(alumno);

        // Actualizar los datos almacenados en la sesión
        session.setAttribute("usuario", alumno);

        // Enviar mensaje de confirmación y redirigir al perfil
        redirectAttributes.addFlashAttribute("success", "Tus datos se actualizaron correctamente.");
        return "redirect:/alumno/editar-perfil";
    }

    // Método POST para eliminar la cuenta del alumno 
    @PostMapping("/eliminar-cuenta")
    @Transactional
    public String eliminarCuenta(
            @RequestParam(required = false) String confirmar,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Exigir confirmación explícita antes de borrar la cuenta
        if (confirmar == null || !"SI".equalsIgnoreCase(confirmar.trim())) {
            redirectAttributes.addFlashAttribute("error", "Debes escribir SI para confirmar la eliminación de tu cuenta.");
            return "redirect:/alumno/editar-perfil";
        }

        Long alumnoId = alumno.getId();

        // Eliminar votos y comentarios emitidos por el alumno en cualquier reporte
        votoRepository.deleteAll(votoRepository.findByAlumnoId(alumnoId));
        comentarioRepository.deleteAll(comentarioRepository.findByAlumnoId(alumnoId));

        // Eliminar los reportes creados por el alumno y las dependencias de cada uno
        List<Reporte> reportesAlumno = reporteRepository.findByAlumnoId(alumnoId);
        for (Reporte reporte : reportesAlumno) {
            Long reporteId = reporte.getId();
            notificacionRepository.deleteAll(notificacionRepository.findByReporteId(reporteId));
            comentarioRepository.deleteAll(comentarioRepository.findByReporteIdOrderByFechaAsc(reporteId));
            votoRepository.deleteAll(votoRepository.findByReporteId(reporteId));
            reporteRepository.delete(reporte);
        }

        // Eliminar notificaciones asociadas al alumno
        notificacionRepository.deleteAll(notificacionRepository.obtenerPorAlumnoId(alumnoId));

        // Eliminar al alumno e invalidar su sesión
        alumnoRepository.delete(alumno);
        session.invalidate();

        redirectAttributes.addFlashAttribute("success", "Tu cuenta ha sido eliminada.");
        return "redirect:/login";
    }

    // Método GET para mostrar el formulario de creación de reportes
    @GetMapping("/crear-reporte")
    public String crearReporte(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Preparar los datos que se mostrarán en la vista 
        model.addAttribute("alumno", alumno);
        model.addAttribute("categorias", CategoriaReporte.values());
        model.addAttribute("visibilidades", VisibilidadReporte.values());

        // Mostrar la vista de creación de reportes
        return "alumno-crearReporte";
    }

    // Método POST para registrar un reporte
    @PostMapping("/crear-reporte")
    public String registrarReporte(
            @RequestParam String titulo,
            @RequestParam String descripcion,
            @RequestParam CategoriaReporte categoria,
            @RequestParam String ubicacion,
            @RequestParam VisibilidadReporte visibilidad,
            @RequestParam(required = false) MultipartFile foto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Validar que los campos obligatorios no contengan solo espacios en blanco
        if (titulo.trim().isEmpty() || descripcion.trim().isEmpty() || ubicacion.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Todos los campos obligatorios deben contener información.");
            return "redirect:/alumno/crear-reporte";
        }

        // Crear y asignar los datos del nuevo reporte
        Reporte reporte = new Reporte();
        reporte.setTitulo(titulo.trim());
        reporte.setDescripcion(descripcion.trim());
        reporte.setCategoria(categoria);
        reporte.setUbicacion(ubicacion.trim());
        reporte.setVisibilidad(visibilidad);
        reporte.setEstado(EstadoReporte.PENDIENTE);
        reporte.setAlumno(alumno);

        // Guardar fotografía del reporte si se proporciona una
        try {
            if (foto != null && !foto.isEmpty()) {
                String nombreArchivo = "reporte_" + System.currentTimeMillis();
                String rutaFoto = fileUploadService.guardarArchivo(foto, "reportes", alumno.getUsername(), nombreArchivo);
                reporte.setRutaFotoPublicacion(rutaFoto);
            }
        } catch (IOException | InvalidPathException e) {
            redirectAttributes.addFlashAttribute("error", "No fue posible guardar la fotografía: " + e.getMessage());
            return "redirect:/alumno/crear-reporte";
        }

        // Guardar el reporte en la base de datos
        reporteRepository.save(reporte);

        // Enviar mensaje de confirmación y redirigir a los reportes del alumno
        redirectAttributes.addFlashAttribute("success", "Tu reporte fue registrado correctamente.");
        return "redirect:/alumno/verReportes";
    }

    // Método GET para mostrar los reportes creados por el alumno
    @GetMapping("/verReportes")
    public String verReportes(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Obtener los reportes del alumno ordenados del más reciente al más antiguo
        List<Reporte> reportes = reporteRepository
            .obtenerReportesAlumno(alumno.getId());

        // Obtener los totales de interacción y el voto actual del alumno en cada reporte
        obtenerMetricasReportes(reportes, alumno.getId());

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("alumno", alumno);
        model.addAttribute("reportes", reportes);
 
        // Mostrar la vista de reportes del alumno
        return "alumno-verReportes";
    }

    // Método GET para mostrar los detalles de un reporte
    @GetMapping("/reporte/{id}")
    public String informacionReporte(
            @PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Buscar el reporte por su ID y redirigir si no existe
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            return "redirect:/alumno/verReportes";
        }

        // Un alumno solamente puede consultar sus reportes privados y los reportes públicos
        if (reporte.getVisibilidad() == VisibilidadReporte.PRIVADO
                && !reporte.getAlumno().getId().equals(alumno.getId())) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para consultar este reporte.");
            return "redirect:/alumno/inicio";
        }

        // Identificar si el alumno en sesión ya votó en este reporte
        votoRepository.findByAlumnoIdAndReporteId(alumno.getId(), reporte.getId())
            .ifPresent(voto -> reporte.setVotoDelAlumno(voto.isPositivo() ? 1 : -1));

        // Obtener los comentarios del reporte en orden cronológico
        List<Comentario> comentarios = comentarioRepository.findByReporteIdOrderByFechaAsc(id);

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("alumno", alumno);
        model.addAttribute("reporte", reporte);
        model.addAttribute("comentarios", comentarios);
        model.addAttribute("cantidadVotosPositivos", votoRepository.countByReporteIdAndPositivo(id, true));
        model.addAttribute("cantidadVotosNegativos", votoRepository.countByReporteIdAndPositivo(id, false));
        model.addAttribute("categorias", CategoriaReporte.values());
        model.addAttribute("visibilidades", VisibilidadReporte.values());

        // Mostrar la vista de detalle del reporte
        return "alumno-infoReporte";
    }

    // Método POST para editar un reporte 
    @PostMapping("/reporte/{id}/editar")
    @Transactional
    public String editarReporte(
            @PathVariable Long id,
            @RequestParam String titulo,
            @RequestParam String descripcion,
            @RequestParam CategoriaReporte categoria,
            @RequestParam String ubicacion,
            @RequestParam VisibilidadReporte visibilidad,
            @RequestParam(required = false) MultipartFile foto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Buscar el reporte por su ID y redirigir si no existe
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            redirectAttributes.addFlashAttribute("error", "El reporte no existe.");
            return "redirect:/alumno/verReportes";
        }

        // Verificar que el reporte pertenezca al alumno en sesión
        if (reporte.getAlumno() == null || !reporte.getAlumno().getId().equals(alumno.getId())) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para editar este reporte.");
            return "redirect:/alumno/reporte/" + id;
        }

        // Permitir editar únicamente reportes en estado PENDIENTE
        if (reporte.getEstado() != EstadoReporte.PENDIENTE) {
            redirectAttributes.addFlashAttribute("error", "Solo puedes editar reportes en estado PENDIENTE.");
            return "redirect:/alumno/reporte/" + id;
        }

        // Validar que los campos obligatorios no contengan solo espacios en blanco
        if (titulo.trim().isEmpty() || descripcion.trim().isEmpty() || ubicacion.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Todos los campos obligatorios deben contener información.");
            return "redirect:/alumno/reporte/" + id;
        }

        // Actualizar los datos editables del reporte
        reporte.setTitulo(titulo.trim());
        reporte.setDescripcion(descripcion.trim());
        reporte.setCategoria(categoria);
        reporte.setUbicacion(ubicacion.trim());
        reporte.setVisibilidad(visibilidad);

        // Actualizar la fotografía del reporte si se proporciona una nueva
        try {
            if (foto != null && !foto.isEmpty()) {
                String nombreArchivo = "reporte_" + System.currentTimeMillis();
                String rutaFoto = fileUploadService.guardarArchivo(foto, "reportes", alumno.getUsername(), nombreArchivo);
                reporte.setRutaFotoPublicacion(rutaFoto);
            }
        } catch (IOException | InvalidPathException e) {
            redirectAttributes.addFlashAttribute("error", "No fue posible actualizar la fotografía: " + e.getMessage());
            return "redirect:/alumno/reporte/" + id;
        }

        // Guardar los cambios del reporte en la base de datos
        reporteRepository.save(reporte);

        // Enviar mensaje de confirmación y volver al detalle del reporte
        redirectAttributes.addFlashAttribute("success", "Reporte actualizado correctamente.");
        return "redirect:/alumno/reporte/" + id;
    }

    // Método POST para eliminar un reporte 
    @PostMapping("/reporte/{id}/eliminar")
    @Transactional
    public String eliminarReporte(
            @PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            return "redirect:/login";
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            redirectAttributes.addFlashAttribute("error", "El reporte no existe.");
            return "redirect:/alumno/verReportes";
        }

        // Verificar que el reporte pertenezca al alumno en sesión
        if (reporte.getAlumno() == null || !reporte.getAlumno().getId().equals(alumno.getId())) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para eliminar este reporte.");
            return "redirect:/alumno/verReportes";
        }

        // Permitir eliminar únicamente reportes en estado PENDIENTE
        if (reporte.getEstado() != EstadoReporte.PENDIENTE) {
            redirectAttributes.addFlashAttribute("error", "Solo puedes eliminar reportes que estén en estado PENDIENTE.");
            return "redirect:/alumno/reporte/" + id;
        }

        // Eliminar registros dependientes antes de borrar el reporte
        notificacionRepository.deleteAll(notificacionRepository.findByReporteId(reporte.getId()));
        comentarioRepository.deleteAll(comentarioRepository.findByReporteIdOrderByFechaAsc(reporte.getId()));
        votoRepository.deleteAll(votoRepository.findByReporteId(reporte.getId()));
        reporteRepository.delete(reporte);

        // Enviar mensaje de confirmación y volver a la lista de reportes del alumno
        redirectAttributes.addFlashAttribute("success", "Reporte eliminado correctamente.");
        return "redirect:/alumno/verReportes";
    }

    // Método POST para marcar como leídas las notificaciones y devolver el resultado en JSON
    @PostMapping("/notificaciones/leer")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> marcarNotificacionesLeidas(HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Obtener las notificaciones del alumno y marcar las no leídas como leídas
        List<Notificacion> notificaciones = notificacionRepository.obtenerPorAlumnoId(alumno.getId());
        for (Notificacion notificacion : notificaciones) {
            if (!notificacion.isLeida()) {
                notificacion.setLeida(true);
            }
        }
        notificacionRepository.saveAll(notificaciones);

        // Construir la respuesta JSON con el contador actualizado
        respuesta.put("noLeidas", 0);
        return ResponseEntity.ok(respuesta);
    }

    // Método POST para eliminar una notificación individual y devolver el resultado en JSON
    @PostMapping("/notificaciones/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarNotificacion(@PathVariable Long id, HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar la notificación por su ID
        Notificacion notificacion = notificacionRepository.findById(id).orElse(null);
        if (notificacion == null) {
            respuesta.put("error", "La notificación no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que la notificación pertenezca al alumno en sesión
        if (notificacion.getAlumno() == null || !notificacion.getAlumno().getId().equals(alumno.getId())) {
            respuesta.put("error", "No tienes permiso para eliminar esta notificación.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuesta);
        }

        // Eliminar la notificación de la base de datos
        notificacionRepository.delete(notificacion);

        // Recalcular notificaciones no leídas y restantes del alumno
        List<Notificacion> restantes = notificacionRepository.obtenerPorAlumnoId(alumno.getId());
        long noLeidas = restantes.stream().filter(n -> !n.isLeida()).count();

        // Construir la respuesta JSON con el estado actualizado
        respuesta.put("eliminada", true);
        respuesta.put("notificacionId", id);
        respuesta.put("noLeidas", noLeidas);
        respuesta.put("vacia", restantes.isEmpty());

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para eliminar todas las notificaciones y devolver el resultado en JSON
    @PostMapping("/notificaciones/eliminar-todas")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarTodasLasNotificaciones(HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Obtener todas las notificaciones del alumno y eliminarlas
        List<Notificacion> notificaciones = notificacionRepository.obtenerPorAlumnoId(alumno.getId());
        if (!notificaciones.isEmpty()) {
            notificacionRepository.deleteAll(notificaciones);
        }

        // Construir la respuesta JSON con el contador actualizado
        respuesta.put("eliminadas", true);
        respuesta.put("noLeidas", 0);
        respuesta.put("vacia", true);

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para gestionar el voto de un alumno y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/votar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> votar(
            @PathVariable Long id,
            @RequestParam boolean positivo,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID 
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // No permitir votar en reportes privados
        if (reporte.getVisibilidad() == VisibilidadReporte.PRIVADO) {
            respuesta.put("error", "No se permite votar en reportes privados.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // No permitir votar en reportes cerrados
        if (reporte.getEstado() == EstadoReporte.SOLUCIONADO
                || reporte.getEstado() == EstadoReporte.RECHAZADO) {
            respuesta.put("error", "Este reporte ya no permite votaciones.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Consultar si el alumno ya registró un voto previo en este reporte
        Voto voto = votoRepository.findByAlumnoIdAndReporteId(alumno.getId(), id).orElse(null);

        // Variables de control para la notificación y el voto final
        boolean notificarVoto = false;
        int votoActual = 0;

        if (voto == null) {
            // Registrar un nuevo voto si aún no existe
            voto = new Voto();
            voto.setAlumno(alumno);
            voto.setReporte(reporte);
            voto.setPositivo(positivo);
            votoRepository.save(voto);
            notificarVoto = true;
            votoActual = positivo ? 1 : -1;
        } else if (voto.isPositivo() == positivo) {
            // Eliminar el voto si el alumno vuelve a pulsar la misma opción
            votoRepository.delete(voto);
            votoActual = 0;
        } else {
            // Actualizar el sentido del voto si el alumno cambió de opinión
            voto.setPositivo(positivo);
            votoRepository.save(voto);
            notificarVoto = true;
            votoActual = positivo ? 1 : -1;
        }

        // Notificar al autor del reporte si otro alumno emitió o cambió su voto
        Alumno autorReporte = reporte.getAlumno();
        if (notificarVoto && autorReporte != null && !autorReporte.getId().equals(alumno.getId())) {
            String tipoVoto = positivo ? "un voto positivo" : "un voto negativo";
            String mensaje = alumno.getNombre() + " " + alumno.getApellidos() + " dio " + tipoVoto + " en tu reporte \"" + reporte.getTitulo() + "\".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con los contadores y el estado del voto del alumno actualizados
        respuesta.put("votosPositivos", votoRepository.countByReporteIdAndPositivo(id, true));
        respuesta.put("votosNegativos", votoRepository.countByReporteIdAndPositivo(id, false));
        respuesta.put("votoDelAlumno", votoActual);

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para agregar un comentario a un reporte y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/comentar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> agregarComentario(
            @PathVariable Long id,
            @RequestParam(required = false) String contenido,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID 
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que el alumno tenga permiso para comentar en reportes privados
        if (reporte.getVisibilidad() == VisibilidadReporte.PRIVADO
                && !reporte.getAlumno().getId().equals(alumno.getId())) {
            respuesta.put("error", "No tienes permiso para comentar en este reporte.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuesta);
        }

        // No permitir comentarios en reportes cerrados
        if (reporte.getEstado() == EstadoReporte.SOLUCIONADO
                || reporte.getEstado() == EstadoReporte.RECHAZADO) {
            respuesta.put("error", "Este reporte ya no permite nuevos comentarios.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Validar que el comentario no esté vacío ni contenga solo espacios
        if (contenido == null || contenido.trim().isEmpty()) {
            respuesta.put("error", "El comentario no puede estar vacío.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Validar que el comentario no exceda el límite permitido
        if (contenido.trim().length() > 1000) {
            respuesta.put("error", "El comentario no puede superar los 1000 caracteres.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Crear y guardar el nuevo comentario asociado al alumno y al reporte
        Comentario comentario = new Comentario();
        comentario.setContenido(contenido.trim());
        comentario.setAlumno(alumno);
        comentario.setReporte(reporte);
        comentarioRepository.save(comentario);

        // Notificar al autor del reporte si otro alumno comentó
        Alumno autorReporte = reporte.getAlumno();
        if (autorReporte != null && !autorReporte.getId().equals(alumno.getId())) {
            String mensaje = alumno.getNombre() + " " + alumno.getApellidos() + " comentó en tu reporte \"" + reporte.getTitulo() + "\".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con los datos del nuevo comentario y el total actualizado
        respuesta.put("comentarioId", comentario.getId());
        respuesta.put("esPropio", true);
        respuesta.put("autor", alumno.getNombre() + " " + alumno.getApellidos());
        respuesta.put("contenido", comentario.getContenido());
        respuesta.put("fecha", comentario.getFechaFormateada());
        respuesta.put("cantidadComentarios", comentarioRepository.countByReporteId(id));

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para eliminar un comentario y devolver el resultado en JSON
    @PostMapping("/comentario/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarComentario(
            @PathVariable Long id,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de alumno
        Alumno alumno = obtenerAlumnoSesion(session);
        if (alumno == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el comentario por su ID
        Comentario comentario = comentarioRepository.findById(id).orElse(null);
        if (comentario == null) {
            respuesta.put("error", "El comentario no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que el comentario pertenezca al alumno en sesión
        if (comentario.getAlumno() == null || !comentario.getAlumno().getId().equals(alumno.getId())) {
            respuesta.put("error", "No tienes permiso para eliminar este comentario.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuesta);
        }

        // Guardar el ID del reporte antes de eliminar para recalcular el total de comentarios
        Long reporteId = comentario.getReporte().getId();

        // Eliminar el comentario de la base de datos
        comentarioRepository.delete(comentario);

        // Construir la respuesta JSON con el total actualizado de comentarios
        respuesta.put("eliminado", true);
        respuesta.put("comentarioId", id);
        respuesta.put("cantidadComentarios", comentarioRepository.countByReporteId(reporteId));

        return ResponseEntity.ok(respuesta);
    }

    // Método para verificar la sesión del alumno
    private Alumno obtenerAlumnoSesion(HttpSession session) {
        
        // Recuperamos el usuario y rol de la sesión
        Object usuario = session.getAttribute("usuario");
        String rol = (String) session.getAttribute("rol");

        // Verificamos si la sesión está activa y si el usuario es un alumno
        if (usuario == null || !"ALUMNO".equals(rol)) {
            return null;
        }

        // Convierte el objeto usuario a Alumno
        Alumno alumnoSesion = (Alumno) usuario;

        // Consulta y retorna el alumno actualizado desde la base de datos
        return alumnoRepository.findById(alumnoSesion.getId()).orElse(null);
    }

    // Completar los datos de interacción de cada reporte para la vista
    private void obtenerMetricasReportes(List<Reporte> reportes, Long alumnoId) {
        for (Reporte reporte : reportes) {

            // Calcular el total de comentarios y votos de cada reporte
            reporte.setCantidadComentarios(comentarioRepository.countByReporteId(reporte.getId()));
            reporte.setVotosPositivos(votoRepository.countByReporteIdAndPositivo(reporte.getId(), true));
            reporte.setVotosNegativos(votoRepository.countByReporteIdAndPositivo(reporte.getId(), false));

            // Identificar si el alumno en sesión ya votó en este reporte
            votoRepository.findByAlumnoIdAndReporteId(alumnoId, reporte.getId())
                .ifPresent(voto -> reporte.setVotoDelAlumno(voto.isPositivo() ? 1 : -1));
        }
    }

    // Registrar una notificación dirigida al alumno destinatario
    private void crearNotificacionAlumno(Alumno destinatario, Reporte reporte, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setAlumno(destinatario);
        notificacion.setReporte(reporte);
        notificacion.setMensaje(mensaje);
        notificacionRepository.save(notificacion);
    }
}
