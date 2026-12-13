package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.ConfiguracionPomodoroData;
import madstodolist.dto.TareaData;
import madstodolist.model.Estado;
import madstodolist.service.ConfiguracionPomodoroService;
import madstodolist.service.TareaService;
import madstodolist.service.TiempoFormatter;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ConcentracionController {

    @Autowired
    private TareaService tareaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ConfiguracionPomodoroService configuracionPomodoroService;

    @Autowired
    private ManagerUserSession managerUserSession;

    @GetMapping("/tareas/{id}/concentracion")
    public String concentracion(@PathVariable(value = "id") Long idTarea, Model model) {
        Long idUsuario = managerUserSession.usuarioLogeado();
        TareaData tarea = tareaService.findById(idTarea);

        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        if (idUsuario == null || !idUsuario.equals(tarea.getUsuarioId())) {
            throw new UsuarioNoLogeadoException();
        }
        if (tarea.getEstado() == Estado.DONE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La tarea ya está terminada");
        }

        ConfiguracionPomodoroData configuracionPomodoro =
                configuracionPomodoroService.obtenerConfiguracion(idUsuario);
        int duracionMinutos = tarea.getDuracionMinutos() != null
                ? tarea.getDuracionMinutos()
                : configuracionPomodoro.getMinutosTrabajo();

        model.addAttribute("tarea", tarea);
        model.addAttribute("usuarioLogueado", usuarioService.findById(tarea.getUsuarioId()));
        model.addAttribute("configuracionPomodoro", configuracionPomodoro);
        model.addAttribute("duracionMinutos", duracionMinutos);
        model.addAttribute("duracionPorDefecto", tarea.getDuracionMinutos() == null);
        model.addAttribute("duracionTexto", TiempoFormatter.formatearMinutos(duracionMinutos));
        return "concentracion";
    }

    @PostMapping("/tareas/{id}/concentracion/iniciar")
    public String iniciarConcentracion(@PathVariable(value = "id") Long idTarea,
            RedirectAttributes flash) {
        Long idUsuario = managerUserSession.usuarioLogeado();
        TareaData tarea = tareaService.findById(idTarea);

        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        if (idUsuario == null || !idUsuario.equals(tarea.getUsuarioId())) {
            throw new UsuarioNoLogeadoException();
        }
        if (tarea.getEstado() != Estado.TODO) {
            flash.addFlashAttribute("error", "Solo se puede iniciar la concentración de una tarea por hacer");
            return "redirect:/tareas/" + idTarea;
        }

        tareaService.cambiaEstadoTarea(idTarea, Estado.IN_PROGRESS);
        return "redirect:/tareas/" + idTarea + "/concentracion?nueva=1";
    }

    @PostMapping("/tareas/{id}/concentracion/finalizar")
    public String finalizarConcentracion(@PathVariable(value = "id") Long idTarea,
            RedirectAttributes flash) {
        Long idUsuario = managerUserSession.usuarioLogeado();
        TareaData tarea = tareaService.findById(idTarea);

        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        if (idUsuario == null || !idUsuario.equals(tarea.getUsuarioId())) {
            throw new UsuarioNoLogeadoException();
        }

        if (tarea.getEstado() != Estado.DONE) {
            tareaService.cambiaEstadoTarea(idTarea, Estado.DONE);
        }
        flash.addFlashAttribute("mensaje", "Concentración finalizada");
        return "redirect:/tareas/" + idTarea;
    }
}
