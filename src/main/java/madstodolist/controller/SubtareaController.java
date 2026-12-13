package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.service.SubtareaService;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;

@Controller
public class SubtareaController {

    @Autowired
    private ManagerUserSession managerUserSession;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private SubtareaService subtareaService;

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado))
            throw new UsuarioNoLogeadoException();
    }

    private TareaData comprobarTareaDeUsuario(Long idTarea) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        return tarea;
    }

    @PostMapping("/tareas/{id}/subtareas")
    public String crearSubtarea(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "titulo") String titulo,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        try {
            subtareaService.crear(idTarea, tarea.getUsuarioId(), titulo);
            flash.addFlashAttribute("mensaje", "Subtarea añadida correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + idTarea;
    }

    @PostMapping("/subtareas/{id}/editar")
    public String editarSubtarea(@PathVariable(value = "id") Long idSubtarea,
            @RequestParam(value = "titulo") String nuevoTitulo,
            RedirectAttributes flash, HttpSession session) {
        SubtareaData subtarea = subtareaService.findById(idSubtarea);
        if (subtarea == null) {
            flash.addFlashAttribute("error", "No existe la subtarea");
            return "redirect:/tareas/" + (subtarea != null ? subtarea.getTareaId() : 0);
        }

        TareaData tarea = tareaService.findById(subtarea.getTareaId());
        if (tarea == null) {
            flash.addFlashAttribute("error", "No existe la tarea asociada");
            return "redirect:/tareas/" + subtarea.getTareaId();
        }

        try {
            subtareaService.editar(idSubtarea, tarea.getUsuarioId(), nuevoTitulo);
            flash.addFlashAttribute("mensaje", "Subtarea modificada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + subtarea.getTareaId();
    }

    @PostMapping("/subtareas/{id}/completar")
    public String completarSubtarea(@PathVariable(value = "id") Long idSubtarea,
            @RequestParam(value = "completada") boolean completada,
            RedirectAttributes flash, HttpSession session) {
        SubtareaData subtarea = subtareaService.findById(idSubtarea);
        if (subtarea == null) {
            flash.addFlashAttribute("error", "No existe la subtarea");
            return "redirect:/tareas/" + (subtarea != null ? subtarea.getTareaId() : 0);
        }

        TareaData tarea = tareaService.findById(subtarea.getTareaId());
        if (tarea == null) {
            flash.addFlashAttribute("error", "No existe la tarea asociada");
            return "redirect:/tareas/" + subtarea.getTareaId();
        }

        try {
            subtareaService.completar(idSubtarea, tarea.getUsuarioId(), completada);
            flash.addFlashAttribute("mensaje", "Subtarea actualizada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + subtarea.getTareaId();
    }

    @PostMapping("/subtareas/{id}/eliminar")
    public String eliminarSubtarea(@PathVariable(value = "id") Long idSubtarea,
            RedirectAttributes flash, HttpSession session) {
        SubtareaData subtarea = subtareaService.findById(idSubtarea);
        if (subtarea == null) {
            flash.addFlashAttribute("error", "No existe la subtarea");
            return "redirect:/tareas/" + (subtarea != null ? subtarea.getTareaId() : 0);
        }

        TareaData tarea = tareaService.findById(subtarea.getTareaId());
        if (tarea == null) {
            flash.addFlashAttribute("error", "No existe la tarea asociada");
            return "redirect:/tareas/" + subtarea.getTareaId();
        }

        try {
            subtareaService.eliminar(idSubtarea, tarea.getUsuarioId());
            flash.addFlashAttribute("mensaje", "Subtarea eliminada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + subtarea.getTareaId();
    }
}
