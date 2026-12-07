package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.dto.ProyectoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.service.ProyectoService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.List;

@Controller
public class TareaController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ProyectoService proyectoService;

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

    @GetMapping("/usuarios/{id}/tareas/nueva")
    public String formNuevaTarea(@PathVariable(value = "id") Long idUsuario,
            @ModelAttribute TareaData tareaData, Model model,
            HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("colores", ColorTarea.values());
        return "formNuevaTarea";
    }

    @PostMapping("/usuarios/{id}/tareas/nueva")
    public String nuevaTarea(@PathVariable(value = "id") Long idUsuario, @ModelAttribute TareaData tareaData,
            Model model, RedirectAttributes flash,
            HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        tareaService.nuevaTareaUsuario(idUsuario, tareaData.getTitulo(), tareaData.getColor());
        flash.addFlashAttribute("mensaje", "Tarea creada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    @GetMapping("/usuarios/{id}/tareas")
    public String listadoTareas(@PathVariable(value = "id") Long idUsuario,
                                @RequestParam(value = "estado", required = false) Estado estado,
                                @RequestParam(value = "prioridad", required = false) String prioridad,
                                @RequestParam(value = "orden", required = false) String orden ,Model model,  HttpSession session){

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(idUsuario, estado, prioridad, orden);
        List<ProyectoData> proyectos = proyectoService.findAll();
        int porcentaje = tareaService.porcentajeTareasCompletadas(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("tareas", tareas);
        model.addAttribute("proyectos", proyectos);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("prioridadSeleccionada", prioridad);
        model.addAttribute("ordenSeleccionado", orden);
        model.addAttribute("porcentaje", porcentaje);
        return "listaTareas";
    }

    @GetMapping("/tareas/{id}/editar")
    public String formEditaTarea(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
            Model model, HttpSession session) {

        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        UsuarioData usuarioLogueado = usuarioService.findById(tarea.getUsuarioId());

        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("tarea", tarea);
        model.addAttribute("colores", ColorTarea.values());
        tareaData.setTitulo(tarea.getTitulo());
        tareaData.setPrioridad(tarea.getPrioridad());
        tareaData.setEstado(tarea.getEstado());
        tareaData.setColor(tarea.getColor());
        return "formEditarTarea";
    }

    @PostMapping("/tareas/{id}/editar")
    public String grabaTareaModificada(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
            Model model, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        tareaService.modificaTarea(idTarea, tareaData.getTitulo(), tareaData.getPrioridad(), tareaData.getEstado(),
                tareaData.getColor());
        flash.addFlashAttribute("mensaje", "Tarea modificada correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/estado")
    public String cambiaEstadoTarea(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "estado") Estado estado,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        tareaService.cambiaEstadoTarea(idTarea, estado);
        flash.addFlashAttribute("mensaje", "Estado de la tarea actualizado correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/mover")
    public String moverTareaAProyecto(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "proyectoId", required = false) String proyectoId,
            @RequestParam(value = "nuevoProyectoNombre", required = false) String nuevoProyectoNombre,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        Long destinoId = null;
        if ("__new__".equals(proyectoId)) {
            ProyectoData nuevoProyecto = proyectoService.crearProyectoConNombre(nuevoProyectoNombre);
            destinoId = nuevoProyecto.getId();
        } else if (proyectoId != null && !proyectoId.trim().isEmpty() && !"none".equals(proyectoId)) {
            destinoId = Long.valueOf(proyectoId);
        }

        proyectoService.moverTarea(idTarea, destinoId);
        flash.addFlashAttribute("mensaje", "Tarea movida correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @DeleteMapping("/tareas/{id}")
    @ResponseBody
    // La anotación @ResponseBody sirve para que la cadena devuelta sea la
    // resupuesta
    // de la petición HTTP, en lugar de una plantilla thymeleaf
    public String borrarTarea(@PathVariable(value = "id") Long idTarea, RedirectAttributes flash, HttpSession session) {
        comprobarTareaDeUsuario(idTarea);

        tareaService.borraTarea(idTarea);
        return "";
    }
}
