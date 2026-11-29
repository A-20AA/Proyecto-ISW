package proyecto_isw.controller;

import java.util.HashMap;
import java.util.LinkedHashMap;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import proyecto_isw.model.Administrador;
import proyecto_isw.model.Alumno;
import proyecto_isw.model.Comentario;
import proyecto_isw.model.Departamento;
import proyecto_isw.model.Notificacion;
import proyecto_isw.model.Reporte;
import proyecto_isw.model.enums.CategoriaReporte;
import proyecto_isw.model.enums.EstadoReporte;
import proyecto_isw.repository.AdministradorRepository;
import proyecto_isw.repository.AlumnoRepository;
import proyecto_isw.repository.ComentarioRepository;
import proyecto_isw.repository.DepartamentoRepository;
import proyecto_isw.repository.NotificacionRepository;
import proyecto_isw.repository.ReporteRepository;
import proyecto_isw.repository.VotoRepository;

@Controller
@RequestMapping("/administrador")
public class AdministradorController {

    @Autowired
    private AdministradorRepository administradorRepository;

    @Autowired
    private AlumnoRepository alumnoRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private DepartamentoRepository departamentoRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private ReporteRepository reporteRepository;

    @Autowired
    private VotoRepository votoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Método GET para mostrar el panel principal y las secciones del administrador
    @GetMapping("/inicio")
    public String inicioAdministrador(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            return "redirect:/login";
        }

        // Obtener todos los reportes ordenados del más reciente al más antiguo
        List<Reporte> reportes = reporteRepository.findAll().stream()
            .sorted((a, b) -> {
                if (a.getFechaCreacion() == null && b.getFechaCreacion() == null) return 0;
                if (a.getFechaCreacion() == null) return 1;
                if (b.getFechaCreacion() == null) return -1;
                return b.getFechaCreacion().compareTo(a.getFechaCreacion());
            })
            .toList();

        // Obtener todos los departamentos y alumnos registrados
        List<Departamento> departamentos = departamentoRepository.findAll();
        List<Alumno> alumnos = alumnoRepository.findAll();

        // Calcular métricas generales del dashboard
        long totalReportes = reportes.size();
        long totalPendientes = reporteRepository.countByEstado(EstadoReporte.PENDIENTE);
        long totalAsignados = reporteRepository.countByEstado(EstadoReporte.ASIGNADO);
        long totalSolucionados = reporteRepository.countByEstado(EstadoReporte.SOLUCIONADO);
        long totalRechazados = reporteRepository.countByEstado(EstadoReporte.RECHAZADO);
        long totalDepartamentos = departamentos.size();
        long totalAlumnos = alumnos.size();

        // Construir datos para la gráfica de reportes por categoría
        Map<String, Long> conteoPorCategoria = new LinkedHashMap<>();
        for (CategoriaReporte categoria : CategoriaReporte.values()) {
            conteoPorCategoria.put(categoria.getEtiqueta(), reporteRepository.countByCategoria(categoria));
        }

        // Construir datos para la gráfica de reportes por estado
        Map<String, Long> conteoPorEstado = new LinkedHashMap<>();
        for (EstadoReporte estado : EstadoReporte.values()) {
            conteoPorEstado.put(estado.name(), reporteRepository.countByEstado(estado));
        }

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("administrador", administrador);
        model.addAttribute("reportes", reportes);
        model.addAttribute("departamentos", departamentos);
        model.addAttribute("alumnos", alumnos);
        model.addAttribute("totalReportes", totalReportes);
        model.addAttribute("totalPendientes", totalPendientes);
        model.addAttribute("totalAsignados", totalAsignados);
        model.addAttribute("totalSolucionados", totalSolucionados);
        model.addAttribute("totalRechazados", totalRechazados);
        model.addAttribute("totalDepartamentos", totalDepartamentos);
        model.addAttribute("totalAlumnos", totalAlumnos);
        model.addAttribute("conteoPorCategoria", conteoPorCategoria);
        model.addAttribute("conteoPorEstado", conteoPorEstado);

        // Mostrar la vista principal del administrador
        return "administrador-inicio";
    }

    // Método GET para mostrar el detalle de un reporte
    @GetMapping("/reporte/{id}")
    public String informacionReporte(
            @PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            return "redirect:/login";
        }

        // Buscar el reporte por su ID y redirigir si no existe
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            redirectAttributes.addFlashAttribute("error", "El reporte no existe.");
            return "redirect:/administrador/inicio";
        }

        // Obtener los comentarios del reporte en orden cronológico y los departamentos disponibles
        List<Comentario> comentarios = comentarioRepository.findByReporteIdOrderByFechaAsc(id);
        List<Departamento> departamentos = departamentoRepository.findAll();

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("administrador", administrador);
        model.addAttribute("reporte", reporte);
        model.addAttribute("comentarios", comentarios);
        model.addAttribute("departamentos", departamentos);
        model.addAttribute("cantidadVotosPositivos", votoRepository.countByReporteIdAndPositivo(id, true));
        model.addAttribute("cantidadVotosNegativos", votoRepository.countByReporteIdAndPositivo(id, false));

        // Mostrar la vista de detalle del reporte para el administrador
        return "administrador-infoReporte";
    }

    // Método POST para asignar un departamento a un reporte y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/asignar-departamento")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> asignarDepartamento(
            @PathVariable Long id,
            @RequestParam Long departamentoId,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // No permitir reasignar reportes que ya están cerrados
        if (reporte.getEstado() == EstadoReporte.SOLUCIONADO
                || reporte.getEstado() == EstadoReporte.RECHAZADO) {
            respuesta.put("error", "Este reporte ya está cerrado y no puede modificarse.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Buscar el departamento seleccionado
        Departamento departamento = departamentoRepository.findById(departamentoId).orElse(null);
        if (departamento == null) {
            respuesta.put("error", "El departamento seleccionado no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Asignar el departamento y actualizar el estado a ASIGNADO si estaba PENDIENTE
        reporte.setDepartamento(departamento);
        boolean cambioEstado = false;
        if (reporte.getEstado() == EstadoReporte.PENDIENTE) {
            reporte.setEstado(EstadoReporte.ASIGNADO);
            cambioEstado = true;
        }
        reporteRepository.save(reporte);

        // Notificar al alumno autor del reporte
        Alumno autorReporte = reporte.getAlumno();
        if (autorReporte != null) {
            String mensaje = cambioEstado
                ? "Tu reporte \"" + reporte.getTitulo() + "\" fue asignado al departamento " + departamento.getNombre() + " y cambió a estado ASIGNADO."
                : "Tu reporte \"" + reporte.getTitulo() + "\" fue asignado al departamento " + departamento.getNombre() + ".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con el departamento y estado actualizados
        respuesta.put("asignado", true);
        respuesta.put("departamentoId", departamento.getId());
        respuesta.put("departamentoNombre", departamento.getNombre());
        respuesta.put("estado", reporte.getEstado().name());
        respuesta.put("mensaje", "Departamento asignado correctamente.");

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para cambiar el estado de un reporte y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/estado")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cambiarEstadoReporte(
            @PathVariable Long id,
            @RequestParam EstadoReporte estado,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // No permitir modificar reportes que ya están cerrados
        if (reporte.getEstado() == EstadoReporte.SOLUCIONADO
                || reporte.getEstado() == EstadoReporte.RECHAZADO) {
            respuesta.put("error", "Este reporte ya está cerrado y no admite cambios de estado.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Exigir departamento asignado si el reporte pasa a estado ASIGNADO
        if (estado == EstadoReporte.ASIGNADO && reporte.getDepartamento() == null) {
            respuesta.put("error", "Debes asignar un departamento antes de marcar el reporte como ASIGNADO.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Actualizar el estado del reporte
        reporte.setEstado(estado);
        reporteRepository.save(reporte);

        // Notificar al alumno autor del reporte
        Alumno autorReporte = reporte.getAlumno();
        if (autorReporte != null) {
            String mensaje = "El estado de tu reporte \"" + reporte.getTitulo() + "\" cambió a " + estado.name() + ".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con el nuevo estado
        respuesta.put("actualizado", true);
        respuesta.put("estado", estado.name());
        respuesta.put("mensaje", "Estado actualizado a " + estado.name() + ".");

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para agregar un comentario como administrador y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/comentar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> agregarComentario(
            @PathVariable Long id,
            @RequestParam(required = false) String contenido,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // No permitir nuevos comentarios en reportes cerrados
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

        // Crear y guardar el comentario asociado al administrador y al reporte
        Comentario comentario = new Comentario();
        comentario.setContenido(contenido.trim());
        comentario.setAdministrador(administrador);
        comentario.setReporte(reporte);
        comentarioRepository.save(comentario);

        // Notificar al alumno autor del reporte
        Alumno autorReporte = reporte.getAlumno();
        if (autorReporte != null) {
            String mensaje = "El administrador comentó en tu reporte \"" + reporte.getTitulo() + "\".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con los datos del comentario y el total actualizado
        respuesta.put("comentarioId", comentario.getId());
        respuesta.put("esPropio", true);
        respuesta.put("autor", administrador.getUsername() + " (Administrador)");
        respuesta.put("iniciales", obtenerIniciales(administrador.getUsername()));
        respuesta.put("contenido", comentario.getContenido());
        respuesta.put("fecha", comentario.getFechaFormateada());
        respuesta.put("cantidadComentarios", comentarioRepository.countByReporteId(id));

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para eliminar un comentario propio del administrador y devolver el resultado en JSON
    @PostMapping("/comentario/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarComentario(
            @PathVariable Long id,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el comentario por su ID
        Comentario comentario = comentarioRepository.findById(id).orElse(null);
        if (comentario == null) {
            respuesta.put("error", "El comentario no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que el comentario pertenezca al administrador en sesión
        if (comentario.getAdministrador() == null || !comentario.getAdministrador().getId().equals(administrador.getId())) {
            respuesta.put("error", "Solo puedes eliminar tus propios comentarios.");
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

    // Método POST para eliminar un reporte y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarReporte(
            @PathVariable Long id,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Guardar estado previo del reporte para actualizar métricas en la vista
        EstadoReporte estadoPrevio = reporte.getEstado();

        // Eliminar registros dependientes antes de borrar el reporte
        notificacionRepository.deleteAll(notificacionRepository.findByReporteId(reporte.getId()));
        comentarioRepository.deleteAll(comentarioRepository.findByReporteIdOrderByFechaAsc(reporte.getId()));
        votoRepository.deleteAll(votoRepository.findByReporteId(reporte.getId()));
        reporteRepository.delete(reporte);

        // Construir la respuesta JSON con el resultado y totales actualizados
        respuesta.put("eliminado", true);
        respuesta.put("reporteId", id);
        respuesta.put("estadoPrevio", estadoPrevio != null ? estadoPrevio.name() : null);
        respuesta.put("totalReportes", reporteRepository.count());
        respuesta.put("totalPendientes", reporteRepository.countByEstado(EstadoReporte.PENDIENTE));
        respuesta.put("totalAsignados", reporteRepository.countByEstado(EstadoReporte.ASIGNADO));
        respuesta.put("totalSolucionados", reporteRepository.countByEstado(EstadoReporte.SOLUCIONADO));
        respuesta.put("totalRechazados", reporteRepository.countByEstado(EstadoReporte.RECHAZADO));
        respuesta.put("mensaje", "Reporte eliminado correctamente.");

        return ResponseEntity.ok(respuesta);
    }

    // Método GET para mostrar el formulario de registro de departamento
    @GetMapping("/departamentos/registrar")
    public String mostrarRegistrarDepartamento(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            return "redirect:/login";
        }

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("administrador", administrador);

        // Mostrar la vista de registro de departamento
        return "administrador-registrarDepartamento";
    }

    // Método POST para registrar un nuevo departamento
    @PostMapping("/departamentos/registrar")
    public String registrarDepartamento(
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            @RequestParam String username,
            @RequestParam String password,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            return "redirect:/login";
        }

        // Validar que los campos obligatorios no estén vacíos
        if (nombre.trim().isEmpty() || username.trim().isEmpty() || password.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "El nombre, usuario y contraseña del departamento son obligatorios.");
            return "redirect:/administrador/departamentos/registrar";
        }

        // Verificar si el nombre del departamento ya está registrado
        if (departamentoRepository.existsByNombre(nombre.trim())) {
            redirectAttributes.addFlashAttribute("error", "Ya existe un departamento con ese nombre.");
            return "redirect:/administrador/departamentos/registrar";
        }

        // Verificar si el nombre de usuario ya está registrado
        if (departamentoRepository.existsByUsername(username.trim())) {
            redirectAttributes.addFlashAttribute("error", "El nombre de usuario del departamento ya está registrado.");
            return "redirect:/administrador/departamentos/registrar";
        }

        // Crear y guardar el nuevo departamento
        Departamento departamento = new Departamento();
        departamento.setNombre(nombre.trim());
        departamento.setDescripcion(descripcion != null ? descripcion.trim() : null);
        departamento.setUsername(username.trim());
        departamento.setPassword(passwordEncoder.encode(password));
        departamentoRepository.save(departamento);

        // Enviar mensaje de confirmación y volver al panel del administrador
        redirectAttributes.addFlashAttribute("success", "Departamento registrado correctamente.");
        return "redirect:/administrador/inicio";
    }

    // Método GET para mostrar el formulario de edición de un departamento
    @GetMapping("/departamento/{id}/editar")
    public String mostrarEditarDepartamento(
            @PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            return "redirect:/login";
        }

        // Buscar el departamento por su ID
        Departamento departamento = departamentoRepository.findById(id).orElse(null);
        if (departamento == null) {
            redirectAttributes.addFlashAttribute("error", "El departamento no existe.");
            return "redirect:/administrador/inicio";
        }

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("administrador", administrador);
        model.addAttribute("departamento", departamento);

        // Mostrar la vista de edición de departamento
        return "administrador-editarDepartamento";
    }

    // Método POST para actualizar los datos de un departamento
    @PostMapping("/departamento/{id}/editar")
    public String editarDepartamento(
            @PathVariable Long id,
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            @RequestParam String username,
            @RequestParam(required = false) String password,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            return "redirect:/login";
        }

        // Buscar el departamento por su ID
        Departamento departamento = departamentoRepository.findById(id).orElse(null);
        if (departamento == null) {
            redirectAttributes.addFlashAttribute("error", "El departamento no existe.");
            return "redirect:/administrador/inicio";
        }

        // Validar campos obligatorios
        if (nombre.trim().isEmpty() || username.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "El nombre y el usuario del departamento son obligatorios.");
            return "redirect:/administrador/departamento/" + id + "/editar";
        }

        // Verificar unicidad de nombre si cambió
        if (!departamento.getNombre().equalsIgnoreCase(nombre.trim())
                && departamentoRepository.existsByNombre(nombre.trim())) {
            redirectAttributes.addFlashAttribute("error", "Ya existe otro departamento con ese nombre.");
            return "redirect:/administrador/departamento/" + id + "/editar";
        }

        // Verificar unicidad de username si cambió
        if (!departamento.getUsername().equalsIgnoreCase(username.trim())
                && departamentoRepository.existsByUsername(username.trim())) {
            redirectAttributes.addFlashAttribute("error", "Ese nombre de usuario ya está en uso.");
            return "redirect:/administrador/departamento/" + id + "/editar";
        }

        // Actualizar los datos del departamento
        departamento.setNombre(nombre.trim());
        departamento.setDescripcion(descripcion != null ? descripcion.trim() : null);
        departamento.setUsername(username.trim());

        // Actualizar contraseña únicamente si se proporciona una nueva
        if (password != null && !password.trim().isEmpty()) {
            departamento.setPassword(passwordEncoder.encode(password));
        }

        // Guardar cambios en la base de datos
        departamentoRepository.save(departamento);

        // Enviar mensaje de confirmación y volver al panel del administrador
        redirectAttributes.addFlashAttribute("success", "Departamento actualizado correctamente.");
        return "redirect:/administrador/inicio";
    }

    // Método POST para eliminar un departamento, desvincular relaciones y devolver JSON
    @PostMapping("/departamento/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarDepartamento(
            @PathVariable Long id,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el departamento por su ID
        Departamento departamento = departamentoRepository.findById(id).orElse(null);
        if (departamento == null) {
            respuesta.put("error", "El departamento no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Desvincular el departamento de los reportes asignados antes de eliminarlo
        for (Reporte reporte : reporteRepository.findAll()) {
            if (reporte.getDepartamento() != null && reporte.getDepartamento().getId().equals(id)) {
                reporte.setDepartamento(null);
                reporteRepository.save(reporte);
            }
        }

        // Desvincular el departamento de los comentarios realizados antes de eliminarlo
        for (Comentario comentario : comentarioRepository.findAll()) {
            if (comentario.getDepartamento() != null && comentario.getDepartamento().getId().equals(id)) {
                comentario.setDepartamento(null);
                comentarioRepository.save(comentario);
            }
        }

        // Eliminar el departamento de la base de datos
        departamentoRepository.delete(departamento);

        // Construir la respuesta JSON con el resultado y total actualizado
        respuesta.put("eliminado", true);
        respuesta.put("departamentoId", id);
        respuesta.put("totalDepartamentos", departamentoRepository.count());
        respuesta.put("mensaje", "Departamento eliminado correctamente.");

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para eliminar una cuenta de alumno, sus dependencias y devolver JSON
    @PostMapping("/alumno/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarAlumno(
            @PathVariable Long id,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de administrador
        Administrador administrador = obtenerAdminSesion(session);
        if (administrador == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el alumno por su ID
        Alumno alumno = alumnoRepository.findById(id).orElse(null);
        if (alumno == null) {
            respuesta.put("error", "El alumno no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Eliminar votos y comentarios emitidos por el alumno en cualquier reporte
        votoRepository.deleteAll(votoRepository.findByAlumnoId(id));
        comentarioRepository.deleteAll(comentarioRepository.findByAlumnoId(id));

        // Eliminar los reportes creados por el alumno y las dependencias de cada uno
        List<Reporte> reportesAlumno = reporteRepository.findByAlumnoId(id);
        for (Reporte reporte : reportesAlumno) {
            Long reporteId = reporte.getId();
            notificacionRepository.deleteAll(notificacionRepository.findByReporteId(reporteId));
            comentarioRepository.deleteAll(comentarioRepository.findByReporteIdOrderByFechaAsc(reporteId));
            votoRepository.deleteAll(votoRepository.findByReporteId(reporteId));
            reporteRepository.delete(reporte);
        }

        // Eliminar notificaciones asociadas al alumno
        notificacionRepository.deleteAll(notificacionRepository.obtenerPorAlumnoId(id));

        // Eliminar al alumno de la base de datos
        alumnoRepository.delete(alumno);

        // Construir la respuesta JSON con los contadores actualizados
        respuesta.put("eliminado", true);
        respuesta.put("alumnoId", id);
        respuesta.put("totalAlumnos", alumnoRepository.count());
        respuesta.put("totalReportes", reporteRepository.count());
        respuesta.put("totalPendientes", reporteRepository.countByEstado(EstadoReporte.PENDIENTE));
        respuesta.put("totalAsignados", reporteRepository.countByEstado(EstadoReporte.ASIGNADO));
        respuesta.put("totalSolucionados", reporteRepository.countByEstado(EstadoReporte.SOLUCIONADO));
        respuesta.put("totalRechazados", reporteRepository.countByEstado(EstadoReporte.RECHAZADO));
        respuesta.put("mensaje", "Alumno eliminado correctamente.");

        return ResponseEntity.ok(respuesta);
    }

    // Método para verificar la sesión del administrador
    private Administrador obtenerAdminSesion(HttpSession session) {

        // Recuperamos el usuario y rol de la sesión
        Object usuario = session.getAttribute("usuario");
        String rol = (String) session.getAttribute("rol");

        // Verificamos si la sesión está activa y si el usuario es un administrador
        if (usuario == null || !"ADMINISTRADOR".equals(rol)) {
            return null;
        }

        // Convierte el objeto usuario a Administrador
        Administrador adminSesion = (Administrador) usuario;

        // Consulta y retorna el administrador actualizado desde la base de datos
        return administradorRepository.findById(adminSesion.getId()).orElse(null);
    }

    // Registrar una notificación dirigida al alumno destinatario
    private void crearNotificacionAlumno(Alumno destinatario, Reporte reporte, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setAlumno(destinatario);
        notificacion.setReporte(reporte);
        notificacion.setMensaje(mensaje);
        notificacionRepository.save(notificacion);
    }

    // Obtener iniciales de respaldo para avatares sin foto
    private String obtenerIniciales(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return "AD";
        }
        String limpio = texto.trim();
        return limpio.substring(0, Math.min(2, limpio.length())).toUpperCase();
    }
}
