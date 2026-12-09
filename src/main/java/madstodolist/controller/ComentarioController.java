package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.ComentarioNotFoundException;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.ComentarioData;
import madstodolist.dto.TareaData;
import madstodolist.service.ComentarioService;
import madstodolist.service.ComentarioServiceException;
import madstodolist.service.HistorialService;
import madstodolist.service.SesionTrabajoService;
import madstodolist.service.TareaService;
import madstodolist.service.TiempoFormatter;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;

@Controller
public class ComentarioController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ComentarioService comentarioService;

    @Autowired
    HistorialService historialService;

    @Autowired
    SesionTrabajoService sesionTrabajoService;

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

    private ComentarioData comprobarComentarioDeUsuario(Long idComentario) {
        ComentarioData comentario = comentarioService.findById(idComentario);
        if (comentario == null) {
            throw new ComentarioNotFoundException();
        }

        comprobarTareaDeUsuario(comentario.getTareaId());

        if (!comentario.getUsuarioId().equals(managerUserSession.usuarioLogeado())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes modificar un comentario de otro usuario");
        }

        return comentario;
    }

    @GetMapping("/tareas/{id}")
    public String detalleTarea(@PathVariable(value = "id") Long idTarea, Model model, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        int tiempoReal = sesionTrabajoService.tiempoRealTarea(idTarea);

        model.addAttribute("tarea", tarea);
        model.addAttribute("usuarioLogueado", usuarioService.findById(tarea.getUsuarioId()));
        model.addAttribute("comentarios", comentarioService.comentariosTarea(idTarea));
        model.addAttribute("historial", historialService.historialTarea(idTarea));
        model.addAttribute("sesiones", sesionTrabajoService.sesionesTarea(idTarea));
        model.addAttribute("tiempoReal", tiempoReal);
        model.addAttribute("tiempoRealTexto", TiempoFormatter.formatearMinutos(tiempoReal));
        return "detalleTarea";
    }

    @PostMapping("/tareas/{id}/comentarios")
    public String nuevoComentario(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "texto") String texto,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        try {
            comentarioService.nuevoComentario(idTarea, tarea.getUsuarioId(), texto);
            flash.addFlashAttribute("mensaje", "Comentario añadido correctamente");
        } catch (ComentarioServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + idTarea;
    }

    @PostMapping("/comentarios/{id}/editar")
    public String editarComentario(@PathVariable(value = "id") Long idComentario,
            @RequestParam(value = "texto") String texto,
            RedirectAttributes flash, HttpSession session) {
        ComentarioData comentario = comprobarComentarioDeUsuario(idComentario);

        try {
            comentarioService.modificaComentario(idComentario, texto);
            flash.addFlashAttribute("mensaje", "Comentario modificado correctamente");
        } catch (ComentarioServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + comentario.getTareaId();
    }

    @PostMapping("/comentarios/{id}/borrar")
    public String borrarComentario(@PathVariable(value = "id") Long idComentario,
            RedirectAttributes flash, HttpSession session) {
        ComentarioData comentario = comprobarComentarioDeUsuario(idComentario);

        comentarioService.borraComentario(idComentario);
        flash.addFlashAttribute("mensaje", "Comentario borrado correctamente");
        return "redirect:/tareas/" + comentario.getTareaId();
    }
}
