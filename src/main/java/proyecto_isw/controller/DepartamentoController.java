package proyecto_isw.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import proyecto_isw.model.Alumno;
import proyecto_isw.model.Comentario;
import proyecto_isw.model.Departamento;
import proyecto_isw.model.Notificacion;
import proyecto_isw.model.Reporte;
import proyecto_isw.model.enums.EstadoReporte;
import proyecto_isw.repository.ComentarioRepository;
import proyecto_isw.repository.DepartamentoRepository;
import proyecto_isw.repository.NotificacionRepository;
import proyecto_isw.repository.ReporteRepository;
import proyecto_isw.repository.VotoRepository;

@Controller
@RequestMapping("/departamento")
public class DepartamentoController {

    @Autowired
    private DepartamentoRepository departamentoRepository;

    @Autowired
    private ReporteRepository reporteRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private VotoRepository votoRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Método GET para mostrar el panel principal, estadísticas y reportes del departamento
    @GetMapping("/inicio")
    public String inicioDepartamento(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            return "redirect:/login";
        }

        // Obtener los reportes asignados al departamento ordenados del más reciente al más antiguo
        List<Reporte> reportesDepartamento = reporteRepository.findAll().stream()
            .filter(r -> r.getDepartamento() != null && r.getDepartamento().getId().equals(departamento.getId()))
            .sorted((a, b) -> {
                if (a.getFechaCreacion() == null && b.getFechaCreacion() == null) return 0;
                if (a.getFechaCreacion() == null) return 1;
                if (b.getFechaCreacion() == null) return -1;
                return b.getFechaCreacion().compareTo(a.getFechaCreacion());
            })
            .toList();

        // Separar reportes por estado para las tablas de la sección de reportes
        List<Reporte> reportesAsignados = reportesDepartamento.stream()
            .filter(r -> r.getEstado() == EstadoReporte.ASIGNADO)
            .toList();

        List<Reporte> reportesSolucionados = reportesDepartamento.stream()
            .filter(r -> r.getEstado() == EstadoReporte.SOLUCIONADO)
            .toList();

        List<Reporte> reportesRechazados = reportesDepartamento.stream()
            .filter(r -> r.getEstado() == EstadoReporte.RECHAZADO)
            .toList();

        // Calcular estadísticas del dashboard para el departamento
        long totalAsignados = reportesAsignados.size();
        long totalSolucionados = reportesSolucionados.size();
        long totalRechazados = reportesRechazados.size();
        long totalReportesAtendidos = totalAsignados + totalSolucionados + totalRechazados;

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("departamento", departamento);
        model.addAttribute("reportesAsignados", reportesAsignados);
        model.addAttribute("reportesSolucionados", reportesSolucionados);
        model.addAttribute("reportesRechazados", reportesRechazados);
        model.addAttribute("totalReportesAtendidos", totalReportesAtendidos);
        model.addAttribute("totalAsignados", totalAsignados);
        model.addAttribute("totalSolucionados", totalSolucionados);
        model.addAttribute("totalRechazados", totalRechazados);

        // Mostrar la vista principal del departamento
        return "departamento-inicio";
    }

    // Método GET para mostrar el formulario de edición de datos del departamento
    @GetMapping("/editar-datos")
    public String mostrarEditarDatos(HttpSession session, Model model) {

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            return "redirect:/login";
        }

        // Enviar los datos del departamento a la vista
        model.addAttribute("departamento", departamento);

        // Mostrar la vista de edición de datos del departamento
        return "departamento-editarDatos";
    }

    // Método POST para actualizar los datos del departamento
    @PostMapping("/editar-datos")
    public String editarDatos(
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            @RequestParam String username,
            @RequestParam(required = false) String password,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            return "redirect:/login";
        }

        // Validar campos obligatorios
        if (nombre.trim().isEmpty() || username.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "El nombre y el nombre de usuario son obligatorios.");
            return "redirect:/departamento/editar-datos";
        }

        // Verificar unicidad del nombre si cambió
        if (!departamento.getNombre().equalsIgnoreCase(nombre.trim())
                && departamentoRepository.existsByNombre(nombre.trim())) {
            redirectAttributes.addFlashAttribute("error", "Ya existe otro departamento con ese nombre.");
            return "redirect:/departamento/editar-datos";
        }

        // Verificar unicidad del username si cambió
        if (!departamento.getUsername().equalsIgnoreCase(username.trim())
                && departamentoRepository.existsByUsername(username.trim())) {
            redirectAttributes.addFlashAttribute("error", "Ese nombre de usuario ya está registrado.");
            return "redirect:/departamento/editar-datos";
        }

        // Actualizar los datos del departamento
        departamento.setNombre(nombre.trim());
        departamento.setDescripcion(descripcion != null ? descripcion.trim() : null);
        departamento.setUsername(username.trim());

        // Actualizar contraseña únicamente si se proporciona una nueva
        if (password != null && !password.trim().isEmpty()) {
            departamento.setPassword(passwordEncoder.encode(password));
        }

        // Guardar cambios y actualizar sesión
        departamentoRepository.save(departamento);
        session.setAttribute("usuario", departamento);

        // Enviar mensaje de confirmación y redirigir
        redirectAttributes.addFlashAttribute("success", "Los datos del departamento se actualizaron correctamente.");
        return "redirect:/departamento/editar-datos";
    }

    // Método POST para eliminar la cuenta del departamento y desvincular relaciones
    @PostMapping("/eliminar")
    @Transactional
    public String eliminarDepartamento(
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            return "redirect:/login";
        }

        Long departamentoId = departamento.getId();

        // Desvincular el departamento de los reportes asignados
        for (Reporte reporte : reporteRepository.findAll()) {
            if (reporte.getDepartamento() != null && reporte.getDepartamento().getId().equals(departamentoId)) {
                reporte.setDepartamento(null);
                reporteRepository.save(reporte);
            }
        }

        // Desvincular el departamento de los comentarios realizados
        for (Comentario comentario : comentarioRepository.findAll()) {
            if (comentario.getDepartamento() != null && comentario.getDepartamento().getId().equals(departamentoId)) {
                comentario.setDepartamento(null);
                comentarioRepository.save(comentario);
            }
        }

        // Eliminar el departamento e invalidar la sesión
        departamentoRepository.delete(departamento);
        session.invalidate();

        redirectAttributes.addFlashAttribute("success", "La cuenta del departamento ha sido eliminada.");
        return "redirect:/login";
    }

    // Método GET para mostrar los detalles de un reporte asignado al departamento
    @GetMapping("/reporte/{id}")
    public String informacionReporte(
            @PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            return "redirect:/login";
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            redirectAttributes.addFlashAttribute("error", "El reporte no existe.");
            return "redirect:/departamento/inicio";
        }

        // Verificar que el reporte esté asignado a este departamento
        if (reporte.getDepartamento() == null || !reporte.getDepartamento().getId().equals(departamento.getId())) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para consultar este reporte.");
            return "redirect:/departamento/inicio";
        }

        // Obtener los comentarios del reporte en orden cronológico
        List<Comentario> comentarios = comentarioRepository.findByReporteIdOrderByFechaAsc(id);

        // Preparar los datos que se mostrarán en la vista
        model.addAttribute("departamento", departamento);
        model.addAttribute("reporte", reporte);
        model.addAttribute("comentarios", comentarios);
        model.addAttribute("cantidadVotosPositivos", votoRepository.countByReporteIdAndPositivo(id, true));
        model.addAttribute("cantidadVotosNegativos", votoRepository.countByReporteIdAndPositivo(id, false));

        // Mostrar la vista de detalle del reporte para el departamento
        return "departamento-infoReporte";
    }

    // Método POST para cambiar el estado de un reporte asignado al departamento y devolver JSON
    @PostMapping("/reporte/{id}/estado")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cambiarEstadoReporte(
            @PathVariable Long id,
            @RequestParam EstadoReporte estado,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que el reporte pertenezca al departamento en sesión
        if (reporte.getDepartamento() == null || !reporte.getDepartamento().getId().equals(departamento.getId())) {
            respuesta.put("error", "No tienes permiso para modificar este reporte.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuesta);
        }

        // No permitir modificar reportes que ya están cerrados
        if (reporte.getEstado() == EstadoReporte.SOLUCIONADO
                || reporte.getEstado() == EstadoReporte.RECHAZADO) {
            respuesta.put("error", "Este reporte ya está cerrado y no admite cambios de estado.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Validar que el estado seleccionado sea válido para la gestión del departamento
        if (estado != EstadoReporte.ASIGNADO
                && estado != EstadoReporte.SOLUCIONADO
                && estado != EstadoReporte.RECHAZADO) {
            respuesta.put("error", "Estado no permitido para el departamento.");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // Actualizar el estado del reporte
        reporte.setEstado(estado);
        reporteRepository.save(reporte);

        // Notificar al alumno autor del reporte
        Alumno autorReporte = reporte.getAlumno();
        if (autorReporte != null) {
            String mensaje = "El departamento " + departamento.getNombre()
                + " actualizó el estado de tu reporte \"" + reporte.getTitulo()
                + "\" a " + estado.name() + ".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con el nuevo estado
        respuesta.put("actualizado", true);
        respuesta.put("estado", estado.name());
        respuesta.put("mensaje", "Estado actualizado a " + estado.name() + ".");

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para agregar un comentario como departamento y devolver el resultado en JSON
    @PostMapping("/reporte/{id}/comentar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> agregarComentario(
            @PathVariable Long id,
            @RequestParam(required = false) String contenido,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el reporte por su ID
        Reporte reporte = reporteRepository.obtenerReportePorId(id).orElse(null);
        if (reporte == null) {
            respuesta.put("error", "El reporte no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que el reporte pertenezca al departamento en sesión
        if (reporte.getDepartamento() == null || !reporte.getDepartamento().getId().equals(departamento.getId())) {
            respuesta.put("error", "No tienes permiso para comentar en este reporte.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuesta);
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

        // Crear y guardar el comentario asociado al departamento y al reporte
        Comentario comentario = new Comentario();
        comentario.setContenido(contenido.trim());
        comentario.setDepartamento(departamento);
        comentario.setReporte(reporte);
        comentarioRepository.save(comentario);

        // Notificar al alumno autor del reporte
        Alumno autorReporte = reporte.getAlumno();
        if (autorReporte != null) {
            String mensaje = "El departamento " + departamento.getNombre()
                + " comentó en tu reporte \"" + reporte.getTitulo() + "\".";
            crearNotificacionAlumno(autorReporte, reporte, mensaje);
        }

        // Construir la respuesta JSON con los datos del comentario y el total actualizado
        respuesta.put("comentarioId", comentario.getId());
        respuesta.put("esPropio", true);
        respuesta.put("autor", departamento.getNombre() + " (Departamento)");
        respuesta.put("contenido", comentario.getContenido());
        respuesta.put("fecha", comentario.getFechaFormateada());
        respuesta.put("cantidadComentarios", comentarioRepository.countByReporteId(id));

        return ResponseEntity.ok(respuesta);
    }

    // Método POST para eliminar un comentario propio del departamento y devolver el resultado en JSON
    @PostMapping("/comentario/{id}/eliminar")
    @Transactional
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarComentario(
            @PathVariable Long id,
            HttpSession session) {

        // Mapa que almacenará la respuesta JSON
        Map<String, Object> respuesta = new HashMap<>();

        // Verificar que existe una sesión activa de departamento
        Departamento departamento = obtenerDepartamentoSesion(session);
        if (departamento == null) {
            respuesta.put("error", "Sesión no válida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
        }

        // Buscar el comentario por su ID
        Comentario comentario = comentarioRepository.findById(id).orElse(null);
        if (comentario == null) {
            respuesta.put("error", "El comentario no existe.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
        }

        // Verificar que el comentario pertenezca al departamento en sesión
        if (comentario.getDepartamento() == null || !comentario.getDepartamento().getId().equals(departamento.getId())) {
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

    // Método para verificar la sesión del departamento
    private Departamento obtenerDepartamentoSesion(HttpSession session) {

        // Recuperamos el usuario y rol de la sesión
        Object usuario = session.getAttribute("usuario");
        String rol = (String) session.getAttribute("rol");

        // Verificamos si la sesión está activa y si el usuario es un departamento
        if (usuario == null || !"DEPARTAMENTO".equals(rol)) {
            return null;
        }

        // Convierte el objeto usuario a Departamento
        Departamento departamentoSesion = (Departamento) usuario;

        // Consulta y retorna el departamento actualizado desde la base de datos
        return departamentoRepository.findById(departamentoSesion.getId()).orElse(null);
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
