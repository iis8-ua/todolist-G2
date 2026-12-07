package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.List;

@Controller
public class ArchivoController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ManagerUserSession managerUserSession;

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

    @GetMapping("/usuarios/{id}/tareas/archivadas")
    public String tareasArchivadas(@PathVariable(value = "id") Long idUsuario, Model model, HttpSession session) {
        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuarioArchivadas(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("tareas", tareas);
        return "tareasArchivadas";
    }

    @PostMapping("/tareas/{id}/archivar")
    public String archivarTarea(@PathVariable(value = "id") Long idTarea,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        try {
            tareaService.archivaTarea(idTarea);
            flash.addFlashAttribute("mensaje", "Tarea archivada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/desarchivar")
    public String desarchivarTarea(@PathVariable(value = "id") Long idTarea,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        tareaService.desarchivaTarea(idTarea);
        flash.addFlashAttribute("mensaje", "Tarea desarchivada correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas/archivadas";
    }
}
